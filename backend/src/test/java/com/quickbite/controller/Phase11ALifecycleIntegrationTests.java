package com.quickbite.controller;

import com.quickbite.dto.order.OrderLifecycleAction;
import com.quickbite.dto.order.OwnerOrderResponse;
import com.quickbite.dto.order.PermittedActionResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Coupon;
import com.quickbite.entity.CouponRedemption;
import com.quickbite.entity.DiscountType;
import com.quickbite.entity.Order;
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
import com.quickbite.service.OrderLifecycleService;
import com.quickbite.service.OrderLifecycleService.OrderActor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 11A lifecycle policy, ownership, active queue, contract, and concurrency tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase11ALifecycleIntegrationTests {

    @Autowired private UserRepository users;
    @Autowired private RestaurantRepository restaurants;
    @Autowired private OrderRepository orders;
    @Autowired private OrderStatusHistoryRepository history;
    @Autowired private CouponRepository coupons;
    @Autowired private CouponRedemptionRepository couponRedemptions;
    @Autowired private OrderLifecycleService lifecycle;
    @Autowired private TransactionTemplate transactionTemplate;

    private record Fixture(
            User customer,
            User otherCustomer,
            User owner,
            User otherOwner,
            Restaurant restaurant,
            Restaurant otherRestaurant
    ) {}

    private Fixture fixture() {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        User customer = users.saveAndFlush(new User(
                "Customer", "p11c" + suffix + "@example.com", "hash", "9822011111", "Pune", Role.CUSTOMER));
        User otherCustomer = users.saveAndFlush(new User(
                "Other", "p11x" + suffix + "@example.com", "hash", "9822022222", "Pune", Role.CUSTOMER));
        User owner = users.saveAndFlush(new User(
                "Owner", "p11o" + suffix + "@example.com", "hash", "9822033333", "Pune", Role.RESTAURANT_OWNER));
        User otherOwner = users.saveAndFlush(new User(
                "Other Owner", "p11z" + suffix + "@example.com", "hash", "9822044444", "Pune", Role.RESTAURANT_OWNER));

        Restaurant restaurant = restaurant(owner, "Kitchen " + suffix);
        Restaurant otherRestaurant = restaurant(otherOwner, "Other " + suffix);
        return new Fixture(customer, otherCustomer, owner, otherOwner, restaurant, otherRestaurant);
    }

    private Restaurant restaurant(User owner, String name) {
        Restaurant r = new Restaurant(name, "Description", "Indian", "Address", "Pune", "9822033333");
        r.setOwner(owner);
        r.setPinCode("411004");
        r.setApprovalStatus(ApprovalStatus.APPROVED);
        r.setActive(true);
        r.setOpen(true);
        return restaurants.saveAndFlush(r);
    }

    private Order order(Fixture f, OrderStatus status, PaymentMethod method, PaymentStatus paymentStatus) {
        String key = "p11-" + UUID.randomUUID().toString().replace("-", "");
        Order o = new Order(
                f.customer(),
                f.restaurant(),
                key,
                status,
                new BigDecimal("100.00"),
                new BigDecimal("20.00"),
                new BigDecimal("120.00"),
                "Customer",
                "9822011111",
                "12 FC Road, Pune",
                "411004"
        );
        o.setPaymentMethod(method);
        o.setPaymentStatus(paymentStatus);
        return orders.saveAndFlush(o);
    }

    private Order orderAtOtherRestaurant(Fixture f, OrderStatus status) {
        String key = "p11-" + UUID.randomUUID().toString().replace("-", "");
        Order o = new Order(
                f.customer(),
                f.otherRestaurant(),
                key,
                status,
                new BigDecimal("100.00"),
                new BigDecimal("20.00"),
                new BigDecimal("120.00"),
                "Customer",
                "9822011111",
                "12 FC Road, Pune",
                "411004"
        );
        o.setPaymentMethod(PaymentMethod.COD);
        o.setPaymentStatus(PaymentStatus.PENDING);
        return orders.saveAndFlush(o);
    }

    @Test
    void permittedLifecycleTransitionsPersistAtomicHistory() {
        Fixture f = fixture();
        Order o = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);

        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.CONFIRMED,
                OrderActor.RESTAURANT_OWNER, "Accepted");
        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.PREPARING,
                OrderActor.RESTAURANT_OWNER, "Preparation started");
        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.READY,
                OrderActor.RESTAURANT_OWNER, "Ready");
        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.OUT_FOR_DELIVERY,
                OrderActor.RESTAURANT_OWNER, "Out");
        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.DELIVERED,
                OrderActor.RESTAURANT_OWNER, "Delivered");

        Order saved = orders.findById(o.getId()).orElseThrow();
        List<OrderStatusHistory> history = this.history.findByOrder_IdOrderByCreatedAtAsc(o.getId());
        assertEquals(OrderStatus.DELIVERED, saved.getStatus());
        assertEquals(5, history.size());
        assertEquals(OrderStatus.PLACED, history.get(0).getFromStatus());
        assertEquals(OrderStatus.CONFIRMED, history.get(0).getToStatus());
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, history.get(4).getFromStatus());
        assertEquals(OrderStatus.DELIVERED, history.get(4).getToStatus());
    }

    @Test
    void rejectedSkippedBackwardTerminalAndDuplicateRequests() {
        Fixture f = fixture();
        Order skipped = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        assertThrows(BadRequestException.class, () ->
                lifecycle.transitionOrder(f.owner().getEmail(), skipped.getId(), OrderStatus.PREPARING,
                        OrderActor.RESTAURANT_OWNER, "Skipped"));

        Order backward = order(f, OrderStatus.PREPARING, PaymentMethod.COD, PaymentStatus.PENDING);
        assertThrows(BadRequestException.class, () ->
                lifecycle.transitionOrder(f.owner().getEmail(), backward.getId(), OrderStatus.CONFIRMED,
                        OrderActor.RESTAURANT_OWNER, "Backward"));

        Order terminal = order(f, OrderStatus.DELIVERED, PaymentMethod.COD, PaymentStatus.PENDING);
        assertThrows(BadRequestException.class, () ->
                lifecycle.transitionOrder(f.owner().getEmail(), terminal.getId(), OrderStatus.CONFIRMED,
                        OrderActor.RESTAURANT_OWNER, "Reopen"));

        Order duplicate = order(f, OrderStatus.CONFIRMED, PaymentMethod.COD, PaymentStatus.PENDING);
        lifecycle.transitionOrder(f.owner().getEmail(), duplicate.getId(), OrderStatus.CONFIRMED,
                OrderActor.RESTAURANT_OWNER, "Duplicate");
        assertEquals(0, history.findByOrder_IdOrderByCreatedAtAsc(duplicate.getId()).size());

        assertEquals(0, history.findByOrder_IdOrderByCreatedAtAsc(skipped.getId()).size());
        assertEquals(0, history.findByOrder_IdOrderByCreatedAtAsc(backward.getId()).size());
        assertEquals(0, history.findByOrder_IdOrderByCreatedAtAsc(terminal.getId()).size());
    }

    @Test
    void customerAndCrossRestaurantPermissionEnforcement() {
        Fixture f = fixture();
        Order o = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);

        assertThrows(AccessDeniedException.class, () ->
                lifecycle.transitionOrder(f.customer().getEmail(), o.getId(), OrderStatus.CONFIRMED,
                        OrderActor.CUSTOMER, "Customer owner action"));
        assertThrows(BadRequestException.class, () ->
                lifecycle.transitionOrder(f.customer().getEmail(), o.getId(), OrderStatus.CANCELLED,
                        OrderActor.CUSTOMER, "Customer cancellation"));

        Order other = orderAtOtherRestaurant(f, OrderStatus.PLACED);
        assertThrows(ResourceNotFoundException.class, () ->
                lifecycle.transitionOrder(f.owner().getEmail(), other.getId(), OrderStatus.CONFIRMED,
                        OrderActor.RESTAURANT_OWNER, "Cross restaurant"));
    }

    @Test
    void activeKitchenQueueExcludesUnpaidCancelledRejectedAndDelivered() {
        Fixture f = fixture();
        Order codPlaced = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order paidUpiConfirmed = order(f, OrderStatus.CONFIRMED, PaymentMethod.SIMULATED_UPI,
                PaymentStatus.SIMULATED_PAID);
        Order failedUpi = order(f, OrderStatus.PLACED, PaymentMethod.SIMULATED_UPI,
                PaymentStatus.SIMULATED_FAILED);
        Order cancelled = order(f, OrderStatus.CANCELLED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order rejected = order(f, OrderStatus.REJECTED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order delivered = order(f, OrderStatus.DELIVERED, PaymentMethod.COD, PaymentStatus.PENDING);

        List<Long> ids = orders.findKitchenEligibleOrdersByRestaurantId(f.restaurant().getId())
                .stream().map(Order::getId).toList();
        assertTrue(ids.contains(codPlaced.getId()));
        assertTrue(ids.contains(paidUpiConfirmed.getId()));
        assertFalse(ids.contains(failedUpi.getId()));
        assertFalse(ids.contains(cancelled.getId()));
        assertFalse(ids.contains(rejected.getId()));
        assertFalse(ids.contains(delivered.getId()));
    }

    @Test
    void ownerReadContractsAndPermittedActionsAreStateDerived() {
        Fixture f = fixture();
        Order placed = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order failed = order(f, OrderStatus.PLACED, PaymentMethod.SIMULATED_UPI,
                PaymentStatus.SIMULATED_FAILED);

        List<OwnerOrderResponse> list = lifecycle.getOwnerOrders(f.owner().getEmail());
        assertTrue(list.stream().anyMatch(o -> o.id().equals(placed.getId())));
        assertTrue(list.stream().anyMatch(o -> o.id().equals(failed.getId())));
        OwnerOrderResponse summary = list.stream().filter(o -> o.id().equals(placed.getId())).findFirst().orElseThrow();
        assertNull(summary.deliveryAddress());
        assertTrue(summary.permittedActions().stream()
                .anyMatch(a -> a.action() == OrderLifecycleAction.ACCEPT && a.enabled()));

        OwnerOrderResponse detail = lifecycle.getOwnerOrder(f.owner().getEmail(), placed.getId());
        assertEquals("12 FC Road, Pune", detail.deliveryAddress());
        assertNotNull(detail.permittedActions());

        List<PermittedActionResponse> customerActions =
                lifecycle.getPermittedActions(placed, OrderActor.CUSTOMER);
        assertEquals(1, customerActions.size());
        assertEquals(OrderLifecycleAction.CANCEL_ORDER, customerActions.get(0).action());
        assertFalse(customerActions.get(0).enabled());
    }

    @Test
    void concurrentCompetingTransitionsAllowOnlyOneSuccess() throws Exception {
        Fixture f = fixture();
        Order o = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();

        Future<?> first = pool.submit(() -> {
            ready.countDown();
            try {
                start.await();
                transactionTemplate.executeWithoutResult(status ->
                        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.CONFIRMED,
                                OrderActor.RESTAURANT_OWNER, "Concurrent accept"));
                success.incrementAndGet();
            } catch (Exception ex) {
                failure.incrementAndGet();
            }
        });
        Future<?> second = pool.submit(() -> {
            ready.countDown();
            try {
                start.await();
                transactionTemplate.executeWithoutResult(status ->
                        lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.REJECTED,
                                OrderActor.RESTAURANT_OWNER, "Concurrent reject"));
                success.incrementAndGet();
            } catch (Exception ex) {
                failure.incrementAndGet();
            }
        });
        ready.await();
        start.countDown();
        first.get();
        second.get();
        pool.shutdown();

        assertEquals(1, success.get());
        assertEquals(1, failure.get());
        Order saved = orders.findById(o.getId()).orElseThrow();
        assertTrue(saved.getStatus() == OrderStatus.CONFIRMED || saved.getStatus() == OrderStatus.REJECTED);
        assertEquals(1, history.findByOrder_IdOrderByCreatedAtAsc(o.getId()).size());
    }

    @Test
    void failedTransitionLeavesOrderAndHistoryUnchanged() {
        Fixture f = fixture();
        Order o = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        assertThrows(BadRequestException.class, () ->
                lifecycle.transitionOrder(f.owner().getEmail(), o.getId(), OrderStatus.READY,
                        OrderActor.RESTAURANT_OWNER, "Skipped"));
        Order saved = orders.findById(o.getId()).orElseThrow();
        assertEquals(OrderStatus.PLACED, saved.getStatus());
        assertEquals(0, history.findByOrder_IdOrderByCreatedAtAsc(o.getId()).size());
    }

    @Test
    void acceptStartPreparationAndReadyFlow() {
        Fixture f = fixture();
        Order o = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        lifecycle.acceptOrder(f.owner().getEmail(), o.getId());
        lifecycle.startPreparation(f.owner().getEmail(), o.getId());
        lifecycle.markReady(f.owner().getEmail(), o.getId());
        Order saved = orders.findById(o.getId()).orElseThrow();
        assertEquals(OrderStatus.READY, saved.getStatus());
        assertEquals(3, history.findByOrder_IdOrderByCreatedAtAsc(o.getId()).size());
    }

    @Test
    void codRejectAllowedPaidDemoRejectBlocked() {
        Fixture f = fixture();
        Order cod = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        lifecycle.rejectOrder(f.owner().getEmail(), cod.getId(), "Kitchen closed");
        assertEquals(OrderStatus.REJECTED, orders.findById(cod.getId()).orElseThrow().getStatus());

        Order paid = order(f, OrderStatus.PLACED, PaymentMethod.SIMULATED_UPI,
                PaymentStatus.SIMULATED_PAID);
        assertThrows(BadRequestException.class, () ->
                lifecycle.rejectOrder(f.owner().getEmail(), paid.getId(), "Paid rejection"));
        assertEquals(OrderStatus.PLACED, orders.findById(paid.getId()).orElseThrow().getStatus());
    }

    @Test
    void exactCapacityAndBusyModePolicy() {
        Fixture f = fixture();
        lifecycle.updateCapacity(f.owner().getEmail(), 1);
        Order first = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order second = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        lifecycle.acceptOrder(f.owner().getEmail(), first.getId());
        assertThrows(BadRequestException.class, () ->
                lifecycle.acceptOrder(f.owner().getEmail(), second.getId()));

        lifecycle.updateCapacity(f.owner().getEmail(), 10);
        lifecycle.updateBusyMode(f.owner().getEmail(), true);
        Order busy = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        assertThrows(BadRequestException.class, () ->
                lifecycle.acceptOrder(f.owner().getEmail(), busy.getId()));
        lifecycle.updateBusyMode(f.owner().getEmail(), false);
        lifecycle.acceptOrder(f.owner().getEmail(), busy.getId());
        lifecycle.updateBusyMode(f.owner().getEmail(), true);
        lifecycle.startPreparation(f.owner().getEmail(), busy.getId());
        lifecycle.markReady(f.owner().getEmail(), busy.getId());
        assertEquals(OrderStatus.READY, orders.findById(busy.getId()).orElseThrow().getStatus());
    }

    @Test
    void reducedCapacityDoesNotModifyExistingWork() {
        Fixture f = fixture();
        lifecycle.updateCapacity(f.owner().getEmail(), 10);
        Order first = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order second = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        lifecycle.acceptOrder(f.owner().getEmail(), first.getId());
        lifecycle.acceptOrder(f.owner().getEmail(), second.getId());
        lifecycle.updateCapacity(f.owner().getEmail(), 1);
        assertTrue(lifecycle.getOperations(f.owner().getEmail()).workloadExceedsCapacity());
        lifecycle.startPreparation(f.owner().getEmail(), first.getId());
        lifecycle.markReady(f.owner().getEmail(), first.getId());
        assertEquals(OrderStatus.READY, orders.findById(first.getId()).orElseThrow().getStatus());
    }

    @Test
    void concurrentAcceptForLastCapacitySlotAllowsOne() throws Exception {
        Fixture f = fixture();
        lifecycle.updateCapacity(f.owner().getEmail(), 1);
        Order first = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        Order second = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        Future<?> one = pool.submit(() -> {
            ready.countDown();
            try {
                start.await();
                transactionTemplate.executeWithoutResult(status ->
                        lifecycle.acceptOrder(f.owner().getEmail(), first.getId()));
                success.incrementAndGet();
            } catch (Exception ex) {
                failure.incrementAndGet();
            }
        });
        Future<?> two = pool.submit(() -> {
            ready.countDown();
            try {
                start.await();
                transactionTemplate.executeWithoutResult(status ->
                        lifecycle.acceptOrder(f.owner().getEmail(), second.getId()));
                success.incrementAndGet();
            } catch (Exception ex) {
                failure.incrementAndGet();
            }
        });
        ready.await();
        start.countDown();
        one.get();
        two.get();
        pool.shutdown();
        assertEquals(1, success.get());
        assertEquals(1, failure.get());
        assertEquals(1, lifecycle.getOperations(f.owner().getEmail()).activeOrderCount());
    }

    @Test
    void crossRestaurantAcceptRejected() {
        Fixture f = fixture();
        Order other = orderAtOtherRestaurant(f, OrderStatus.PLACED);
        assertThrows(ResourceNotFoundException.class, () ->
                lifecycle.acceptOrder(f.owner().getEmail(), other.getId()));
    }

    @Test
    void capacityValidationAcceptsOneToOneHundredAndRejectsOutsideRange() {
        Fixture f = fixture();
        lifecycle.updateCapacity(f.owner().getEmail(), 1);
        assertEquals(1, lifecycle.getOperations(f.owner().getEmail()).maximumCapacity());
        lifecycle.updateCapacity(f.owner().getEmail(), 100);
        assertEquals(100, lifecycle.getOperations(f.owner().getEmail()).maximumCapacity());
        assertThrows(BadRequestException.class, () ->
                lifecycle.updateCapacity(f.owner().getEmail(), 0));
        assertThrows(BadRequestException.class, () ->
                lifecycle.updateCapacity(f.owner().getEmail(), 101));
    }

    @Test
    void preparationMonitoringUsesPersistedHistoryAndAttentionThreshold() {
        Fixture f = fixture();
        Order o = order(f, OrderStatus.PREPARING, PaymentMethod.COD, PaymentStatus.PENDING);
        OrderStatusHistory preparing = new OrderStatusHistory(
                o,
                OrderStatus.CONFIRMED,
                OrderStatus.PREPARING,
                f.owner(),
                "Preparation started"
        );
        preparing.setCreatedAt(LocalDateTime.now().minusMinutes(40));
        history.saveAndFlush(preparing);

        OwnerOrderResponse detail = lifecycle.getOwnerOrder(f.owner().getEmail(), o.getId());
        assertTrue(detail.preparationElapsedMinutes() >= 40);
        assertTrue(detail.needsAttention());
        assertTrue(detail.attentionReason().contains("30-minute"));
    }

    @Test
    void paidDemoCancellationRestoresCouponAndCreatesReversalReference() {
        Fixture f = fixture();
        Coupon coupon = new Coupon();
        coupon.setCode("CANCEL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        coupon.setDiscountType(DiscountType.FIXED);
        coupon.setDiscountValue(new BigDecimal("10.00"));
        coupon.setMinOrderAmount(BigDecimal.ZERO);
        coupon.setValidFrom(LocalDateTime.now().minusDays(1));
        coupon.setValidUntil(LocalDateTime.now().plusDays(1));
        coupon.setTimesUsed(1);
        coupon = coupons.saveAndFlush(coupon);

        Order o = order(f, OrderStatus.PLACED, PaymentMethod.SIMULATED_UPI,
                PaymentStatus.SIMULATED_PAID);
        o.setCouponCodeSnapshot(coupon.getCode());
        o = orders.saveAndFlush(o);
        couponRedemptions.saveAndFlush(new CouponRedemption(coupon, f.customer(), o, new BigDecimal("10.00")));

        lifecycle.cancelBeforeAcceptance(f.customer().getEmail(), o.getId());
        Order saved = orders.findById(o.getId()).orElseThrow();
        assertEquals(OrderStatus.CANCELLED, saved.getStatus());
        assertNotNull(saved.getPaymentReversalReference());
        assertNotNull(saved.getPaymentReversalAt());
        assertFalse(couponRedemptions.existsByOrder_Id(o.getId()));
        assertEquals(0, coupons.findById(coupon.getId()).orElseThrow().getTimesUsed());
    }

    @Test
    void deliveryProgressionReleasesCapacityAndDuplicateDeliveryIsSafe() {
        Fixture f = fixture();
        lifecycle.updateCapacity(f.owner().getEmail(), 1);
        Order o = order(f, OrderStatus.PLACED, PaymentMethod.COD, PaymentStatus.PENDING);
        lifecycle.acceptOrder(f.owner().getEmail(), o.getId());
        lifecycle.startPreparation(f.owner().getEmail(), o.getId());
        lifecycle.markReady(f.owner().getEmail(), o.getId());
        lifecycle.markOutForDelivery(f.owner().getEmail(), o.getId());
        assertEquals(0, lifecycle.getOperations(f.owner().getEmail()).activeOrderCount());
        lifecycle.confirmDelivered(f.owner().getEmail(), o.getId());
        lifecycle.confirmDelivered(f.owner().getEmail(), o.getId());
        assertEquals(OrderStatus.DELIVERED, orders.findById(o.getId()).orElseThrow().getStatus());
        assertEquals(5, history.findByOrder_IdOrderByCreatedAtAsc(o.getId()).size());
    }
}
