package com.quickbite.controller;

import com.quickbite.entity.AddressLabel;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.Coupon;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.DiscountType;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Order;
import com.quickbite.entity.PaymentStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.CartRepository;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.CouponRedemptionRepository;
import com.quickbite.repository.CouponRepository;
import com.quickbite.repository.CustomerAddressRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.OrderRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 10 transactional checkout, simulated UPI recovery, coupon redemption,
 * idempotent replay, ownership, and CSRF/role enforcement.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Phase10CheckoutIntegrationTests {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private RestaurantRepository restaurants;
    @Autowired private RestaurantServiceAreaRepository areas;
    @Autowired private CategoryRepository categories;
    @Autowired private FoodItemRepository foods;
    @Autowired private CustomerAddressRepository addresses;
    @Autowired private CartRepository carts;
    @Autowired private OrderRepository orders;
    @Autowired private CouponRepository coupons;
    @Autowired private CouponRedemptionRepository redemptions;
    @Autowired private EntityManager em;

    private record Fixture(
            User customer,
            User other,
            User owner,
            Restaurant restaurant,
            FoodItem food,
            CustomerAddress address
    ) {}

    private Fixture fixture() throws Exception {
        String suffix = UUID.randomUUID().toString();

        User customer = users.saveAndFlush(new User(
                "Customer", "c" + suffix + "@example.com", "hash", "9822011111", "Pune", Role.CUSTOMER));
        User other = users.saveAndFlush(new User(
                "Other", "x" + suffix + "@example.com", "hash", "9822022222", "Pune", Role.CUSTOMER));
        User owner = users.saveAndFlush(new User(
                "Owner", "o" + suffix + "@example.com", "hash", "9822033333", "Pune", Role.RESTAURANT_OWNER));

        Restaurant restaurant = new Restaurant("Kitchen", "Description", "Indian", "Deccan", "Pune", "9822033333");
        restaurant.setOwner(owner);
        restaurant.setPinCode("411004");
        restaurant.setDeliveryFee(new BigDecimal("20.00"));
        restaurant.setApprovalStatus(ApprovalStatus.APPROVED);
        restaurant.setActive(true);
        restaurant.setOpen(true);
        restaurant = restaurants.saveAndFlush(restaurant);

        areas.saveAndFlush(new RestaurantServiceArea(restaurant, "411004", "Deccan"));

        Category category = categories.saveAndFlush(new Category("P10-" + suffix, "Test"));
        FoodItem food = foods.saveAndFlush(new FoodItem(
                restaurant, category, "Meal", "Fresh", new BigDecimal("60.00"), true, true, null));

        CustomerAddress address = new CustomerAddress(
                customer, AddressLabel.HOME, "Customer", "9822011111", "12 FC Road", "411004", true);
        address.setCity("Pune");
        address = addresses.saveAndFlush(address);

        Fixture f = new Fixture(customer, other, owner, restaurant, food, address);
        addToCart(f, 1);
        return f;
    }

    private void addToCart(Fixture f, int quantity) throws Exception {
        mvc.perform(post("/api/cart/items")
                        .with(user(f.customer().getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodItemId\":" + f.food().getId()
                                + ",\"quantity\":" + quantity
                                + ",\"deliveryPinCode\":\"411004\"}"))
                .andExpect(status().isOk());
    }

    private String payload(Fixture f, String key, String method, String outcome, String coupon) {
        String couponJson = coupon == null ? "null" : "\"" + coupon + "\"";
        return "{"
                + "\"checkoutRequestId\":\"" + key + "\","
                + "\"deliveryAddressId\":" + f.address().getId() + ","
                + "\"deliveryPinCode\":\"411004\","
                + "\"paymentMethod\":\"" + method + "\","
                + "\"simulateOutcome\":\"" + outcome + "\","
                + "\"couponCode\":" + couponJson + ","
                + "\"cookingInstructions\":\"mild\","
                + "\"deliveryInstructions\":\"ring\""
                + "}";
    }

    private void checkout(Fixture f, String body, int expected) throws Exception {
        mvc.perform(post("/api/checkout")
                        .with(user(f.customer().getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expected));
    }

    private Order order(Fixture f, String key) {
        em.flush();
        em.clear();
        return orders.findByUser_IdAndCheckoutRequestId(f.customer().getId(), key).orElseThrow();
    }

    private void retrySuccess(Fixture f, long id) throws Exception {
        mvc.perform(post("/api/orders/{id}/retry-payment", id)
                        .with(user(f.customer().getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"simulateOutcome\":\"SUCCESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("SIMULATED_PAID"));
    }

    private int cartQuantity(Fixture f) {
        em.flush();
        em.clear();
        return carts.findDetailedByUserId(f.customer().getId())
                .map(c -> c.getItems().stream().mapToInt(i -> i.getQuantity()).sum())
                .orElse(0);
    }

    @Test
    void successfulCodCheckout() throws Exception {
        Fixture f = fixture();
        checkout(f, payload(f, "cod-00001", "COD", "SUCCESS", null), 201);

        Order o = order(f, "cod-00001");
        assertEquals(PaymentStatus.PENDING, o.getPaymentStatus());
        assertEquals(0, new BigDecimal("80.00").compareTo(o.getTotalAmount()));
        assertEquals(0, cartQuantity(f));
    }

    @Test
    void successfulSimulatedUpiCheckout() throws Exception {
        Fixture f = fixture();
        checkout(f, payload(f, "upi-00001", "SIMULATED_UPI", "SUCCESS", null), 201);

        assertEquals(PaymentStatus.SIMULATED_PAID, order(f, "upi-00001").getPaymentStatus());
        assertEquals(0, cartQuantity(f));
    }

    @Test
    void failedPaymentPreservesCartAndExcludesKitchen() throws Exception {
        Fixture f = fixture();
        checkout(f, payload(f, "fail-0001", "SIMULATED_UPI", "FAILURE", null), 201);

        Order o = order(f, "fail-0001");
        assertEquals(PaymentStatus.SIMULATED_FAILED, o.getPaymentStatus());
        assertEquals(1, cartQuantity(f));
        assertTrue(orders.findKitchenEligibleOrdersByRestaurantId(f.restaurant().getId()).stream()
                .noneMatch(x -> x.getId().equals(o.getId())));
    }

    @Test
    void successfulPaymentRetry() throws Exception {
        Fixture f = fixture();
        checkout(f, payload(f, "retry-001", "SIMULATED_UPI", "FAILURE", null), 201);

        long id = order(f, "retry-001").getId();
        retrySuccess(f, id);

        assertEquals(PaymentStatus.SIMULATED_PAID, order(f, "retry-001").getPaymentStatus());
        assertTrue(orders.findKitchenEligibleOrdersByRestaurantId(f.restaurant().getId()).stream()
                .anyMatch(x -> x.getId().equals(id)));
        assertEquals(0, cartQuantity(f));
    }

    @Test
    void duplicateCheckoutReplaysSingleOrder() throws Exception {
        Fixture f = fixture();
        String body = payload(f, "duplicate-1", "COD", "SUCCESS", null);
        checkout(f, body, 201);
        long id = order(f, "duplicate-1").getId();

        checkout(f, body, 200);

        assertEquals(id, order(f, "duplicate-1").getId());
        assertEquals(1, orders.findByUser_IdOrderByCreatedAtDesc(f.customer().getId()).size());
    }

    @Test
    void replayAfterCartChangesPreservesNewCart() throws Exception {
        Fixture f = fixture();
        String body = payload(f, "cart-replay", "COD", "SUCCESS", null);
        checkout(f, body, 201);
        long id = order(f, "cart-replay").getId();

        addToCart(f, 2);
        checkout(f, body, 200);

        assertEquals(id, order(f, "cart-replay").getId());
        assertEquals(2, cartQuantity(f));
    }

    @Test
    void replayAfterAddressChangesPreservesSnapshot() throws Exception {
        Fixture f = fixture();
        String body = payload(f, "address-replay", "COD", "SUCCESS", null);
        checkout(f, body, 201);
        String original = order(f, "address-replay").getDeliveryAddress();

        CustomerAddress a = addresses.findById(f.address().getId()).orElseThrow();
        a.setCity("Mumbai");
        addresses.saveAndFlush(a);

        checkout(f, body, 200);
        assertEquals(original, order(f, "address-replay").getDeliveryAddress());
    }

    @Test
    void retryPreservesModifiedCart() throws Exception {
        Fixture f = fixture();
        checkout(f, payload(f, "modified-cart", "SIMULATED_UPI", "FAILURE", null), 201);
        long id = order(f, "modified-cart").getId();

        addToCart(f, 1);
        retrySuccess(f, id);

        assertEquals(2, cartQuantity(f));
    }

    @Test
    void otherCustomerCannotAccessOrder() throws Exception {
        Fixture f = fixture();
        checkout(f, payload(f, "private-order", "COD", "SUCCESS", null), 201);
        long id = order(f, "private-order").getId();

        mvc.perform(get("/api/orders/{id}", id)
                        .with(user(f.other().getEmail()).roles("CUSTOMER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void couponRedemptionOccursOnceAfterPayment() throws Exception {
        Fixture f = fixture();

        Coupon c = new Coupon();
        c.setCode("C" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        c.setDiscountType(DiscountType.FIXED);
        c.setDiscountValue(new BigDecimal("10.00"));
        c.setMinOrderAmount(BigDecimal.ZERO);
        c.setValidFrom(LocalDateTime.now().minusDays(1));
        c.setValidUntil(LocalDateTime.now().plusDays(1));
        c = coupons.saveAndFlush(c);

        String body = payload(f, "coupon-test", "SIMULATED_UPI", "FAILURE", c.getCode());
        checkout(f, body, 201);
        long id = order(f, "coupon-test").getId();

        assertFalse(redemptions.existsByCoupon_IdAndUser_Id(c.getId(), f.customer().getId()));

        retrySuccess(f, id);

        // Idempotent replay of the original checkout key must return the paid order once.
        mvc.perform(post("/api/checkout")
                        .with(user(f.customer().getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.idempotentReplay").value(true))
                .andExpect(jsonPath("$.data.paymentStatus").value("SIMULATED_PAID"));

        em.flush();
        em.clear();
        assertTrue(redemptions.existsByCoupon_IdAndUser_Id(c.getId(), f.customer().getId()));
        assertEquals(1, coupons.findById(c.getId()).orElseThrow().getTimesUsed());
        assertEquals(0, new BigDecimal("10.00").compareTo(order(f, "coupon-test").getDiscountAmount()));
    }

    @Test
    void checkoutEnforcesRoleAndCsrf() throws Exception {
        Fixture f = fixture();
        String body = payload(f, "security-test", "COD", "SUCCESS", null);

        mvc.perform(post("/api/checkout")
                        .with(user(f.customer().getEmail()).roles("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/checkout")
                        .with(user(f.owner().getEmail()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        assertTrue(orders.findByUser_IdAndCheckoutRequestId(f.customer().getId(), "security-test").isEmpty());
    }
}
