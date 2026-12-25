package com.quickbite.repository;

import com.quickbite.entity.AddressLabel;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.PasswordResetToken;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;

import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.FoodItem;
import java.math.BigDecimal;

import com.quickbite.entity.Cart;
import com.quickbite.entity.CartItem;
import com.quickbite.entity.Coupon;
import com.quickbite.entity.CouponRedemption;
import com.quickbite.entity.DiscountType;
import com.quickbite.entity.Favorite;

import com.quickbite.entity.Order;
import com.quickbite.entity.OrderItem;
import com.quickbite.entity.OrderStatus;
import com.quickbite.entity.OrderStatusHistory;
import com.quickbite.entity.Review;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositoryIntegrationTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private FoodItemRepository foodItemRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private RestaurantServiceAreaRepository restaurantServiceAreaRepository;

    @Autowired
    private OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private CouponRedemptionRepository couponRedemptionRepository;

    @Autowired
    private CustomerAddressRepository customerAddressRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void verifyAllSixteenRepositoriesAreAvailable() {

        assertThat(userRepository).isNotNull();
        assertThat(restaurantRepository).isNotNull();
        assertThat(categoryRepository).isNotNull();
        assertThat(foodItemRepository).isNotNull();
        assertThat(cartRepository).isNotNull();
        assertThat(cartItemRepository).isNotNull();
        assertThat(orderRepository).isNotNull();
        assertThat(orderItemRepository).isNotNull();
        assertThat(restaurantServiceAreaRepository).isNotNull();
        assertThat(orderStatusHistoryRepository).isNotNull();
        assertThat(favoriteRepository).isNotNull();
        assertThat(reviewRepository).isNotNull();
        assertThat(couponRepository).isNotNull();
        assertThat(couponRedemptionRepository).isNotNull();
        assertThat(customerAddressRepository).isNotNull();
        assertThat(passwordResetTokenRepository).isNotNull();
    }

    @Test
    void shouldSaveAndFindUserByEmail() {

        String email = "test-" + UUID.randomUUID()
                + "@example.com";

        User user = new User();

        user.setFullName("Test Customer");
        user.setEmail(email);
        user.setPasswordHash("test-only-password-hash");
        user.setPhone("9876543210");
        user.setAddress("Test Delivery Address");
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        User savedUser = userRepository.saveAndFlush(user);

        Long userId = savedUser.getId();

        entityManager.clear();

        assertThat(userId).isNotNull();

        assertThat(userRepository.existsByEmail(email))
                .isTrue();

        assertThat(userRepository.findByEmail(email))
                .isPresent()
                .hasValueSatisfying(foundUser -> {

                    assertThat(foundUser.getId())
                            .isEqualTo(userId);

                    assertThat(foundUser.getFullName())
                            .isEqualTo("Test Customer");

                    assertThat(foundUser.getRole())
                            .isEqualTo(Role.CUSTOMER);
                });
    }

    @Test
    void shouldSaveAndFindCategoryIgnoringCase() {

        String categoryName = "Test-" + UUID.randomUUID();

        Category category = new Category();

        category.setName(categoryName);
        category.setDescription("Integration test category");
        category.setActive(true);

        Category savedCategory =
                categoryRepository.saveAndFlush(category);

        Long categoryId = savedCategory.getId();

        entityManager.clear();

        assertThat(categoryId).isNotNull();

        assertThat(categoryRepository
                .existsByNameIgnoreCase(
                        categoryName.toUpperCase(
                                java.util.Locale.ROOT)))
                .isTrue();

        assertThat(categoryRepository
                .findByNameIgnoreCase(
                        categoryName.toLowerCase(
                                java.util.Locale.ROOT)))
                .isPresent()
                .hasValueSatisfying(foundCategory -> {

                    assertThat(foundCategory.getId())
                            .isEqualTo(categoryId);

                    assertThat(foundCategory.getActive())
                            .isTrue();
                });

        assertThat(categoryRepository
                .findByActiveTrueOrderByNameAsc())
                .extracting(Category::getId)
                .contains(categoryId);
    }

    @Test
void shouldSaveAndSearchRestaurant() {

    String restaurantName = "Test-Restaurant-" + UUID.randomUUID();

    Restaurant restaurant = new Restaurant();

    restaurant.setName(restaurantName);
    restaurant.setDescription("Integration test restaurant");
    restaurant.setCuisineType("Indian");
    restaurant.setAddress("Test Restaurant Address");
    restaurant.setCity("Pune");
    restaurant.setPhone("9876543210");
    restaurant.setOpen(true);
    restaurant.setRating(new BigDecimal("4.50"));

    Long restaurantId = restaurantRepository
            .saveAndFlush(restaurant).getId();

    entityManager.clear();

    assertThat(restaurantId).isNotNull();

    assertThat(restaurantRepository.findByOpenTrue())
            .extracting(Restaurant::getId)
            .contains(restaurantId);

    assertThat(restaurantRepository.findByCityIgnoreCase("pune"))
            .extracting(Restaurant::getId)
            .contains(restaurantId);

    assertThat(restaurantRepository
            .findByCuisineTypeIgnoreCase("indian"))
            .extracting(Restaurant::getId)
            .contains(restaurantId);

    assertThat(restaurantRepository
            .findByNameContainingIgnoreCase(restaurantName))
            .extracting(Restaurant::getId)
            .contains(restaurantId);

    assertThat(restaurantRepository
            .findByOpenTrueOrderByRatingDesc())
            .extracting(Restaurant::getId)
            .contains(restaurantId);
}
@Test
void shouldSaveAndFilterFoodItems() {

    Restaurant restaurant = new Restaurant();

    restaurant.setName("Test-Restaurant-" + UUID.randomUUID());
    restaurant.setDescription("Test restaurant");
    restaurant.setCuisineType("Indian");
    restaurant.setAddress("Test Address");
    restaurant.setCity("Pune");
    restaurant.setPhone("9876543210");
    restaurant.setOpen(true);
    restaurant.setRating(new BigDecimal("4.00"));

    restaurant = restaurantRepository.saveAndFlush(restaurant);

    Category category = new Category();

    category.setName("Test-Category-" + UUID.randomUUID());
    category.setDescription("Test food category");
    category.setActive(true);

    category = categoryRepository.saveAndFlush(category);

    String foodName = "Test-Pizza-" + UUID.randomUUID();

    FoodItem foodItem = new FoodItem();

    foodItem.setRestaurant(restaurant);
    foodItem.setCategory(category);
    foodItem.setName(foodName);
    foodItem.setDescription("Test vegetarian pizza");
    foodItem.setPrice(new BigDecimal("249.00"));
    foodItem.setAvailable(true);
    foodItem.setVegetarian(true);

    Long foodItemId = foodItemRepository
            .saveAndFlush(foodItem).getId();

    Long restaurantId = restaurant.getId();
    Long categoryId = category.getId();

    entityManager.clear();

    assertThat(foodItemId).isNotNull();

    assertThat(foodItemRepository
            .findByRestaurant_Id(restaurantId))
            .extracting(FoodItem::getId)
            .contains(foodItemId);

    assertThat(foodItemRepository
            .findByRestaurant_IdAndAvailableTrue(restaurantId))
            .extracting(FoodItem::getId)
            .contains(foodItemId);

    assertThat(foodItemRepository
            .findByCategory_IdAndAvailableTrue(categoryId))
            .extracting(FoodItem::getId)
            .contains(foodItemId);

    assertThat(foodItemRepository
            .findByNameContainingIgnoreCaseAndAvailableTrue(foodName))
            .extracting(FoodItem::getId)
            .contains(foodItemId);

    assertThat(foodItemRepository
            .findByRestaurant_IdAndCategory_IdAndAvailableTrue(
                    restaurantId, categoryId))
            .extracting(FoodItem::getId)
            .contains(foodItemId);

    assertThat(foodItemRepository
            .findByRestaurant_IdAndVegetarianTrueAndAvailableTrue(
                    restaurantId))
            .extracting(FoodItem::getId)
            .contains(foodItemId);
}

@Test
void shouldSaveAndFindCartByUser() {

    User user = new User();

    user.setFullName("Test Cart Customer");
    user.setEmail("cart-" + UUID.randomUUID()
            + "@example.com");
    user.setPasswordHash("test-only-password-hash");
    user.setPhone("9876543210");
    user.setAddress("Test Delivery Address");
    user.setRole(Role.CUSTOMER);
    user.setActive(true);

    user = userRepository.saveAndFlush(user);

    Long userId = user.getId();

    assertThat(cartRepository.existsByUser_Id(userId))
            .isFalse();

    Cart cart = new Cart();

    cart.setUser(user);
    cart.setRestaurant(null);

    Long cartId = cartRepository
            .saveAndFlush(cart).getId();

    entityManager.clear();

    assertThat(cartId).isNotNull();

    assertThat(cartRepository.existsByUser_Id(userId))
            .isTrue();

    assertThat(cartRepository.findByUser_Id(userId))
            .isPresent()
            .hasValueSatisfying(foundCart -> {

                assertThat(foundCart.getId())
                        .isEqualTo(cartId);

                assertThat(foundCart.getRestaurant())
                        .isNull();

                assertThat(foundCart.getItems())
                        .isEmpty();
            });
}
@Test
void shouldSaveAndFindCartItems() {

    // 1. Create customer

    User user = new User();

    user.setFullName("Test Cart Item Customer");
    user.setEmail("cartitem-" + UUID.randomUUID()
            + "@example.com");
    user.setPasswordHash("test-only-password-hash");
    user.setPhone("9876543210");
    user.setAddress("Test Delivery Address");
    user.setRole(Role.CUSTOMER);
    user.setActive(true);

    user = userRepository.saveAndFlush(user);

    // 2. Create restaurant

    Restaurant restaurant = new Restaurant();

    restaurant.setName("Test-Restaurant-" + UUID.randomUUID());
    restaurant.setDescription("Test restaurant");
    restaurant.setCuisineType("Indian");
    restaurant.setAddress("Test Address");
    restaurant.setCity("Pune");
    restaurant.setPhone("9876543210");
    restaurant.setOpen(true);
    restaurant.setRating(new BigDecimal("4.50"));

    restaurant = restaurantRepository
            .saveAndFlush(restaurant);

    // 3. Create category

    Category category = new Category();

    category.setName("Test-Category-" + UUID.randomUUID());
    category.setDescription("Test category");
    category.setActive(true);

    category = categoryRepository.saveAndFlush(category);

    // 4. Create food item

    FoodItem foodItem = new FoodItem();

    foodItem.setRestaurant(restaurant);
    foodItem.setCategory(category);
    foodItem.setName("Test Burger");
    foodItem.setDescription("Test vegetarian burger");
    foodItem.setPrice(new BigDecimal("149.00"));
    foodItem.setAvailable(true);
    foodItem.setVegetarian(true);

    foodItem = foodItemRepository.saveAndFlush(foodItem);

    // 5. Create cart

    Cart cart = new Cart();

    cart.setUser(user);
    cart.setRestaurant(restaurant);

    cart = cartRepository.saveAndFlush(cart);

    // 6. Add cart item

    CartItem cartItem = new CartItem();

    cartItem.setCart(cart);
    cartItem.setFoodItem(foodItem);
    cartItem.setQuantity(2);

    Long cartItemId = cartItemRepository
            .saveAndFlush(cartItem).getId();

    Long cartId = cart.getId();
    Long foodItemId = foodItem.getId();

    entityManager.clear();

    // 7. Verify repository methods

    assertThat(cartItemId).isNotNull();

    assertThat(cartItemRepository.findByCart_Id(cartId))
            .extracting(CartItem::getId)
            .containsExactly(cartItemId);

    assertThat(cartItemRepository
            .findByCart_IdAndFoodItem_Id(cartId, foodItemId))
            .isPresent()
            .hasValueSatisfying(foundItem -> {

                assertThat(foundItem.getId())
                        .isEqualTo(cartItemId);

                assertThat(foundItem.getQuantity())
                        .isEqualTo(2);
            });

    assertThat(cartItemRepository
            .findByIdAndCart_Id(cartItemId, cartId))
            .isPresent();

    assertThat(cartItemRepository
            .findByIdAndCart_Id(cartItemId, -1L))
            .isEmpty();

    assertThat(cartItemRepository.countByCart_Id(cartId))
            .isEqualTo(1L);
}
@Test
void shouldSaveOrderAndRetrieveOrderItems() {

    // 1. Create customer

    User user = new User();

    user.setFullName("Test Order Customer");
    user.setEmail("order-" + UUID.randomUUID()
            + "@example.com");
    user.setPasswordHash("test-only-password-hash");
    user.setPhone("9876543210");
    user.setAddress("Original Delivery Address");
    user.setRole(Role.CUSTOMER);
    user.setActive(true);

    user = userRepository.saveAndFlush(user);

    // 2. Create restaurant

    Restaurant restaurant = new Restaurant();

    restaurant.setName("Test-Restaurant-" + UUID.randomUUID());
    restaurant.setDescription("Test restaurant");
    restaurant.setCuisineType("Indian");
    restaurant.setAddress("Test Restaurant Address");
    restaurant.setCity("Pune");
    restaurant.setPhone("9876543210");
    restaurant.setOpen(true);
    restaurant.setRating(new BigDecimal("4.50"));

    restaurant = restaurantRepository
            .saveAndFlush(restaurant);

    // 3. Create category

    Category category = new Category();

    category.setName("Test-Category-" + UUID.randomUUID());
    category.setDescription("Test category");
    category.setActive(true);

    category = categoryRepository.saveAndFlush(category);

    // 4. Create food item

    FoodItem foodItem = new FoodItem();

    foodItem.setRestaurant(restaurant);
    foodItem.setCategory(category);
    foodItem.setName("Test Paneer Pizza");
    foodItem.setDescription("Test vegetarian pizza");
    foodItem.setPrice(new BigDecimal("249.00"));
    foodItem.setAvailable(true);
    foodItem.setVegetarian(true);

    foodItem = foodItemRepository.saveAndFlush(foodItem);

    long previousPlacedCount =
            orderRepository.countByStatus(OrderStatus.PLACED);

    // 5. Create order with delivery snapshots

    Order order = new Order();

    order.setUser(user);
    order.setRestaurant(restaurant);
    order.setCheckoutRequestId("chk-" + UUID.randomUUID());
    order.setStatus(OrderStatus.PLACED);
    order.setSubtotalAmount(new BigDecimal("498.00"));
    order.setDeliveryFeeSnapshot(BigDecimal.ZERO);
    order.setTotalAmount(new BigDecimal("498.00"));
    order.setDeliveryName(user.getFullName());
    order.setDeliveryPhone(user.getPhone());
    order.setDeliveryAddress(user.getAddress());
    order.setDeliveryPinCode("411001");

    order = orderRepository.saveAndFlush(order);

    // 6. Create order item with food snapshots

    OrderItem orderItem = new OrderItem();

    orderItem.setOrder(order);
    orderItem.setFoodItem(foodItem);
    orderItem.setFoodNameSnapshot(foodItem.getName());
    orderItem.setUnitPriceSnapshot(foodItem.getPrice());
    orderItem.setQuantity(2);
    orderItem.setLineTotal(new BigDecimal("498.00"));

    Long orderItemId = orderItemRepository
            .saveAndFlush(orderItem).getId();

    Long orderId = order.getId();
    Long userId = user.getId();
    Long restaurantId = restaurant.getId();

    // 7. Change current customer and food details

    user.setAddress("Updated Delivery Address");
    userRepository.saveAndFlush(user);

    foodItem.setName("Updated Pizza Name");
    foodItem.setPrice(new BigDecimal("299.00"));
    foodItemRepository.saveAndFlush(foodItem);

    entityManager.clear();

    // 8. Verify OrderRepository methods

    assertThat(orderId).isNotNull();

    assertThat(orderRepository
            .findByUser_IdOrderByCreatedAtDesc(userId))
            .extracting(Order::getId)
            .contains(orderId);

    assertThat(orderRepository
            .findByIdAndUser_Id(orderId, userId))
            .isPresent()
            .hasValueSatisfying(foundOrder -> {

                assertThat(foundOrder.getStatus())
                        .isEqualTo(OrderStatus.PLACED);

                assertThat(foundOrder.getTotalAmount())
                        .isEqualByComparingTo("498.00");

                assertThat(foundOrder.getDeliveryAddress())
                        .isEqualTo("Original Delivery Address");
            });

    assertThat(orderRepository
            .findByIdAndUser_Id(orderId, -1L))
            .isEmpty();

    assertThat(orderRepository
            .findByRestaurant_IdOrderByCreatedAtDesc(
                    restaurantId))
            .extracting(Order::getId)
            .contains(orderId);

    assertThat(orderRepository
            .findByStatusOrderByCreatedAtDesc(
                    OrderStatus.PLACED))
            .extracting(Order::getId)
            .contains(orderId);

    assertThat(orderRepository
            .findAllByOrderByCreatedAtDesc())
            .extracting(Order::getId)
            .contains(orderId);

    assertThat(orderRepository
            .countByStatus(OrderStatus.PLACED))
            .isEqualTo(previousPlacedCount + 1);

    // 9. Verify OrderItemRepository and snapshots

    assertThat(orderItemRepository
            .findByOrder_Id(orderId))
            .hasSize(1)
            .first()
            .satisfies(foundItem -> {

                assertThat(foundItem.getId())
                        .isEqualTo(orderItemId);

                assertThat(foundItem.getFoodNameSnapshot())
                        .isEqualTo("Test Paneer Pizza");

                assertThat(foundItem.getUnitPriceSnapshot())
                        .isEqualByComparingTo("249.00");

                assertThat(foundItem.getQuantity())
                        .isEqualTo(2);

                assertThat(foundItem.getLineTotal())
                        .isEqualByComparingTo("498.00");
            });
}

@Test
void shouldEnforceUniqueOwnerAndApprovalDefaults() {
    User owner = new User();
    owner.setFullName("Restaurant Owner");
    owner.setEmail("owner-" + UUID.randomUUID() + "@example.com");
    owner.setPasswordHash("test-only-password-hash");
    owner.setPhone("9876543210");
    owner.setPinCode("411001");
    owner.setRole(Role.RESTAURANT_OWNER);
    owner.setActive(true);
    owner = userRepository.saveAndFlush(owner);

    Restaurant first = new Restaurant();
    first.setOwner(owner);
    first.setName("Owner Bistro " + UUID.randomUUID());
    first.setCuisineType("Indian");
    first.setAddress("12 MG Road");
    first.setCity("Pune");
    first.setPinCode("411001");
    first.setPhone("9876543210");
    first.setDeliveryFee(new BigDecimal("35.00"));

    first = restaurantRepository.saveAndFlush(first);

    assertThat(first.getApprovalStatus()).isEqualTo(ApprovalStatus.PENDING);
    assertThat(first.getActive()).isTrue();
    assertThat(first.getDeliveryFee()).isEqualByComparingTo("35.00");
    assertThat(restaurantRepository.existsByOwner_Id(owner.getId())).isTrue();
    assertThat(restaurantRepository.findByOwner_Id(owner.getId())).isPresent();

    Restaurant second = new Restaurant();
    second.setOwner(owner);
    second.setName("Duplicate Owner Bistro " + UUID.randomUUID());
    second.setCuisineType("Chinese");
    second.setAddress("14 MG Road");
    second.setCity("Pune");
    second.setPhone("9876543210");

    assertThatThrownBy(() -> restaurantRepository.saveAndFlush(second))
            .isInstanceOf(DataIntegrityViolationException.class);
}

@Test
void shouldPersistServiceAreasOrderStatusHistoryAndOptimisticVersions() {
    User customer = new User();
    customer.setFullName("History Customer");
    customer.setEmail("hist-" + UUID.randomUUID() + "@example.com");
    customer.setPasswordHash("test-only-password-hash");
    customer.setPhone("9876543210");
    customer.setRole(Role.CUSTOMER);
    customer = userRepository.saveAndFlush(customer);

    Restaurant restaurant = new Restaurant();
    restaurant.setName("Serviceable Kitchen " + UUID.randomUUID());
    restaurant.setCuisineType("Indian");
    restaurant.setAddress("45 FC Road");
    restaurant.setCity("Pune");
    restaurant.setPhone("9876543210");
    restaurant.setApprovalStatus(ApprovalStatus.APPROVED);
    restaurant = restaurantRepository.saveAndFlush(restaurant);

    RestaurantServiceArea area = new RestaurantServiceArea(restaurant, "411004", "Deccan");
    restaurantServiceAreaRepository.saveAndFlush(area);

    assertThat(restaurantServiceAreaRepository
            .existsByRestaurant_IdAndPinCodeAndActiveTrue(restaurant.getId(), "411004"))
            .isTrue();

    Cart cart = new Cart(customer, restaurant);
    cart = cartRepository.saveAndFlush(cart);
    Long initialCartVersion = cart.getVersion();
    cart.setRestaurant(null);
    cart = cartRepository.saveAndFlush(cart);
    assertThat(cart.getVersion()).isGreaterThan(initialCartVersion);

    Order order = new Order(
            customer,
            restaurant,
            "chk-" + UUID.randomUUID(),
            OrderStatus.PLACED,
            new BigDecimal("199.00"),
            new BigDecimal("25.00"),
            new BigDecimal("224.00"),
            "History Customer",
            "9876543210",
            "45 FC Road, Pune",
            "411004"
    );
    order = orderRepository.saveAndFlush(order);
    Long initialOrderVersion = order.getVersion();

    order.setStatus(OrderStatus.REJECTED);
    order = orderRepository.saveAndFlush(order);
    assertThat(order.getVersion()).isGreaterThan(initialOrderVersion);

    OrderStatusHistory history = new OrderStatusHistory(
            order,
            OrderStatus.PLACED,
            OrderStatus.REJECTED,
            customer,
            "Restaurant rejected order"
    );
    orderStatusHistoryRepository.saveAndFlush(history);

    entityManager.clear();

    assertThat(orderStatusHistoryRepository.findByOrder_IdOrderByCreatedAtAsc(order.getId()))
            .hasSize(1)
            .first()
            .satisfies(entry -> {
                assertThat(entry.getFromStatus()).isEqualTo(OrderStatus.PLACED);
                assertThat(entry.getToStatus()).isEqualTo(OrderStatus.REJECTED);
            });
}

@Test
void shouldPersistV3FavoritesReviewsCouponsAndReadyStatus() {
    User customer = new User();
    customer.setFullName("V3 Customer");
    customer.setEmail("v3-" + UUID.randomUUID() + "@example.com");
    customer.setPasswordHash("test-only-password-hash");
    customer.setPhone("9876543210");
    customer.setRole(Role.CUSTOMER);
    customer = userRepository.saveAndFlush(customer);

    Restaurant restaurant = new Restaurant();
    restaurant.setName("V3 Kitchen " + UUID.randomUUID());
    restaurant.setCuisineType("Indian");
    restaurant.setAddress("20 FC Road");
    restaurant.setCity("Pune");
    restaurant.setPhone("9876543210");
    restaurant.setApprovalStatus(ApprovalStatus.APPROVED);
    restaurant = restaurantRepository.saveAndFlush(restaurant);

    favoriteRepository.saveAndFlush(new Favorite(customer, restaurant));
    assertThat(favoriteRepository.existsByUser_IdAndRestaurant_Id(customer.getId(), restaurant.getId())).isTrue();

    Order order = new Order(
            customer,
            restaurant,
            "v3-chk-" + UUID.randomUUID(),
            OrderStatus.READY,
            new BigDecimal("300.00"),
            new BigDecimal("25.00"),
            new BigDecimal("275.00"),
            "V3 Customer",
            "9876543210",
            "20 FC Road, Pune",
            "411004"
    );
    order.setCouponCodeSnapshot("WELCOME50");
    order.setDiscountAmount(new BigDecimal("50.00"));
    order = orderRepository.saveAndFlush(order);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

    Review review = reviewRepository.saveAndFlush(
            new Review(customer, restaurant, order, 5, "Fresh and timely"));
    assertThat(review.getRating()).isEqualTo(5);

    Coupon coupon = new Coupon();
    coupon.setCode("V3SAVE" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
    coupon.setDescription("Flat 50 off");
    coupon.setDiscountType(DiscountType.FIXED);
    coupon.setDiscountValue(new BigDecimal("50.00"));
    coupon.setMinOrderAmount(new BigDecimal("199.00"));
    coupon.setValidFrom(LocalDateTime.now().minusDays(1));
    coupon.setValidUntil(LocalDateTime.now().plusDays(10));
    coupon.setUsageLimit(100);
    coupon = couponRepository.saveAndFlush(coupon);

    CouponRedemption redemption = couponRedemptionRepository.saveAndFlush(
            new CouponRedemption(coupon, customer, order, new BigDecimal("50.00")));
    assertThat(redemption.getDiscountApplied()).isEqualByComparingTo("50.00");
}

    @Test
    void shouldEnforceV4CustomerAddressAndPasswordResetTokenConstraints() {
        User customer = new User(
                "V4 Customer",
                "v4-cust-" + UUID.randomUUID() + "@example.com",
                "hashed-password",
                "9876543210",
                "Legacy Pune Street",
                Role.CUSTOMER
        );
        customer.setPasswordUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        customer = userRepository.saveAndFlush(customer);

        // Legacy address with missing PIN is stored as deliveryComplete = false
        CustomerAddress legacyAddress = new CustomerAddress(
                customer,
                AddressLabel.HOME,
                "V4 Customer",
                "9876543210",
                "Legacy Pune Street",
                null,
                true
        );
        legacyAddress = customerAddressRepository.saveAndFlush(legacyAddress);
        assertThat(legacyAddress.getDeliveryComplete()).isFalse();

        // Non-default WORK address with valid PIN saves alongside single default HOME
        CustomerAddress workAddress = new CustomerAddress(
                customer,
                AddressLabel.WORK,
                "V4 Customer",
                "9876543210",
                "Hinjewadi Phase 2, Pune",
                "411057",
                false
        );
        customerAddressRepository.saveAndFlush(workAddress);
        assertThat(workAddress.getDeliveryComplete()).isTrue();

        // Generated default_marker unique constraint rejects second default=true for the same customer
        User sameCustomer = customer;
        CustomerAddress secondDefault = new CustomerAddress(
                sameCustomer,
                AddressLabel.OTHER,
                "V4 Customer",
                "9876543210",
                "Kothrud",
                "411038",
                true
        );
        assertThatThrownBy(() -> customerAddressRepository.saveAndFlush(secondDefault))
                .isInstanceOf(DataIntegrityViolationException.class);
        entityManager.clear();

        // Clear default and promote workAddress cleanly
        customerAddressRepository.clearDefaultForUser(customer.getId());
        CustomerAddress reloadedWork = customerAddressRepository.findById(workAddress.getId()).orElseThrow();
        reloadedWork.setDefaultAddress(true);
        customerAddressRepository.saveAndFlush(reloadedWork);
        assertThat(customerAddressRepository.findByUser_IdAndDefaultAddressTrue(customer.getId()))
                .isPresent()
                .get()
                .extracting(CustomerAddress::getId)
                .isEqualTo(workAddress.getId());

        // PasswordResetToken enforces 64-char unique SHA-256 hash and supports invalidation
        String tokenHash = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        LocalDateTime nowUtc = LocalDateTime.now(ZoneOffset.UTC);
        PasswordResetToken token = new PasswordResetToken(sameCustomer, tokenHash, nowUtc.plusMinutes(15));
        passwordResetTokenRepository.saveAndFlush(token);

        PasswordResetToken duplicateHashToken = new PasswordResetToken(sameCustomer, tokenHash, nowUtc.plusMinutes(15));
        assertThatThrownBy(() -> passwordResetTokenRepository.saveAndFlush(duplicateHashToken))
                .isInstanceOf(DataIntegrityViolationException.class);
        entityManager.clear();

        int invalidated = passwordResetTokenRepository.invalidateActiveTokensForUser(customer.getId(), nowUtc);
        assertThat(invalidated).isEqualTo(1);
    }
}
