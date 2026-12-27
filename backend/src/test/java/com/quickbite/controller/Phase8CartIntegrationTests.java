package com.quickbite.controller;

import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.category.CategoryRequest;
import com.quickbite.dto.category.CategoryResponse;
import com.quickbite.dto.category.CategoryStatusRequest;
import com.quickbite.dto.food.FoodItemAvailabilityRequest;
import com.quickbite.dto.food.FoodItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.dto.restaurant.OwnerRestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.UserRepository;
import com.quickbite.service.AuthService;
import com.quickbite.service.CategoryService;
import com.quickbite.service.FoodItemService;
import com.quickbite.service.RestaurantService;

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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class Phase8CartIntegrationTests {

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
    private RestaurantRepository restaurantRepository;

    @Autowired
    private RestaurantServiceAreaRepository serviceAreaRepository;

    private User createAdmin() {
        UserResponse created = authService.register(new RegisterRequest(
                "Phase8 Admin",
                "p8-admin-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune"
        ));
        User entity = userRepository.findById(created.id()).orElseThrow();
        entity.setRole(Role.ADMIN);
        return userRepository.saveAndFlush(entity);
    }

    private UserResponse createCustomer(String tag) {
        return authService.register(new RegisterRequest(
                "Customer " + tag,
                "p8-cust-" + tag + "-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune"
        ));
    }

    private UserResponse createOwner(String tag) {
        return authService.registerOwner(new OwnerRegisterRequest(
                "Owner " + tag,
                "p8-owner-" + tag + "-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune",
                "411001"
        ));
    }

    private RestaurantResponse createApprovedRestaurant(
            UserResponse owner,
            User admin,
            String name,
            BigDecimal deliveryFee) {

        RestaurantResponse created = restaurantService.onboardOwnerRestaurant(
                owner.email(),
                new OwnerRestaurantRequest(
                        name + " " + UUID.randomUUID(),
                        "Phase 8 partner kitchen",
                        "Indian",
                        "12 FC Road",
                        "Pune",
                        "411001",
                        "9876543210",
                        deliveryFee
                )
        );
        RestaurantResponse approved = restaurantService.approveRestaurant(created.id(), admin.getEmail());
        Restaurant entity = restaurantRepository.findById(approved.id()).orElseThrow();
        serviceAreaRepository.saveAndFlush(new RestaurantServiceArea(entity, "411001", "FC Road"));
        return approved;
    }

    @Test
    void cartPersistenceMergeQuantityTotalsAndRemovalWork() throws Exception {
        User admin = createAdmin();
        UserResponse customer = createCustomer("A");
        UserResponse owner = createOwner("A");

        RestaurantResponse rest = createApprovedRestaurant(
                owner, admin, "Spice Kitchen", new BigDecimal("25.00"));
        CategoryResponse category = categoryService.createCategory(
                new CategoryRequest("P8-Mains-" + UUID.randomUUID(), "Main dishes"));

        FoodItemResponse paneer = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(),
                        "Paneer Butter Masala",
                        "Creamy gravy",
                        new BigDecimal("180.00"),
                        true,
                        true,
                        null
                )
        );
        FoodItemResponse naan = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(),
                        "Butter Naan",
                        "Tandoor bread",
                        new BigDecimal("40.00"),
                        true,
                        true,
                        null
                )
        );

        // Initially empty
        mockMvc.perform(get("/api/cart")
                        .with(user(customer.email()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty").value(true))
                .andExpect(jsonPath("$.data.itemCount").value(0));

        // Add Paneer x2 (server calculates subtotal 360.00 + delivery 25.00 = 385.00)
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(paneer.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty").value(false))
                .andExpect(jsonPath("$.data.restaurantId").value(rest.id()))
                .andExpect(jsonPath("$.data.itemCount").value(2))
                .andExpect(jsonPath("$.data.subtotal").value(360.00))
                .andExpect(jsonPath("$.data.deliveryFee").value(25.00))
                .andExpect(jsonPath("$.data.totalAmount").value(385.00))
                .andExpect(jsonPath("$.data.locationServiceable").value(true))
                .andExpect(jsonPath("$.data.checkoutReady").value(true));

        // Add Paneer x1 again -> merges to quantity 3 (540.00 + 25.00 = 565.00)
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(paneer.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.distinctItemCount").value(1))
                .andExpect(jsonPath("$.data.itemCount").value(3))
                .andExpect(jsonPath("$.data.subtotal").value(540.00))
                .andExpect(jsonPath("$.data.totalAmount").value(565.00));

        // Quantity validation: 0 and exceeding 20 are rejected
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 0,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(naan.id())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 18,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(paneer.id())))
                .andExpect(status().isBadRequest());

        // Add Naan x2 -> distinctItemCount 2, itemCount 5, subtotal 620.00, total 645.00
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(naan.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.distinctItemCount").value(2))
                .andExpect(jsonPath("$.data.itemCount").value(5))
                .andExpect(jsonPath("$.data.subtotal").value(620.00))
                .andExpect(jsonPath("$.data.totalAmount").value(645.00));

        // Clear cart -> resets restaurant and totals
        mockMvc.perform(delete("/api/cart")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty").value(true))
                .andExpect(jsonPath("$.data.subtotal").value(0.00))
                .andExpect(jsonPath("$.data.deliveryFee").value(0.00))
                .andExpect(jsonPath("$.data.totalAmount").value(0.00));
    }

    @Test
    void crossRestaurantConflictRequiresConfirmationAndAllowsSwitch() throws Exception {
        User admin = createAdmin();
        UserResponse customer = createCustomer("B");
        UserResponse owner1 = createOwner("R1");
        UserResponse owner2 = createOwner("R2");

        RestaurantResponse rest1 = createApprovedRestaurant(
                owner1, admin, "Kitchen One", new BigDecimal("20.00"));
        RestaurantResponse rest2 = createApprovedRestaurant(
                owner2, admin, "Kitchen Two", new BigDecimal("35.00"));

        CategoryResponse category = categoryService.createCategory(
                new CategoryRequest("P8-Combos-" + UUID.randomUUID(), "Combos"));

        FoodItemResponse item1 = foodItemService.createOwnerFoodItem(
                owner1.email(),
                new FoodItemRequest(
                        category.id(), "Veg Biryani", "Classic", new BigDecimal("200.00"),
                        true, true, null));
        FoodItemResponse item2 = foodItemService.createOwnerFoodItem(
                owner2.email(),
                new FoodItemRequest(
                        category.id(), "Margherita Pizza", "Cheesy", new BigDecimal("250.00"),
                        true, true, null));

        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(item1.id())))
                .andExpect(status().isOk());

        // Adding item from Kitchen Two without replaceCart returns 409 CONFLICT with details
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(item2.id())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("RESTAURANT_CONFLICT"))
                .andExpect(jsonPath("$.data.currentRestaurantId").value(rest1.id()))
                .andExpect(jsonPath("$.data.requestedRestaurantId").value(rest2.id()));

        // Confirmed switch (replaceCart=true) replaces cart with Kitchen Two
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "replaceCart": true,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(item2.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restaurantId").value(rest2.id()))
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].foodItemId").value(item2.id()))
                .andExpect(jsonPath("$.data.subtotal").value(500.00))
                .andExpect(jsonPath("$.data.deliveryFee").value(35.00))
                .andExpect(jsonPath("$.data.totalAmount").value(535.00));
    }

    @Test
    void guardianDetectsPriceAvailabilityCategoryChangesAndEnforcesIsolation() throws Exception {
        User admin = createAdmin();
        UserResponse custA = createCustomer("IsoA");
        UserResponse custB = createCustomer("IsoB");
        UserResponse owner = createOwner("G1");

        createApprovedRestaurant(owner, admin, "Guardian Kitchen", new BigDecimal("15.00"));
        CategoryResponse category = categoryService.createCategory(
                new CategoryRequest("P8-Snacks-" + UUID.randomUUID(), "Snacks"));

        FoodItemResponse samosa = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(), "Samosa Plate", "Crispy", new BigDecimal("60.00"),
                        true, true, null));

        FoodItemResponse unavailableDish = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(), "Out Of Stock Roll", "None", new BigDecimal("90.00"),
                        true, false, null));

        // Unavailable dish cannot be added
        mockMvc.perform(post("/api/cart/items")
                        .with(user(custA.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(unavailableDish.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("unavailable")));

        // Add samosa with stale expectedPrice (50.00 instead of authoritative 60.00)
        mockMvc.perform(post("/api/cart/items")
                        .with(user(custA.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "expectedPrice": 50.00,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(samosa.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subtotal").value(120.00))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(60.00))
                .andExpect(jsonPath("$.data.items[0].previousPrice").value(50.00))
                .andExpect(jsonPath("$.data.items[0].priceChanged").value(true))
                .andExpect(jsonPath("$.data.warnings", hasItem(containsString("Price updated"))));

        String body = mockMvc.perform(get("/api/cart")
                        .with(user(custA.email()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Extract cart item id safely via integer match
        long cartItemId = Long.parseLong(
                body.replaceAll(".*\"items\":\\[\\{\"id\":(\\d+).*", "$1"));

        // Customer B cannot update or remove Customer A's cart item
        mockMvc.perform(put("/api/cart/items/{id}", cartItemId)
                        .with(user(custB.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":5}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/cart/items/{id}", cartItemId)
                        .with(user(custB.email()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // Non-customer roles & anonymous are blocked
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/cart").with(user(owner.email()).roles("RESTAURANT_OWNER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/cart").with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isForbidden());

        // Owner marks dish unavailable -> Cart Guardian flags checkoutReady=false + warning
        foodItemService.updateOwnerFoodItemAvailability(
                owner.email(), samosa.id(), new FoodItemAvailabilityRequest(false));

        mockMvc.perform(get("/api/cart")
                        .with(user(custA.email()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkoutReady").value(false))
                .andExpect(jsonPath("$.data.items[0].valid").value(false))
                .andExpect(jsonPath("$.data.warnings", hasItem(containsString("unavailable"))));

        // Re-enable item, then deactivate category -> Cart Guardian flags inactive category
        foodItemService.updateOwnerFoodItemAvailability(
                owner.email(), samosa.id(), new FoodItemAvailabilityRequest(true));
        categoryService.updateCategoryStatus(category.id(), new CategoryStatusRequest(false));

        mockMvc.perform(get("/api/cart")
                        .with(user(custA.email()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkoutReady").value(false))
                .andExpect(jsonPath("$.data.items[0].valid").value(false))
                .andExpect(jsonPath("$.data.warnings", hasItem(containsString("inactive category"))));
    }

    @Test
    void guardianSuggestsAndSwapsSameRestaurantReplacementWithConfirmedAction() throws Exception {
        User admin = createAdmin();
        UserResponse customer = createCustomer("Rec");
        UserResponse owner = createOwner("Rec");
        UserResponse otherOwner = createOwner("Other");

        createApprovedRestaurant(owner, admin, "Recovery Kitchen", new BigDecimal("20.00"));
        createApprovedRestaurant(otherOwner, admin, "Other Kitchen", new BigDecimal("20.00"));

        CategoryResponse category = categoryService.createCategory(
                new CategoryRequest("P8-Recovery-" + UUID.randomUUID(), "Recovery Dishes"));

        FoodItemResponse paneerRoll = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(), "Paneer Tikka Roll", "Veg roll", new BigDecimal("140.00"),
                        true, true, null));

        FoodItemResponse vegWrap = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(), "Masala Veg Wrap", "Fresh veg wrap", new BigDecimal("130.00"),
                        true, true, null));

        FoodItemResponse nonVegRoll = foodItemService.createOwnerFoodItem(
                owner.email(),
                new FoodItemRequest(
                        category.id(), "Chicken Roll", "Non-veg roll", new BigDecimal("150.00"),
                        false, true, null));

        FoodItemResponse foreignItem = foodItemService.createOwnerFoodItem(
                otherOwner.email(),
                new FoodItemRequest(
                        category.id(), "Foreign Veg Roll", "Other kitchen", new BigDecimal("120.00"),
                        true, true, null));

        // Add paneerRoll x2
        mockMvc.perform(post("/api/cart/items")
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(paneerRoll.id())))
                .andExpect(status().isOk());

        // Make paneerRoll unavailable -> Cart Guardian suggests vegWrap (excludes nonVegRoll & foreignItem)
        foodItemService.updateOwnerFoodItemAvailability(
                owner.email(), paneerRoll.id(), new FoodItemAvailabilityRequest(false));

        String cartJson = mockMvc.perform(get("/api/cart")
                        .param("pinCode", "411001")
                        .with(user(customer.email()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkoutReady").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long cartItemId = Long.parseLong(
                cartJson.replaceAll(".*\"items\":\\[\\{\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/api/cart/suggestions")
                        .param("pinCode", "411001")
                        .with(user(customer.email()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..suggestions[*].foodItemId", hasItem(vegWrap.id().intValue())));

        // Reject replacing with a different restaurant's dish
        mockMvc.perform(post("/api/cart/items/{id}/replace", cartItemId)
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "replacementFoodItemId": %d,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(foreignItem.id())))
                .andExpect(status().isBadRequest());

        // Confirm swap to same-restaurant vegWrap -> preserves quantity 2 and sets checkoutReady=true
        mockMvc.perform(post("/api/cart/items/{id}/replace", cartItemId)
                        .with(user(customer.email()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "replacementFoodItemId": %d,
                                    "deliveryPinCode": "411001"
                                }
                                """.formatted(vegWrap.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkoutReady").value(true))
                .andExpect(jsonPath("$.data.items[0].foodItemId").value(vegWrap.id()))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.subtotal").value(260.00))
                .andExpect(jsonPath("$.data.totalAmount").value(280.00));
    }
}
