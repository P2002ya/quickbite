package com.quickbite.service;

import com.quickbite.dto.cart.CartConflictResponse;
import com.quickbite.dto.cart.CartItemResponse;
import com.quickbite.dto.checkout.CheckoutPlaceOrderRequest;
import com.quickbite.dto.checkout.CheckoutPreviewRequest;
import com.quickbite.dto.checkout.CheckoutPreviewResponse;
import com.quickbite.dto.checkout.CouponSummaryResponse;
import com.quickbite.dto.checkout.OrderResponse;
import com.quickbite.dto.checkout.RetryPaymentRequest;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Cart;
import com.quickbite.entity.CartItem;
import com.quickbite.entity.Category;
import com.quickbite.entity.Coupon;
import com.quickbite.entity.CouponRedemption;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.DiscountType;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Order;
import com.quickbite.entity.OrderItem;
import com.quickbite.entity.OrderStatus;
import com.quickbite.entity.OrderStatusHistory;
import com.quickbite.entity.PaymentMethod;
import com.quickbite.entity.PaymentStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.CartValidationException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.CartRepository;
import com.quickbite.repository.CouponRedemptionRepository;
import com.quickbite.repository.CouponRepository;
import com.quickbite.repository.CustomerAddressRepository;
import com.quickbite.repository.OrderItemRepository;
import com.quickbite.repository.OrderRepository;
import com.quickbite.repository.OrderStatusHistoryRepository;
import com.quickbite.repository.UserRepository;
import com.quickbite.service.OrderLifecycleService.OrderActor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Authoritative transactional checkout, BigDecimal pricing, coupon redemption,
 * idempotent order placement, and simulated UPI failure/retry service.
 */
@Service
@Transactional(readOnly = true)
public class CheckoutService {

    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final CouponRepository couponRepository;
    private final CouponRedemptionRepository couponRedemptionRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final ServiceAreaService serviceAreaService;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderLifecycleService orderLifecycleService;

    public CheckoutService(
            UserRepository userRepository,
            CartRepository cartRepository,
            CustomerAddressRepository customerAddressRepository,
            CouponRepository couponRepository,
            CouponRedemptionRepository couponRedemptionRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            ServiceAreaService serviceAreaService,
            ApplicationEventPublisher eventPublisher,
            OrderLifecycleService orderLifecycleService) {

        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
        this.customerAddressRepository = customerAddressRepository;
        this.couponRepository = couponRepository;
        this.couponRedemptionRepository = couponRedemptionRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.serviceAreaService = serviceAreaService;
        this.eventPublisher = eventPublisher;
        this.orderLifecycleService = orderLifecycleService;
    }

    // --------------------------------------------------
    // ACTIVE PROMO COUPONS & CHECKOUT PREVIEW
    // --------------------------------------------------

    public List<CouponSummaryResponse> getAvailableCoupons(String customerEmail) {
        User customer = findActiveCustomer(customerEmail);
        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);
        BigDecimal subtotal = computeCartSubtotal(cart);
        LocalDateTime now = LocalDateTime.now();

        return couponRepository.findByActiveTrueOrderByValidUntilAsc().stream()
                .filter(c -> !now.isBefore(c.getValidFrom()) && !now.isAfter(c.getValidUntil()))
                .filter(c -> c.getUsageLimit() == null || c.getTimesUsed() < c.getUsageLimit())
                .filter(c -> !couponRedemptionRepository.existsByCoupon_IdAndUser_Id(c.getId(), customer.getId()))
                .map(c -> new CouponSummaryResponse(
                        c.getCode(),
                        c.getDescription(),
                        c.getDiscountType(),
                        c.getDiscountValue().setScale(2, RoundingMode.HALF_UP),
                        c.getMinOrderAmount().setScale(2, RoundingMode.HALF_UP),
                        c.getMaxDiscountAmount() != null
                                ? c.getMaxDiscountAmount().setScale(2, RoundingMode.HALF_UP)
                                : null,
                        c.getValidUntil(),
                        subtotal.compareTo(c.getMinOrderAmount()) >= 0
                ))
                .toList();
    }

    public CheckoutPreviewResponse previewCheckout(String customerEmail, CheckoutPreviewRequest request) {
        User customer = findActiveCustomer(customerEmail);
        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);

        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty() || cart.getRestaurant() == null) {
            throw new BadRequestException("Your shopping cart is empty");
        }

        Restaurant restaurant = cart.getRestaurant();
        Set<String> warnings = new LinkedHashSet<>();

        CustomerAddress selectedAddress = null;
        if (request != null && request.deliveryAddressId() != null) {
            selectedAddress = findOwnedAddress(request.deliveryAddressId(), customer.getId());
        } else {
            selectedAddress = customerAddressRepository
                    .findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customer.getId())
                    .stream()
                    .filter(a -> Boolean.TRUE.equals(a.getDeliveryComplete()))
                    .findFirst()
                    .orElse(null);
        }

        String effectivePin = null;
        boolean addressComplete = false;
        if (selectedAddress != null) {
            addressComplete = Boolean.TRUE.equals(selectedAddress.getDeliveryComplete())
                    && serviceAreaService.isValidPinCodeFormat(selectedAddress.getPinCode());
            effectivePin = addressComplete ? selectedAddress.getPinCode().strip() : null;
            if (!addressComplete) {
                warnings.add("Selected address is missing a valid 6-digit delivery PIN code.");
            }
        } else if (request != null && serviceAreaService.isValidPinCodeFormat(request.deliveryPinCode())) {
            effectivePin = request.deliveryPinCode().strip();
            warnings.add("Select or save a complete delivery address before placing your order.");
        } else {
            warnings.add("Select a complete saved delivery address before placing your order.");
        }

        if (request != null && request.deliveryPinCode() != null && !request.deliveryPinCode().isBlank()
                && selectedAddress != null && effectivePin != null
                && !request.deliveryPinCode().strip().equals(effectivePin)) {
            warnings.add("Selected saved address PIN (" + effectivePin
                    + ") differs from active browse PIN (" + request.deliveryPinCode().strip() + ").");
        }

        boolean restaurantOk = isRestaurantOrderable(restaurant, warnings);
        Optional<RestaurantServiceArea> serviceArea = (effectivePin != null)
                ? serviceAreaService.findActiveServiceArea(restaurant.getId(), effectivePin)
                : Optional.empty();
        boolean serviceable = effectivePin != null && serviceArea.isPresent();
        if (effectivePin != null && !serviceable) {
            warnings.add(restaurant.getName() + " does not deliver to PIN " + effectivePin + ".");
        }

        ItemEvaluationResult itemEval = evaluateCartItems(cart, restaurantOk);
        warnings.addAll(itemEval.warnings());

        BigDecimal subtotal = itemEval.subtotal();
        BigDecimal deliveryFee = restaurant.getDeliveryFee() != null
                ? restaurant.getDeliveryFee().setScale(2, RoundingMode.HALF_UP)
                : ZERO_MONEY;

        String cleanCoupon = normalizeCouponCode(request != null ? request.couponCode() : null);
        CouponCheckResult couponResult = evaluateCouponPreview(customer, subtotal, cleanCoupon);

        BigDecimal discount = couponResult.discount();
        BigDecimal total = subtotal.subtract(discount).add(deliveryFee).setScale(2, RoundingMode.HALF_UP);

        boolean ready = restaurantOk
                && itemEval.allItemsValid()
                && selectedAddress != null
                && addressComplete
                && serviceable
                && (cleanCoupon == null || couponResult.valid());

        boolean busyMode = Boolean.TRUE.equals(restaurant.getBusyMode());
        if (busyMode) {
            warnings.add("Kitchen is busy. New orders can be placed, but acceptance may be delayed.");
        }

        return new CheckoutPreviewResponse(
                restaurant.getId(),
                restaurant.getName(),
                selectedAddress != null ? selectedAddress.getId() : null,
                selectedAddress != null && selectedAddress.getLabel() != null ? selectedAddress.getLabel().name() : null,
                selectedAddress != null ? selectedAddress.getRecipientName() : null,
                selectedAddress != null ? selectedAddress.getPhone() : null,
                selectedAddress != null ? formatAddressSnapshot(selectedAddress) : null,
                effectivePin,
                addressComplete,
                serviceable,
                serviceArea.map(RestaurantServiceArea::getAreaName).orElse(null),
                ready,
                busyMode,
                busyMode
                        ? "Kitchen is busy. New orders can be placed, but acceptance may be delayed."
                        : null,
                subtotal,
                deliveryFee,
                couponResult.appliedCode(),
                couponResult.valid(),
                couponResult.message(),
                discount,
                total,
                new ArrayList<>(warnings),
                itemEval.itemResponses()
        );
    }

    // --------------------------------------------------
    // TRANSACTIONAL IDEMPOTENT CHECKOUT
    // --------------------------------------------------

    @Transactional
    public OrderResponse placeOrder(String customerEmail, CheckoutPlaceOrderRequest request) {
        if (request == null) {
            throw new BadRequestException("Checkout details are required");
        }

        String reqId = request.checkoutRequestId().strip();
        String cookingNote = normalizeOptionalText(request.cookingInstructions());
        String deliveryNote = normalizeOptionalText(request.deliveryInstructions());
        String cleanCoupon = normalizeCouponCode(request.couponCode());

        // Lock customer row first to serialize concurrent checkout attempts per user cleanly
        User customer = findActiveCustomerForUpdate(customerEmail);
        // Replay by the durable customer/request key before consulting mutable state.
        Optional<Order> replay = orderRepository.findByUser_IdAndCheckoutRequestId(customer.getId(), reqId);
        if (replay.isPresent()) {
            Order existing = orderRepository.findDetailedByIdAndUserId(replay.get().getId(), customer.getId())
                    .orElse(replay.get());
            verifyIdempotentPayloadMatches(existing, request.paymentMethod(), cleanCoupon, cookingNote, deliveryNote, request.deliveryPinCode());
            return toOrderResponse(existing, true);
        }
        CustomerAddress deliveryAddress = findOwnedAddress(request.deliveryAddressId(), customer.getId());

        if (!Boolean.TRUE.equals(deliveryAddress.getDeliveryComplete())
                || !serviceAreaService.isValidPinCodeFormat(deliveryAddress.getPinCode())) {
            throw new CartValidationException(
                    HttpStatus.BAD_REQUEST,
                    "INCOMPLETE_SAVED_ADDRESS",
                    "Selected delivery address is missing a valid 6-digit PIN code.",
                    null
            );
        }

        String resolvedPin = deliveryAddress.getPinCode().strip();
        if (request.deliveryPinCode() != null && !request.deliveryPinCode().isBlank()
                && !request.deliveryPinCode().strip().equals(resolvedPin)) {
            throw new CartValidationException(
                    HttpStatus.BAD_REQUEST,
                    "SAVED_ADDRESS_PIN_MISMATCH",
                    "Delivery PIN code does not match the selected saved address.",
                    null
            );
        }

        String addressSnapshot = formatAddressSnapshot(deliveryAddress);

        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);
        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty() || cart.getRestaurant() == null) {
            throw new BadRequestException("Your shopping cart is empty");
        }

        Restaurant restaurant = cart.getRestaurant();
        Set<String> warnings = new LinkedHashSet<>();
        if (!isRestaurantOrderable(restaurant, warnings)) {
            throw new BadRequestException(warnings.iterator().next());
        }

        if (serviceAreaService.findActiveServiceArea(restaurant.getId(), resolvedPin).isEmpty()) {
            throw new CartValidationException(
                    HttpStatus.CONFLICT,
                    "LOCATION_NOT_SERVICEABLE",
                    restaurant.getName() + " does not deliver to PIN " + resolvedPin + ".",
                    new CartConflictResponse(
                            "LOCATION_NOT_SERVICEABLE",
                            restaurant.getId(),
                            restaurant.getName(),
                            restaurant.getId(),
                            restaurant.getName(),
                            resolvedPin
                    )
            );
        }

        ItemEvaluationResult itemEval = evaluateCartItems(cart, true);
        if (!itemEval.allItemsValid()) {
            throw new BadRequestException(itemEval.warnings().get(0));
        }

        BigDecimal subtotal = itemEval.subtotal();
        BigDecimal deliveryFee = restaurant.getDeliveryFee() != null
                ? restaurant.getDeliveryFee().setScale(2, RoundingMode.HALF_UP)
                : ZERO_MONEY;

        Coupon lockedCoupon = null;
        BigDecimal discount = ZERO_MONEY;
        if (cleanCoupon != null) {
            lockedCoupon = validateAndLockCoupon(cleanCoupon, customer.getId(), subtotal);
            discount = calculateDiscount(lockedCoupon, subtotal);
        }

        BigDecimal totalAmount = subtotal.subtract(discount).add(deliveryFee).setScale(2, RoundingMode.HALF_UP);

        boolean isSimulatedUpiFailure = request.paymentMethod() == PaymentMethod.SIMULATED_UPI
                && "FAILURE".equalsIgnoreCase(
                        request.simulateOutcome() == null ? "" : request.simulateOutcome().strip());

        Order order = new Order(
                customer,
                restaurant,
                reqId,
                OrderStatus.PLACED,
                subtotal,
                deliveryFee,
                totalAmount,
                deliveryAddress.getRecipientName(),
                deliveryAddress.getPhone(),
                addressSnapshot,
                resolvedPin
        );
        order.setCouponCodeSnapshot(lockedCoupon != null
                ? lockedCoupon.getCode().strip().toUpperCase(Locale.ROOT)
                : null);
        order.setDiscountAmount(discount);
        order.setCookingInstructions(cookingNote);
        order.setDeliveryInstructions(deliveryNote);
        order.setPaymentMethod(request.paymentMethod());

        if (request.paymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PENDING);
            order.setPaymentReference(null);
            order.setPaymentFailureReason(null);
        } else if (isSimulatedUpiFailure) {
            order.setPaymentStatus(PaymentStatus.SIMULATED_FAILED);
            order.setPaymentReference(null);
            order.setPaymentFailureReason("Simulated UPI payment declined by demo gateway.");
        } else {
            order.setPaymentStatus(PaymentStatus.SIMULATED_PAID);
            order.setPaymentReference(generateServerPaymentReference());
            order.setPaymentFailureReason(null);
        }

        // Persist the order header first, then line items and history explicitly.
        // Cascade PERSIST through the in-memory collections was flushing empty order_items rows.
        Order savedOrder = orderRepository.saveAndFlush(order);

        List<OrderItem> lineItems = new ArrayList<>();
        for (CartItem ci : cart.getItems().stream()
                .sorted(Comparator.comparing(CartItem::getId))
                .toList()) {
            FoodItem f = ci.getFoodItem();
            if (f == null || f.getId() == null) {
                throw new BadRequestException("Cart contains an invalid food item. Refresh your cart and try again.");
            }
            BigDecimal unitPrice = f.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            lineItems.add(new OrderItem(
                    savedOrder,
                    f,
                    f.getName(),
                    unitPrice,
                    ci.getQuantity(),
                    lineTotal
            ));
        }
        orderItemRepository.saveAllAndFlush(lineItems);
        savedOrder.getItems().addAll(lineItems);

        String historyNote;
        if (request.paymentMethod() == PaymentMethod.COD) {
            historyNote = "Order placed via Cash on Delivery.";
        } else if (isSimulatedUpiFailure) {
            historyNote = "Simulated UPI payment failed — awaiting retry or cancellation (not sent to kitchen).";
        } else {
            historyNote = "Order placed via Simulated UPI (Demo Paid: " + savedOrder.getPaymentReference() + ").";
        }
        orderStatusHistoryRepository.saveAndFlush(new OrderStatusHistory(
                savedOrder,
                null,
                OrderStatus.PLACED,
                customer,
                historyNote
        ));

        if (!isSimulatedUpiFailure) {
            if (lockedCoupon != null) {
                commitCouponRedemption(lockedCoupon, customer, savedOrder, discount);
            }
            // Clear cart only after confirmed order placement
            cart.getItems().clear();
            cart.setRestaurant(null);
            cartRepository.saveAndFlush(cart);

            publishOrderConfirmedEmail(customer, restaurant, savedOrder);
        }

        return toOrderResponse(savedOrder, false);
    }

    // --------------------------------------------------
    // SIMULATED UPI RETRY & CANCELLATION
    // --------------------------------------------------

    @Transactional
    public OrderResponse retryPayment(String customerEmail, Long orderId, RetryPaymentRequest request) {
        if (orderId == null || orderId <= 0) {
            throw new BadRequestException("Order ID must be a positive number");
        }

        User customer = findActiveCustomerForUpdate(customerEmail);
        Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.SIMULATED_UPI) {
            throw new BadRequestException("Payment retry applies only to Simulated UPI orders");
        }

        if (order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID) {
            throw new CartValidationException(
                    HttpStatus.CONFLICT,
                    "DUPLICATE_PAYMENT_ATTEMPT",
                    "Payment has already been completed for order #" + order.getId() + ".",
                    null
            );
        }

        if (order.getStatus() != OrderStatus.PLACED
                || order.getPaymentStatus() != PaymentStatus.SIMULATED_FAILED) {
            throw new BadRequestException("This order can no longer be paid");
        }

        boolean simulateFailure = request != null && "FAILURE".equalsIgnoreCase(
                request.simulateOutcome() == null ? "" : request.simulateOutcome().strip());

        if (simulateFailure) {
            order.setPaymentStatus(PaymentStatus.SIMULATED_FAILED);
            order.setPaymentFailureReason("Simulated UPI retry payment declined by demo gateway.");
            Order updated = orderRepository.saveAndFlush(order);
            orderStatusHistoryRepository.saveAndFlush(new OrderStatusHistory(
                    updated,
                    updated.getStatus(),
                    updated.getStatus(),
                    customer,
                    "Simulated UPI payment retry declined."
            ));
            Order detailed = orderRepository.findDetailedByIdAndUserId(updated.getId(), customer.getId())
                    .orElse(updated);
            return toOrderResponse(detailed, false);
        }

        // Revalidate live restaurant, PIN serviceability, item prices/availability before marking paid
        Order detailedOrder = orderRepository.findDetailedByIdAndUserId(order.getId(), customer.getId())
                .orElse(order);
        Restaurant restaurant = detailedOrder.getRestaurant();
        Set<String> warnings = new LinkedHashSet<>();
        if (!isRestaurantOrderable(restaurant, warnings)) {
            throw new BadRequestException(warnings.iterator().next());
        }

        if (serviceAreaService.findActiveServiceArea(restaurant.getId(), detailedOrder.getDeliveryPinCode()).isEmpty()) {
            throw new CartValidationException(
                    HttpStatus.CONFLICT,
                    "LOCATION_NOT_SERVICEABLE",
                    restaurant.getName() + " no longer delivers to PIN " + detailedOrder.getDeliveryPinCode() + ".",
                    null
            );
        }

        for (OrderItem oi : detailedOrder.getItems()) {
            FoodItem liveDish = oi.getFoodItem();
            if (!Boolean.TRUE.equals(liveDish.getCategory().getActive())) {
                throw new BadRequestException("Category for '" + liveDish.getName() + "' is now inactive.");
            }
            if (!Boolean.TRUE.equals(liveDish.getAvailable())) {
                throw new BadRequestException(liveDish.getName() + " is currently unavailable.");
            }
            BigDecimal currentUnitPrice = liveDish.getPrice().setScale(2, RoundingMode.HALF_UP);
            if (currentUnitPrice.compareTo(oi.getUnitPriceSnapshot().setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new BadRequestException(
                        "Price changed for " + liveDish.getName() + ". Cancel this unpaid attempt and place a refreshed checkout.");
            }
        }

        if (detailedOrder.getCouponCodeSnapshot() != null) {
            Coupon lockedCoupon = validateAndLockCoupon(
                    detailedOrder.getCouponCodeSnapshot(),
                    customer.getId(),
                    detailedOrder.getSubtotalAmount()
            );
            BigDecimal expectedDiscount = calculateDiscount(lockedCoupon, detailedOrder.getSubtotalAmount());
            if (expectedDiscount.compareTo(detailedOrder.getDiscountAmount().setScale(2, RoundingMode.HALF_UP)) != 0) {
                throw new BadRequestException("Coupon discount terms changed; place a new checkout.");
            }
            commitCouponRedemption(lockedCoupon, customer, detailedOrder, expectedDiscount);
        }

        detailedOrder.setPaymentStatus(PaymentStatus.SIMULATED_PAID);
        detailedOrder.setPaymentReference(generateServerPaymentReference());
        detailedOrder.setPaymentFailureReason(null);
        Order paidOrder = orderRepository.saveAndFlush(detailedOrder);

        orderStatusHistoryRepository.saveAndFlush(new OrderStatusHistory(
                paidOrder,
                paidOrder.getStatus(),
                paidOrder.getStatus(),
                customer,
                "Simulated UPI payment succeeded on retry (" + paidOrder.getPaymentReference() + ")."
        ));

        clearCartWhenItStillMatchesOrder(customer, paidOrder);

        publishOrderConfirmedEmail(customer, restaurant, paidOrder);
        return toOrderResponse(paidOrder, false);
    }

    @Transactional
    public OrderResponse cancelUnpaidOrder(String customerEmail, Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BadRequestException("Order ID must be a positive number");
        }

        User customer = findActiveCustomerForUpdate(customerEmail);
        Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.SIMULATED_UPI
                || order.getPaymentStatus() != PaymentStatus.SIMULATED_FAILED) {
            throw new BadRequestException("Only failed unpaid simulated UPI orders can be cancelled via payment recovery");
        }

        OrderStatus prev = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.saveAndFlush(order);
        orderStatusHistoryRepository.saveAndFlush(new OrderStatusHistory(
                saved,
                prev,
                OrderStatus.CANCELLED,
                customer,
                "Customer cancelled unpaid simulated UPI order attempt; cart preserved."
        ));

        Order detailed = orderRepository.findDetailedByIdAndUserId(saved.getId(), customer.getId()).orElse(saved);
        return toOrderResponse(detailed, false);
    }

    // --------------------------------------------------
    // CUSTOMER ORDER RECEIPTS & HISTORY
    // --------------------------------------------------

    public List<OrderResponse> getCustomerOrders(String customerEmail) {
        User customer = findActiveCustomer(customerEmail);
        return orderRepository.findCustomerOrdersWithRestaurant(customer.getId())
                .stream()
                .map(o -> toOrderSummaryResponse(o))
                .toList();
    }

    public OrderResponse getCustomerOrderReceipt(String customerEmail, Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BadRequestException("Order ID must be a positive number");
        }
        User customer = findActiveCustomer(customerEmail);
        Order order = orderRepository.findDetailedByIdAndUserId(orderId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return toOrderResponse(order, false);
    }

    // --------------------------------------------------
    // PRIVATE HELPERS
    // --------------------------------------------------

    private BigDecimal computeCartSubtotal(Cart cart) {
        if (cart == null || cart.getItems() == null) {
            return ZERO_MONEY;
        }
        BigDecimal total = ZERO_MONEY;
        for (CartItem ci : cart.getItems()) {
            BigDecimal line = ci.getFoodItem().getPrice()
                    .setScale(2, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(ci.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(line);
        }
        return total;
    }

    private boolean isRestaurantOrderable(Restaurant restaurant, Set<String> warnings) {
        if (restaurant == null
                || !Boolean.TRUE.equals(restaurant.getActive())
                || restaurant.getApprovalStatus() != ApprovalStatus.APPROVED) {
            warnings.add("This restaurant is currently unavailable or suspended for ordering.");
            return false;
        }
        if (!Boolean.TRUE.equals(restaurant.getOpen())) {
            warnings.add(restaurant.getName() + " is currently closed and not accepting orders.");
            return false;
        }
        return true;
    }

    private ItemEvaluationResult evaluateCartItems(Cart cart, boolean restaurantOk) {
        List<CartItem> raw = cart.getItems().stream()
                .sorted(Comparator.comparing(CartItem::getId))
                .toList();

        BigDecimal subtotal = ZERO_MONEY;
        boolean allValid = true;
        List<String> warnings = new ArrayList<>();
        List<CartItemResponse> itemResponses = new ArrayList<>(raw.size());

        for (CartItem ci : raw) {
            FoodItem food = ci.getFoodItem();
            Category category = food.getCategory();
            if (ci.getQuantity() == null || ci.getQuantity() < 1 || ci.getQuantity() > 20) {
                throw new BadRequestException("Item quantity must be between 1 and 20.");
            }
            if (food.getRestaurant() == null || cart.getRestaurant() == null
                    || !Objects.equals(food.getRestaurant().getId(), cart.getRestaurant().getId())) {
                throw new BadRequestException("Every item must belong to the cart restaurant.");
            }
            BigDecimal unitPrice = food.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            boolean catActive = Boolean.TRUE.equals(category.getActive());
            boolean foodAvail = Boolean.TRUE.equals(food.getAvailable());
            boolean valid = restaurantOk && catActive && foodAvail;
            String warning = null;
            if (!foodAvail) {
                warning = food.getName() + " is currently unavailable.";
                warnings.add(warning);
                allValid = false;
            } else if (!catActive) {
                warning = food.getName() + " belongs to an inactive category (" + category.getName() + ").";
                warnings.add(warning);
                allValid = false;
            }

            itemResponses.add(new CartItemResponse(
                    ci.getId(),
                    food.getId(),
                    food.getName(),
                    category.getName(),
                    catActive,
                    unitPrice,
                    null,
                    false,
                    ci.getQuantity(),
                    lineTotal,
                    foodAvail,
                    food.getVegetarian(),
                    food.getImageUrl(),
                    valid,
                    warning
            ));
        }

        return new ItemEvaluationResult(subtotal, allValid, warnings, itemResponses);
    }

    private CouponCheckResult evaluateCouponPreview(User customer, BigDecimal subtotal, String cleanCode) {
        if (cleanCode == null) {
            return new CouponCheckResult(null, true, null, ZERO_MONEY);
        }

        Optional<Coupon> opt = couponRepository.findByCodeIgnoreCase(cleanCode);
        if (opt.isEmpty()) {
            return new CouponCheckResult(cleanCode, false, "Coupon code not found.", ZERO_MONEY);
        }
        Coupon coupon = opt.get();
        LocalDateTime now = LocalDateTime.now();

        if (!Boolean.TRUE.equals(coupon.getActive())) {
            return new CouponCheckResult(coupon.getCode(), false, "This coupon is currently inactive.", ZERO_MONEY);
        }
        if (now.isBefore(coupon.getValidFrom()) || now.isAfter(coupon.getValidUntil())) {
            return new CouponCheckResult(coupon.getCode(), false, "This coupon is expired or not yet active.", ZERO_MONEY);
        }
        if (coupon.getUsageLimit() != null && coupon.getTimesUsed() >= coupon.getUsageLimit()) {
            return new CouponCheckResult(coupon.getCode(), false, "This coupon has reached its usage limit.", ZERO_MONEY);
        }
        if (couponRedemptionRepository.existsByCoupon_IdAndUser_Id(coupon.getId(), customer.getId())) {
            return new CouponCheckResult(coupon.getCode(), false, "You have already redeemed this coupon.", ZERO_MONEY);
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            return new CouponCheckResult(
                    coupon.getCode(),
                    false,
                    "Minimum order amount is ₹" + coupon.getMinOrderAmount().setScale(2, RoundingMode.HALF_UP).toPlainString() + ".",
                    ZERO_MONEY
            );
        }

        BigDecimal discount = calculateDiscount(coupon, subtotal);
        return new CouponCheckResult(coupon.getCode(), true, "Coupon applied.", discount);
    }

    private Coupon validateAndLockCoupon(String code, Long userId, BigDecimal subtotal) {
        Coupon coupon = couponRepository.findByCodeIgnoreCaseForUpdate(code)
                .orElseThrow(() -> new BadRequestException("Invalid coupon code"));

        LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(coupon.getActive())) {
            throw new BadRequestException("This coupon is currently inactive");
        }
        if (now.isBefore(coupon.getValidFrom()) || now.isAfter(coupon.getValidUntil())) {
            throw new BadRequestException("This coupon has expired");
        }
        if (coupon.getUsageLimit() != null && coupon.getTimesUsed() >= coupon.getUsageLimit()) {
            throw new BadRequestException("This coupon has reached its maximum usage limit");
        }
        if (couponRedemptionRepository.existsByCoupon_IdAndUser_Id(coupon.getId(), userId)) {
            throw new BadRequestException("You have already redeemed this coupon");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BadRequestException("Order subtotal does not meet the minimum ₹"
                    + coupon.getMinOrderAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()
                    + " required for this coupon");
        }
        return coupon;
    }

    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = subtotal
                    .multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue().setScale(2, RoundingMode.HALF_UP);
        }

        if (coupon.getMaxDiscountAmount() != null && coupon.getMaxDiscountAmount().compareTo(ZERO_MONEY) >= 0) {
            discount = discount.min(coupon.getMaxDiscountAmount().setScale(2, RoundingMode.HALF_UP));
        }
        discount = discount.min(subtotal);
        if (discount.compareTo(ZERO_MONEY) < 0) {
            return ZERO_MONEY;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    private void commitCouponRedemption(Coupon coupon, User customer, Order order, BigDecimal discount) {
        coupon.setTimesUsed(coupon.getTimesUsed() + 1);
        couponRepository.saveAndFlush(coupon);
        couponRedemptionRepository.saveAndFlush(new CouponRedemption(coupon, customer, order, discount));
    }

    private void verifyIdempotentPayloadMatches(Order existing, PaymentMethod paymentMethod,
            String couponCode, String cookingNote, String deliveryNote, String requestedPin) {
        String existingCoupon = existing.getCouponCodeSnapshot() == null
                ? null
                : existing.getCouponCodeSnapshot().strip().toUpperCase(Locale.ROOT);
        if (existing.getPaymentMethod() != paymentMethod
                || !Objects.equals(existingCoupon, couponCode)
                || !Objects.equals(existing.getCookingInstructions(), cookingNote)
                || !Objects.equals(existing.getDeliveryInstructions(), deliveryNote)
                || (requestedPin != null && !requestedPin.isBlank()
                    && !Objects.equals(existing.getDeliveryPinCode(), requestedPin.strip()))) {
            throw new CartValidationException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_CONFLICT",
                    "This checkout request ID has already been used for different order parameters.", null);
        }
    }

    /**
     * After a successful payment retry, clear the cart only when its dishes and
     * quantities still match the unpaid order. Extra or changed lines stay in the cart.
     */
    private void clearCartWhenItStillMatchesOrder(User customer, Order order) {
        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);
        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty() || cart.getRestaurant() == null) {
            return;
        }
        if (order.getRestaurant() == null || !cart.getRestaurant().getId().equals(order.getRestaurant().getId())) {
            return;
        }

        Map<Long, Integer> expected = new HashMap<>();
        for (OrderItem item : order.getItems()) {
            if (item.getFoodItem() == null || item.getFoodItem().getId() == null || item.getQuantity() == null) {
                return;
            }
            expected.merge(item.getFoodItem().getId(), item.getQuantity(), Integer::sum);
        }
        Map<Long, Integer> actual = new HashMap<>();
        for (CartItem item : cart.getItems()) {
            if (item.getFoodItem() == null || item.getFoodItem().getId() == null || item.getQuantity() == null) {
                return;
            }
            actual.merge(item.getFoodItem().getId(), item.getQuantity(), Integer::sum);
        }
        if (!expected.equals(actual)) {
            return;
        }

        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.saveAndFlush(cart);
    }

    private void publishOrderConfirmedEmail(User customer, Restaurant restaurant, Order order) {
        eventPublisher.publishEvent(new OrderConfirmationMailListener.OrderConfirmedEmailEvent(
                order.getId(),
                customer.getEmail(),
                order.getDeliveryName(),
                restaurant.getName(),
                order.getPaymentMethod().name(),
                order.getPaymentStatus().name(),
                order.getDeliveryPinCode(),
                order.getTotalAmount()
        ));
    }

    private String generateServerPaymentReference() {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        return "SIM-UPI-" + token;
    }

    private String formatAddressSnapshot(CustomerAddress address) {
        StringBuilder sb = new StringBuilder(address.getAddressLine().strip());
        if (address.getLandmark() != null && !address.getLandmark().isBlank()) {
            sb.append(", ").append(address.getLandmark().strip());
        }
        if (address.getCity() != null && !address.getCity().isBlank()) {
            sb.append(", ").append(address.getCity().strip());
        }
        String combined = sb.toString();
        return combined.length() > 500 ? combined.substring(0, 500) : combined;
    }

    private String normalizeOptionalText(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.strip();
    }

    private String normalizeCouponCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.strip().toUpperCase(Locale.ROOT);
    }

    private CustomerAddress findOwnedAddress(Long addressId, Long customerId) {
        if (addressId == null || addressId <= 0) {
            throw new BadRequestException("Address ID must be a positive number");
        }
        CustomerAddress addr = customerAddressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved address not found"));
        if (!addr.getUser().getId().equals(customerId)) {
            throw new AccessDeniedException("Access denied");
        }
        return addr;
    }

    private User findActiveCustomer(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private User findActiveCustomerForUpdate(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private OrderResponse toOrderResponse(Order order, boolean idempotentReplay) {
        List<OrderResponse.OrderItemResponse> itemDtos = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(oi -> new OrderResponse.OrderItemResponse(
                        oi.getId(),
                        oi.getFoodItem() != null ? oi.getFoodItem().getId() : null,
                        oi.getFoodNameSnapshot(),
                        oi.getUnitPriceSnapshot().setScale(2, RoundingMode.HALF_UP),
                        oi.getQuantity(),
                        oi.getLineTotal().setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        List<OrderResponse.OrderStatusHistoryResponse> historyDtos =
                orderStatusHistoryRepository.findByOrder_IdOrderByCreatedAtAsc(order.getId())
                        .stream()
                        .map(h -> new OrderResponse.OrderStatusHistoryResponse(
                                h.getFromStatus(),
                                h.getToStatus(),
                                h.getNote(),
                                h.getCreatedAt()
                        ))
                        .toList();

        boolean kitchenQueued = isKitchenQueued(order);
        boolean paymentActionRequired = order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                && order.getPaymentStatus() == PaymentStatus.SIMULATED_FAILED
                && order.getStatus() == OrderStatus.PLACED;

        return new OrderResponse(
                order.getId(),
                order.getCheckoutRequestId(),
                order.getRestaurant().getId(),
                order.getRestaurant().getName(),
                order.getRestaurant().getCity(),
                order.getStatus(),
                order.getSubtotalAmount().setScale(2, RoundingMode.HALF_UP),
                order.getDeliveryFeeSnapshot().setScale(2, RoundingMode.HALF_UP),
                order.getCouponCodeSnapshot(),
                order.getDiscountAmount().setScale(2, RoundingMode.HALF_UP),
                order.getTotalAmount().setScale(2, RoundingMode.HALF_UP),
                order.getDeliveryName(),
                order.getDeliveryPhone(),
                order.getDeliveryAddress(),
                order.getDeliveryPinCode(),
                order.getCookingInstructions(),
                order.getDeliveryInstructions(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentReference(),
                order.getPaymentFailureReason(),
                order.getPaymentReversalReference(),
                order.getPaymentReversalAt(),
                kitchenQueued,
                paymentActionRequired,
                idempotentReplay,
                order.getCreatedAt(),
                order.getUpdatedAt(),
                itemDtos,
                historyDtos,
                orderLifecycleService.getPermittedActions(order, OrderActor.CUSTOMER)
        );
    }

    private OrderResponse toOrderSummaryResponse(Order order) {
        boolean kitchenQueued = isKitchenQueued(order);
        boolean paymentActionRequired = order.getPaymentMethod() == PaymentMethod.SIMULATED_UPI
                && order.getPaymentStatus() == PaymentStatus.SIMULATED_FAILED
                && order.getStatus() == OrderStatus.PLACED;

        return new OrderResponse(
                order.getId(),
                order.getCheckoutRequestId(),
                order.getRestaurant().getId(),
                order.getRestaurant().getName(),
                order.getRestaurant().getCity(),
                order.getStatus(),
                order.getSubtotalAmount().setScale(2, RoundingMode.HALF_UP),
                order.getDeliveryFeeSnapshot().setScale(2, RoundingMode.HALF_UP),
                order.getCouponCodeSnapshot(),
                order.getDiscountAmount().setScale(2, RoundingMode.HALF_UP),
                order.getTotalAmount().setScale(2, RoundingMode.HALF_UP),
                order.getDeliveryName(),
                order.getDeliveryPhone(),
                order.getDeliveryAddress(),
                order.getDeliveryPinCode(),
                order.getCookingInstructions(),
                order.getDeliveryInstructions(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getPaymentReference(),
                order.getPaymentFailureReason(),
                order.getPaymentReversalReference(),
                order.getPaymentReversalAt(),
                kitchenQueued,
                paymentActionRequired,
                false,
                order.getCreatedAt(),
                order.getUpdatedAt(),
                List.of(),
                List.of(),
                orderLifecycleService.getPermittedActions(order, OrderActor.CUSTOMER)
        );
    }

    private boolean isKitchenQueued(Order order) {
        return orderLifecycleService.isKitchenQueueEligible(order);
    }

    private record ItemEvaluationResult(
            BigDecimal subtotal,
            boolean allItemsValid,
            List<String> warnings,
            List<CartItemResponse> itemResponses
    ) {}

    private record CouponCheckResult(
            String appliedCode,
            boolean valid,
            String message,
            BigDecimal discount
    ) {}
}
