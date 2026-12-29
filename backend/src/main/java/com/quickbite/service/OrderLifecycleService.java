package com.quickbite.service;

import com.quickbite.dto.checkout.OrderResponse;
import com.quickbite.dto.order.OrderLifecycleAction;
import com.quickbite.dto.order.OwnerOrderResponse;
import com.quickbite.dto.order.OrderStatusChangedEvent;
import com.quickbite.dto.order.PermittedActionResponse;
import com.quickbite.dto.order.RestaurantOperationsResponse;
import com.quickbite.entity.Order;
import com.quickbite.entity.Coupon;
import com.quickbite.entity.CouponRedemption;
import com.quickbite.entity.OrderItem;
import com.quickbite.entity.OrderStatus;
import com.quickbite.entity.OrderStatusHistory;
import com.quickbite.entity.PaymentMethod;
import com.quickbite.entity.PaymentStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.OrderRepository;
import com.quickbite.repository.OrderStatusHistoryRepository;
import com.quickbite.repository.CouponRepository;
import com.quickbite.repository.CouponRedemptionRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Central order lifecycle transition policy and owner order contracts.
 */
@Service
@Transactional(readOnly = true)
public class OrderLifecycleService {

    public enum OrderActor {
        CUSTOMER,
        RESTAURANT_OWNER,
        ADMIN
    }

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository couponRedemptionRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderLifecycleService(
            OrderRepository orderRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            RestaurantRepository restaurantRepository,
            UserRepository userRepository,
            CouponRepository couponRepository,
            CouponRedemptionRepository couponRedemptionRepository,
            ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.restaurantRepository = restaurantRepository;
        this.userRepository = userRepository;
        this.couponRepository = couponRepository;
        this.couponRedemptionRepository = couponRedemptionRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Order transitionOrder(
            String email,
            Long orderId,
            OrderStatus target,
            OrderActor actor,
            String note) {

        if (orderId == null || orderId <= 0) {
            throw new BadRequestException("Order ID must be a positive number");
        }
        if (target == null) {
            throw new BadRequestException("Target order status is required");
        }
        if (actor == null) {
            throw new BadRequestException("Order actor is required");
        }

        if (actor == OrderActor.RESTAURANT_OWNER) {
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            validateOwnerTransition(order, target);
            if (order.getStatus() == target) {
                return order;
            }
            return persistTransition(order, target, owner, note);
        }

        if (actor == OrderActor.CUSTOMER) {
            User customer = findActiveUser(email, Role.CUSTOMER);
            Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, customer.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == target) {
                return order;
            }
            if (target != OrderStatus.CANCELLED || order.getStatus() != OrderStatus.PLACED) {
                throw new AccessDeniedException("Customer cannot perform this order transition");
            }
            throw new BadRequestException(
                    "Customer cancellation is deferred to Phase 11E cancellation policy");
        }

        throw new AccessDeniedException("Admin lifecycle override is not enabled in Phase 11A");
    }

    public List<OwnerOrderResponse> getOwnerOrders(String ownerEmail) {
        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = restaurantRepository.findByOwner_Id(owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No restaurant registered for this owner"));

        long activeCount = orderRepository.countActiveKitchenWorkload(restaurant.getId());
        List<Order> ownerOrders = orderRepository.findByRestaurantOwnerIdOrderByCreatedAtDesc(owner.getId());
        List<Long> orderIds = ownerOrders.stream().map(Order::getId).toList();
        Map<Long, List<OrderStatusHistory>> historyByOrder =
                orderStatusHistoryRepository.findByOrder_IdInOrderByCreatedAtAsc(orderIds)
                        .stream()
                        .collect(Collectors.groupingBy(h -> h.getOrder().getId()));
        return ownerOrders
                .stream()
                .map(order -> toOwnerSummary(
                        order,
                        restaurant,
                        activeCount,
                        historyByOrder.getOrDefault(order.getId(), List.of())
                ))
                .toList();
    }

    public OwnerOrderResponse getOwnerOrder(String ownerEmail, Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BadRequestException("Order ID must be a positive number");
        }
        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Order order = orderRepository.findDetailedByIdAndRestaurantOwnerId(orderId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        long activeCount = orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId());
        return toOwnerDetail(order, activeCount);
    }

    public boolean isPaymentEligible(Order order) {
        if (order.getPaymentMethod() == PaymentMethod.COD) {
            return true;
        }
        return order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                && order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID;
    }

    public boolean isKitchenQueueEligible(Order order) {
        if (!isPaymentEligible(order)) {
            return false;
        }
        return order.getStatus() == OrderStatus.PLACED
                || order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.PREPARING
                || order.getStatus() == OrderStatus.READY
                || order.getStatus() == OrderStatus.OUT_FOR_DELIVERY;
    }

        @Transactional
        public OwnerOrderResponse acceptOrder(String email, Long orderId) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Restaurant restaurant = restaurantRepository.findByOwnerIdForUpdate(owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("No restaurant registered for this owner"));
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(restaurant.getId()));
            }
            validateOwnerTransition(order, OrderStatus.CONFIRMED);
            if (Boolean.TRUE.equals(restaurant.getBusyMode())) {
                throw new BadRequestException("Busy mode is on; new orders cannot be accepted until it is turned off.");
            }
            long activeCount = orderRepository.findActiveKitchenWorkloadForUpdate(restaurant.getId()).size();
            if (activeCount >= restaurant.getActiveOrderCapacity()) {
                throw new BadRequestException("Kitchen capacity is reached. Finish or reduce active work before accepting another order.");
            }
            persistTransition(order, OrderStatus.CONFIRMED, owner, "Order accepted by restaurant.");
            return toOwnerDetail(order, activeCount + 1);
        }

        @Transactional
        public OwnerOrderResponse rejectOrder(String email, Long orderId, String reason) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            if (reason == null || reason.isBlank()) {
                throw new BadRequestException("Rejection reason is required");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == OrderStatus.REJECTED) {
                return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
            }
            if (order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                    && order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID) {
                throw new BadRequestException(
                        "Paid demo-order rejection requires approved refund/coupon cancellation policy.");
            }
            validateOwnerTransition(order, OrderStatus.REJECTED);
            persistTransition(order, OrderStatus.REJECTED, owner, reason);
            return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
        }

        @Transactional
        public OwnerOrderResponse startPreparation(String email, Long orderId) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == OrderStatus.PREPARING) {
                return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
            }
            validateOwnerTransition(order, OrderStatus.PREPARING);
            persistTransition(order, OrderStatus.PREPARING, owner, "Preparation started.");
            return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
        }

        @Transactional
        public OwnerOrderResponse markReady(String email, Long orderId) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == OrderStatus.READY) {
                return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
            }
            validateOwnerTransition(order, OrderStatus.READY);
            persistTransition(order, OrderStatus.READY, owner, "Order marked ready.");
            return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
        }

        @Transactional
        public OwnerOrderResponse markOutForDelivery(String email, Long orderId) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
            }
            validateOwnerTransition(order, OrderStatus.OUT_FOR_DELIVERY);
            persistTransition(order, OrderStatus.OUT_FOR_DELIVERY, owner, "Order marked out for delivery.");
            return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
        }

        @Transactional
        public OwnerOrderResponse confirmDelivered(String email, Long orderId) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Order order = orderRepository.findByIdAndRestaurantOwnerIdForUpdate(orderId, owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() == OrderStatus.DELIVERED) {
                return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
            }
            validateOwnerTransition(order, OrderStatus.DELIVERED);
            persistTransition(order, OrderStatus.DELIVERED, owner, "Delivery confirmed.");
            return toOwnerDetail(order, orderRepository.countActiveKitchenWorkload(order.getRestaurant().getId()));
        }

        @Transactional
        public Order cancelBeforeAcceptance(String customerEmail, Long orderId) {
            if (orderId == null || orderId <= 0) {
                throw new BadRequestException("Order ID must be a positive number");
            }
            User customer = findActiveUserForUpdate(customerEmail, Role.CUSTOMER);
            Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, customer.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getStatus() != OrderStatus.PLACED) {
                throw new BadRequestException("Only incoming orders can be cancelled before restaurant acceptance.");
            }
            if (order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                    && order.getPaymentStatus() != PaymentStatus.SIMULATED_PAID) {
                throw new BadRequestException("This unpaid demo attempt must use payment cancellation.");
            }
            restoreCouponEligibility(order);
            if (order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                    && order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID) {
                order.setPaymentReversalReference("SIM-REV-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));
                order.setPaymentReversalAt(LocalDateTime.now());
            }
            persistTransition(order, OrderStatus.CANCELLED, customer,
                    "Customer cancelled before restaurant acceptance.");
            return order;
        }

        public RestaurantOperationsResponse getOperations(String email) {
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Restaurant restaurant = restaurantRepository.findByOwner_Id(owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("No restaurant registered for this owner"));
            return operations(restaurant);
        }

        @Transactional
        public RestaurantOperationsResponse updateCapacity(String email, Integer capacity) {
            if (capacity == null || capacity < 1 || capacity > 100) {
                throw new BadRequestException("Capacity must be a whole number from 1 to 100");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Restaurant restaurant = restaurantRepository.findByOwnerIdForUpdate(owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("No restaurant registered for this owner"));
            restaurant.setActiveOrderCapacity(capacity);
            restaurantRepository.saveAndFlush(restaurant);
            return operations(restaurant);
        }

        @Transactional
        public RestaurantOperationsResponse updateBusyMode(String email, Boolean busy) {
            if (busy == null) {
                throw new BadRequestException("Busy mode value is required");
            }
            User owner = findActiveUser(email, Role.RESTAURANT_OWNER);
            Restaurant restaurant = restaurantRepository.findByOwnerIdForUpdate(owner.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("No restaurant registered for this owner"));
            restaurant.setBusyMode(busy);
            restaurantRepository.saveAndFlush(restaurant);
            return operations(restaurant);
        }

    public List<PermittedActionResponse> getPermittedActions(Order order, OrderActor actor) {
        if (actor == OrderActor.CUSTOMER) {
            if (order.getStatus() == OrderStatus.PLACED) {
                return List.of(new PermittedActionResponse(
                        OrderLifecycleAction.CANCEL_ORDER,
                        false,
                        "Customer cancellation is deferred to Phase 11E"
                ));
            }
            return List.of();
        }

        if (actor == OrderActor.RESTAURANT_OWNER) {
            if (order.getStatus() == OrderStatus.PLACED) {
                String paymentReason = isPaymentEligible(order)
                        ? "Phase 11C capacity policy is pending"
                        : "Payment is not eligible for kitchen processing";
                return List.of(
                        new PermittedActionResponse(OrderLifecycleAction.ACCEPT, false, paymentReason),
                        new PermittedActionResponse(
                                OrderLifecycleAction.REJECT,
                                false,
                                isPaymentEligible(order)
                                        ? "Phase 11C rejection policy is pending"
                                        : "Payment is not eligible for kitchen processing"
                        )
                );
            }
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                return List.of(new PermittedActionResponse(
                        OrderLifecycleAction.MARK_PREPARING,
                        false,
                        isPaymentEligible(order)
                                ? "Phase 11C operational policy is pending"
                                : "Payment is not eligible for kitchen processing"
                ));
            }
            if (order.getStatus() == OrderStatus.PREPARING) {
                return List.of(new PermittedActionResponse(
                        OrderLifecycleAction.MARK_READY,
                        false,
                        isPaymentEligible(order)
                                ? "Phase 11C operational policy is pending"
                                : "Payment is not eligible for kitchen processing"
                ));
            }
            if (order.getStatus() == OrderStatus.READY) {
                return List.of(new PermittedActionResponse(
                        OrderLifecycleAction.MARK_OUT_FOR_DELIVERY,
                        false,
                        isPaymentEligible(order)
                                ? "Phase 11E delivery policy is pending"
                                : "Payment is not eligible for kitchen processing"
                ));
            }
            if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                return List.of(new PermittedActionResponse(
                        OrderLifecycleAction.MARK_DELIVERED,
                        false,
                        isPaymentEligible(order)
                                ? "Phase 11E delivery confirmation policy is pending"
                                : "Payment is not eligible for kitchen processing"
                ));
            }
        }
        return List.of();
    }

    public List<PermittedActionResponse> getPermittedActions(
            Order order,
            OrderActor actor,
            Restaurant restaurant,
            long activeCount) {

        if (actor != OrderActor.RESTAURANT_OWNER) {
            return getPermittedActions(order, actor);
        }

        boolean paymentEligible = isPaymentEligible(order);
        boolean busy = Boolean.TRUE.equals(restaurant.getBusyMode());
        int capacity = restaurant.getActiveOrderCapacity();
        boolean capacityAvailable = activeCount < capacity;

        if (order.getStatus() == OrderStatus.PLACED) {
            String acceptReason = !paymentEligible
                    ? "Payment is not eligible for kitchen processing."
                    : busy
                        ? "Busy mode is on. Existing accepted orders can continue, but new orders cannot be accepted."
                        : !capacityAvailable
                            ? "Kitchen capacity is reached. Finish active work before accepting another order."
                            : null;
            String rejectReason = !paymentEligible
                    ? "Payment is not eligible for kitchen processing."
                    : order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                        ? "Paid demo-order rejection requires approved refund/coupon cancellation policy."
                        : null;
            return List.of(
                    new PermittedActionResponse(OrderLifecycleAction.ACCEPT, acceptReason == null, acceptReason),
                    new PermittedActionResponse(OrderLifecycleAction.REJECT, rejectReason == null, rejectReason)
            );
        }
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            return List.of(new PermittedActionResponse(
                    OrderLifecycleAction.MARK_PREPARING,
                    paymentEligible,
                    paymentEligible ? null : "Payment is not eligible for kitchen processing."
            ));
        }
        if (order.getStatus() == OrderStatus.PREPARING) {
            return List.of(new PermittedActionResponse(
                    OrderLifecycleAction.MARK_READY,
                    paymentEligible,
                    paymentEligible ? null : "Payment is not eligible for kitchen processing."
            ));
        }
        if (order.getStatus() == OrderStatus.READY) {
            return List.of(new PermittedActionResponse(
                    OrderLifecycleAction.MARK_OUT_FOR_DELIVERY,
                    paymentEligible,
                    paymentEligible ? null : "Payment is not eligible for kitchen processing."
            ));
        }
        if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
            return List.of(new PermittedActionResponse(
                    OrderLifecycleAction.MARK_DELIVERED,
                        paymentEligible,
                        paymentEligible ? null : "Payment is not eligible for kitchen processing."
            ));
        }
        return List.of();
    }

    private void validateOwnerTransition(Order order, OrderStatus target) {
        if (order.getStatus() == target) {
            return;
        }

        if (order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.REJECTED) {
            throw new BadRequestException("Terminal order states cannot be reopened");
        }

        boolean permitted = switch (order.getStatus()) {
            case PLACED -> target == OrderStatus.CONFIRMED || target == OrderStatus.REJECTED;
            case CONFIRMED -> target == OrderStatus.PREPARING;
            case PREPARING -> target == OrderStatus.READY;
            case READY -> target == OrderStatus.OUT_FOR_DELIVERY;
            case OUT_FOR_DELIVERY -> target == OrderStatus.DELIVERED;
            default -> false;
        };
        if (!permitted) {
            throw new BadRequestException(
                    "Invalid order transition from " + order.getStatus() + " to " + target);
        }
        if (!isPaymentEligible(order)) {
            throw new BadRequestException(
                    "Order payment is not eligible for kitchen lifecycle processing");
        }
    }

    private RestaurantOperationsResponse operations(Restaurant restaurant) {
        long activeCount = orderRepository.countActiveKitchenWorkload(restaurant.getId());
        int capacity = restaurant.getActiveOrderCapacity();
        int remaining = Math.max(0, capacity - (int) activeCount);
        int utilization = capacity > 0
                ? (int) Math.round(activeCount * 100.0 / capacity)
                : 0;
        return new RestaurantOperationsResponse(
                restaurant.getId(),
                restaurant.getName(),
                activeCount,
                capacity,
                remaining,
                utilization,
                activeCount >= capacity,
                activeCount > capacity,
                Boolean.TRUE.equals(restaurant.getBusyMode())
        );
    }

    private Order persistTransition(Order order, OrderStatus target, User actor, String note) {
        OrderStatus previous = order.getStatus();
        order.setStatus(target);
        Order saved = orderRepository.saveAndFlush(order);
        orderStatusHistoryRepository.saveAndFlush(new OrderStatusHistory(
                saved,
                previous,
                target,
                actor,
                note == null || note.isBlank()
                        ? "Order lifecycle transition from " + previous + " to " + target + "."
                        : note.strip()
        ));
        publishAfterCommit(order, "STATUS_CHANGED");
        return saved;
    }

    private void publishAfterCommit(Order order, String action) {
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(
                UUID.randomUUID().toString(),
                order.getId(),
                order.getUser().getId(),
                order.getStatus(),
                order.getUpdatedAt(),
                action
        );
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            eventPublisher.publishEvent(event);
                        }
                    }
            );
        } else {
            eventPublisher.publishEvent(event);
        }
    }

    private User findActiveUser(String email, Role expectedRole) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != expectedRole) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private User findActiveUserForUpdate(String email, Role expectedRole) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != expectedRole) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private void restoreCouponEligibility(Order order) {
        if (order.getCouponCodeSnapshot() == null) {
            return;
        }
        CouponRedemption redemption = couponRedemptionRepository.findByOrder_Id(order.getId())
                .orElse(null);
        if (redemption == null) {
            return;
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCaseForUpdate(order.getCouponCodeSnapshot())
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
        couponRedemptionRepository.delete(redemption);
        couponRedemptionRepository.flush();
        coupon.setTimesUsed(Math.max(0, coupon.getTimesUsed() - 1));
        couponRepository.saveAndFlush(coupon);
    }

    private OwnerOrderResponse toOwnerSummary(
            Order order,
            Restaurant restaurant,
            long activeCount,
            List<OrderStatusHistory> history) {
        List<OrderItem> items = order.getItems();
        int itemCount = items.stream().mapToInt(item -> item.getQuantity() == null ? 0 : item.getQuantity()).sum();
        String dishSummary = items.stream()
                .sorted(Comparator.comparing(OrderItem::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(OrderItem::getFoodNameSnapshot)
                .filter(name -> name != null && !name.isBlank())
                .limit(3)
                .collect(java.util.stream.Collectors.joining(", "));
        return new OwnerOrderResponse(
                order.getId(),
                restaurant.getId(),
                restaurant.getName(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                isPaymentEligible(order),
                isKitchenQueueEligible(order),
                order.getSubtotalAmount().setScale(2, RoundingMode.HALF_UP),
                order.getDeliveryFeeSnapshot().setScale(2, RoundingMode.HALF_UP),
                order.getDiscountAmount().setScale(2, RoundingMode.HALF_UP),
                order.getTotalAmount().setScale(2, RoundingMode.HALF_UP),
                itemCount,
                dishSummary.isBlank() ? "Items on this order" : dishSummary,
                null,
                null,
                null,
                null,
                order.getCookingInstructions(),
                null,
                monitoring(order, history).waitingForAcceptanceMinutes(),
                monitoring(order, history).preparationElapsedMinutes(),
                monitoring(order, history).preparationDurationMinutes(),
                monitoring(order, history).needsAttention(),
                monitoring(order, history).attentionReason(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                List.of(),
                List.of(),
                getPermittedActions(order, OrderActor.RESTAURANT_OWNER, restaurant, activeCount)
        );
    }

    private OwnerOrderResponse toOwnerDetail(Order order, long activeCount) {
        List<OrderStatusHistory> history =
                orderStatusHistoryRepository.findByOrder_IdOrderByCreatedAtAsc(order.getId());
        return toOwnerDetail(order, activeCount, history);
    }

    private OwnerOrderResponse toOwnerDetail(
            Order order,
            long activeCount,
            List<OrderStatusHistory> history) {
        List<OrderResponse.OrderItemResponse> items = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(item -> new OrderResponse.OrderItemResponse(
                        item.getId(),
                        item.getFoodItem() != null ? item.getFoodItem().getId() : null,
                        item.getFoodNameSnapshot(),
                        item.getUnitPriceSnapshot().setScale(2, RoundingMode.HALF_UP),
                        item.getQuantity(),
                        item.getLineTotal().setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();
        List<OrderResponse.OrderStatusHistoryResponse> historyDtos =
                history
                        .stream()
                        .map(h -> new OrderResponse.OrderStatusHistoryResponse(
                                h.getFromStatus(),
                                h.getToStatus(),
                                h.getNote(),
                                h.getCreatedAt()
                        ))
                        .toList();

        return new OwnerOrderResponse(
                order.getId(),
                order.getRestaurant().getId(),
                order.getRestaurant().getName(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                isPaymentEligible(order),
                isKitchenQueueEligible(order),
                order.getSubtotalAmount().setScale(2, RoundingMode.HALF_UP),
                order.getDeliveryFeeSnapshot().setScale(2, RoundingMode.HALF_UP),
                order.getDiscountAmount().setScale(2, RoundingMode.HALF_UP),
                order.getTotalAmount().setScale(2, RoundingMode.HALF_UP),
                items.size(),
                items.stream()
                        .map(OrderResponse.OrderItemResponse::foodNameSnapshot)
                        .filter(name -> name != null && !name.isBlank())
                        .limit(3)
                        .collect(java.util.stream.Collectors.joining(", ")),
                order.getDeliveryName(),
                order.getDeliveryPhone(),
                order.getDeliveryAddress(),
                order.getDeliveryPinCode(),
                order.getCookingInstructions(),
                order.getDeliveryInstructions(),
                monitoring(order, history).waitingForAcceptanceMinutes(),
                monitoring(order, history).preparationElapsedMinutes(),
                monitoring(order, history).preparationDurationMinutes(),
                monitoring(order, history).needsAttention(),
                monitoring(order, history).attentionReason(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                items,
                historyDtos,
                getPermittedActions(order, OrderActor.RESTAURANT_OWNER, order.getRestaurant(), activeCount)
        );
    }

    private MonitoringResult monitoring(Order order, List<OrderStatusHistory> history) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime acceptedAt = history.stream()
                .filter(h -> h.getToStatus() == OrderStatus.CONFIRMED)
                .map(OrderStatusHistory::getCreatedAt)
                .findFirst()
                .orElse(null);
        LocalDateTime preparingAt = history.stream()
                .filter(h -> h.getToStatus() == OrderStatus.PREPARING)
                .map(OrderStatusHistory::getCreatedAt)
                .findFirst()
                .orElse(null);
        LocalDateTime readyAt = history.stream()
                .filter(h -> h.getToStatus() == OrderStatus.READY)
                .map(OrderStatusHistory::getCreatedAt)
                .findFirst()
                .orElse(null);

        Long waiting = null;
        if (order.getStatus() == OrderStatus.PLACED) {
            waiting = ChronoUnit.MINUTES.between(order.getCreatedAt(), now);
        } else if (acceptedAt != null) {
            waiting = ChronoUnit.MINUTES.between(order.getCreatedAt(), acceptedAt);
        }

        Long prepElapsed = null;
        Long prepDuration = null;
        if (order.getStatus() == OrderStatus.PREPARING && preparingAt != null) {
            prepElapsed = ChronoUnit.MINUTES.between(preparingAt, now);
        }
        if (readyAt != null && preparingAt != null) {
            prepDuration = ChronoUnit.MINUTES.between(preparingAt, readyAt);
        }

        boolean needsAttention = false;
        String reason = null;
        if (waiting != null && waiting > 15 && order.getStatus() == OrderStatus.PLACED) {
            needsAttention = true;
            reason = "Waiting for acceptance for over 15 minutes.";
        } else if (prepElapsed != null && prepElapsed > 30) {
            needsAttention = true;
            reason = "Preparation has exceeded the 30-minute attention threshold.";
        } else if (prepDuration != null && prepDuration > 30 && order.getStatus() == OrderStatus.READY) {
            needsAttention = true;
            reason = "Preparation duration exceeded the 30-minute attention threshold.";
        }
        return new MonitoringResult(waiting, prepElapsed, prepDuration, needsAttention, reason);
    }

    private record MonitoringResult(
            Long waitingForAcceptanceMinutes,
            Long preparationElapsedMinutes,
            Long preparationDurationMinutes,
            boolean needsAttention,
            String attentionReason
    ) {}
}
