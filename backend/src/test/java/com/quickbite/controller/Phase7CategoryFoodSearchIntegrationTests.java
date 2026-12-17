package com.quickbite.controller;

import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.category.CategoryRequest;
import com.quickbite.dto.category.CategoryResponse;
import com.quickbite.dto.food.FoodItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.dto.restaurant.OwnerRestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.ServiceAreaRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.UserRepository;
import com.quickbite.service.AuthService;
import com.quickbite.service.CategoryService;
import com.quickbite.service.FoodItemService;
import com.quickbite.service.RestaurantService;
import com.quickbite.service.ServiceAreaService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class Phase7CategoryFoodSearchIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private FoodItemService foodItemService;

    @Autowired
    private ServiceAreaService serviceAreaService;

    private User createAdmin() {
        UserResponse created = authService.register(new RegisterRequest(
                "Phase7 Admin",
                "p7-admin-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune"
        ));
        User entity = userRepository.findById(created.id()).orElseThrow();
        entity.setRole(Role.ADMIN);
        return userRepository.saveAndFlush(entity);
    }

    private UserResponse createOwner(String tag) {
        return authService.registerOwner(new OwnerRegisterRequest(
                "Owner " + tag,
                "p7-owner-" + tag + "-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune",
                "411001"
        ));
    }

    private RestaurantResponse createApprovedOwnerRestaurant(UserResponse owner, User admin, String name) {
        RestaurantResponse created = restaurantService.onboardOwnerRestaurant(
                owner.email(),
                new OwnerRestaurantRequest(
                        name + " " + UUID.randomUUID(),
                        "Authentic kitchen",
                        "Indian",
                        "10 MG Road",
                        "Pune",
                        "411001",
                        "9876543210",
                        new BigDecimal("20.00")
                )
        );
        return restaurantService.approveRestaurant(created.id(), admin.getEmail());
    }

    @Test
    void adminCanManageCategoriesAndPublicListsOnlyActiveOnes() throws Exception {
        User admin = createAdmin();
        String catName = "P7-Biryani-" + UUID.randomUUID();

        mockMvc.perform(post("/api/admin/categories")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "%s",
                                    "description": "Aromatic rice dishes"
                                }
                                """.formatted(catName)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value(catName))
                .andExpect(jsonPath("$.data.active").value(true));

        // Duplicate category (case-insensitive) is rejected
        mockMvc.perform(post("/api/admin/categories")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "%s",
                                    "description": "Duplicate"
                                }
                                """.formatted(catName.toLowerCase())))
                .andExpect(status().isBadRequest());

        // Customer cannot create categories
        mockMvc.perform(post("/api/admin/categories")
                        .with(user("cust@example.com").roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Blocked\"}"))
                .andExpect(status().isForbidden());

        // Public GET /api/categories includes active category
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name", hasItem(catName)));
    }

    @Test
    void ownerCanManageOwnMenuWithIsolationAndAvailabilityRules() throws Exception {
        User admin = createAdmin();
        UserResponse ownerA = createOwner("A");
        UserResponse ownerB = createOwner("B");

        RestaurantResponse restA = createApprovedOwnerRestaurant(ownerA, admin, "OwnerA Kitchen");
        createApprovedOwnerRestaurant(ownerB, admin, "OwnerB Kitchen");

        CategoryResponse category = categoryService.createCategory(
                new CategoryRequest("P7-Thali-" + UUID.randomUUID(), "Meals"));

        // Owner A creates food item
        mockMvc.perform(post("/api/owner/menu")
                        .with(user(ownerA.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "categoryId": %d,
                                    "name": "Special Veg Thali",
                                    "description": "Full meal",
                                    "price": 180.00,
                                    "vegetarian": true,
                                    "available": true
                                }
                                """.formatted(category.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.restaurantId").value(restA.id()))
                .andExpect(jsonPath("$.data.vegetarian").value(true));

        FoodItemResponse itemA = foodItemService.getOwnerMenu(ownerA.email()).get(0);

        // Owner B cannot update or toggle Owner A's food item
        mockMvc.perform(put("/api/owner/menu/{id}", itemA.id())
                        .with(user(ownerB.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "categoryId": %d,
                                    "name": "Tampered",
                                    "description": "No",
                                    "price": 10.00,
                                    "vegetarian": false
                                }
                                """.formatted(category.id())))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/owner/menu/{id}/availability", itemA.id())
                        .with(user(ownerB.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isForbidden());

        // Owner A toggles availability off -> excluded from default public menu
        mockMvc.perform(patch("/api/owner/menu/{id}/availability", itemA.id())
                        .with(user(ownerA.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(false));

        mockMvc.perform(get("/api/restaurants/{id}/menu", restA.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void smartMealFinderAndPinServiceabilityFilterCorrectly() throws Exception {
        User admin = createAdmin();
        UserResponse ownerApproved = createOwner("App");
        UserResponse ownerPending = createOwner("Pen");

        RestaurantResponse approvedRest = createApprovedOwnerRestaurant(
                ownerApproved, admin, "Pune Meals");

        // Pending restaurant should never show up in Smart Meal Finder
        restaurantService.onboardOwnerRestaurant(
                ownerPending.email(),
                new OwnerRestaurantRequest(
                        "Pending Meals " + UUID.randomUUID(),
                        "Hidden",
                        "Indian",
                        "11 FC Road",
                        "Pune",
                        "411004",
                        "9876543210",
                        new BigDecimal("15.00")
                )
        );

        CategoryResponse category = categoryService.createCategory(
                new CategoryRequest("P7-Meals-" + UUID.randomUUID(), "Combos"));

        FoodItemResponse budgetVeg = foodItemService.createOwnerFoodItem(
                ownerApproved.email(),
                new FoodItemRequest(
                        category.id(),
                        "Budget Paneer Bowl " + UUID.randomUUID(),
                        "Healthy bowl",
                        new BigDecimal("140.00"),
                        true,
                        true,
                        null
                )
        );

        FoodItemResponse priceyNonVeg = foodItemService.createOwnerFoodItem(
                ownerApproved.email(),
                new FoodItemRequest(
                        category.id(),
                        "Royal Mutton Platter " + UUID.randomUUID(),
                        "Chef special",
                        new BigDecimal("390.00"),
                        false,
                        true,
                        null
                )
        );

        FoodItemResponse pendingItem = foodItemService.createOwnerFoodItem(
                ownerPending.email(),
                new FoodItemRequest(
                        category.id(),
                        "Secret Pending Dish",
                        "Should not appear",
                        new BigDecimal("99.00"),
                        true,
                        true,
                        null
                )
        );

        // Add PIN service area 411001 to approvedRest
        var area = serviceAreaService.addOwnerServiceArea(
                ownerApproved.email(),
                new ServiceAreaRequest("411001", "Camp")
        );

        // Another owner cannot toggle or delete approvedRest's service area
        mockMvc.perform(patch("/api/owner/service-areas/{id}/status", area.id())
                        .with(user(ownerPending.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isForbidden());

        // Smart Meal Finder: veg + maxPrice 200 + pinCode 411001 returns budgetVeg only
        mockMvc.perform(get("/api/food-items/search")
                        .param("categoryId", String.valueOf(category.id()))
                        .param("vegetarian", "true")
                        .param("maxPrice", "200")
                        .param("pinCode", "411001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(budgetVeg.id().intValue())))
                .andExpect(jsonPath("$.data[*].id", not(hasItem(priceyNonVeg.id().intValue()))))
                .andExpect(jsonPath("$.data[*].id", not(hasItem(pendingItem.id().intValue()))));

        // Serviceability check endpoint
        mockMvc.perform(get("/api/restaurants/{id}/serviceability", approvedRest.id())
                        .param("pinCode", "411001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceable").value(true))
                .andExpect(jsonPath("$.data.areaName").value("Camp"));

        mockMvc.perform(get("/api/restaurants/{id}/serviceability", approvedRest.id())
                        .param("pinCode", "400001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceable").value(false));

        // Restaurant search by PIN code
        mockMvc.perform(get("/api/restaurants/search")
                        .param("pinCode", "411001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(approvedRest.id().intValue())));
    }
}
