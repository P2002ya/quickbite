package com.quickbite.repository;

import com.quickbite.entity.Category;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;

import com.quickbite.entity.Restaurant;
import com.quickbite.entity.FoodItem;
import java.math.BigDecimal;

import com.quickbite.entity.Cart;
import com.quickbite.entity.CartItem;

import com.quickbite.entity.Order;
import com.quickbite.entity.OrderItem;
import com.quickbite.entity.OrderStatus;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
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
    private EntityManager entityManager;

    @Test
    void verifyAllEightRepositoriesAreAvailable() {

        assertThat(userRepository).isNotNull();
        assertThat(restaurantRepository).isNotNull();
        assertThat(categoryRepository).isNotNull();
        assertThat(foodItemRepository).isNotNull();
        assertThat(cartRepository).isNotNull();
        assertThat(cartItemRepository).isNotNull();
        assertThat(orderRepository).isNotNull();
        assertThat(orderItemRepository).isNotNull();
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
    order.setStatus(OrderStatus.PLACED);
    order.setTotalAmount(new BigDecimal("498.00"));
    order.setDeliveryName(user.getFullName());
    order.setDeliveryPhone(user.getPhone());
    order.setDeliveryAddress(user.getAddress());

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
}
