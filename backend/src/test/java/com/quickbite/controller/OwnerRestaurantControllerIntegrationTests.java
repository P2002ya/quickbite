package com.quickbite.controller;

import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.restaurant.OwnerRestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Role;
import com.quickbite.service.AuthService;
import com.quickbite.service.RestaurantService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class OwnerRestaurantControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private RestaurantService restaurantService;

    private UserResponse registerOwner(String suffix) {
        String email = "owner-" + suffix + "-" + UUID.randomUUID() + "@example.com";
        return authService.registerOwner(new OwnerRegisterRequest(
                "Owner " + suffix,
                email,
                "QuickBite123",
                "9876543210",
                "MG Road, Pune",
                "411001"
        ));
    }

    private String ownerRestaurantJson(String name) {
        return """
                {
                    "name": "%s",
                    "description": "Authentic regional food",
                    "cuisineType": "Indian",
                    "address": "12 MG Road, Camp",
                    "city": "Pune",
                    "pinCode": "411001",
                    "phone": "9876543210",
                    "deliveryFee": 30.00
                }
                """.formatted(name);
    }

    @Test
    void shouldRegisterOwnerWithServerAssignedRoleAndIgnoreClientRole() throws Exception {
        String email = "owner-" + UUID.randomUUID() + "@example.com";
        String body = """
                {
                    "fullName": "Priya Owner",
                    "email": "%s",
                    "password": "QuickBite123",
                    "phone": "9876543210",
                    "address": "FC Road, Pune",
                    "pinCode": "411004",
                    "role": "ADMIN"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register-owner")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value(Role.RESTAURANT_OWNER.name()))
                .andExpect(jsonPath("$.data.pinCode").value("411004"))
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void shouldOnboardOwnerRestaurantAsPendingAndEnforceSingleRestaurantPerOwner() throws Exception {
        UserResponse owner = registerOwner("A");

        mockMvc.perform(post("/api/owner/restaurant")
                        .with(user(owner.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ownerRestaurantJson("Owner A Spice " + UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.approvalStatus").value(ApprovalStatus.PENDING.name()))
                .andExpect(jsonPath("$.data.ownerId").value(owner.id()))
                .andExpect(jsonPath("$.data.deliveryFee").value(30.00))
                .andExpect(jsonPath("$.data.active").value(true));

        // Second onboarding attempt for the same owner must fail
        mockMvc.perform(post("/api/owner/restaurant")
                        .with(user(owner.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ownerRestaurantJson("Owner A Second " + UUID.randomUUID())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldEnforceOwnerResourceIsolationBetweenOwners() throws Exception {
        UserResponse ownerA = registerOwner("A");
        UserResponse ownerB = registerOwner("B");

        RestaurantResponse ownerARestaurant = restaurantService.onboardOwnerRestaurant(
                ownerA.email(),
                new OwnerRestaurantRequest(
                        "Owner A Kitchen " + UUID.randomUUID(),
                        "Desc",
                        "Indian",
                        "12 MG Road",
                        "Pune",
                        "411001",
                        "9876543210",
                        new BigDecimal("25.00")
                )
        );

        RestaurantResponse adminRestaurant = restaurantService.createRestaurant(
                new RestaurantRequest(
                        "Admin Kitchen " + UUID.randomUUID(),
                        "Desc",
                        "Indian",
                        "10 FC Road",
                        "Pune",
                        "9876543210"
                )
        );

        // Owner B cannot view, edit, or toggle Owner A's restaurant
        mockMvc.perform(get("/api/owner/restaurants/{id}", ownerARestaurant.id())
                        .with(user(ownerB.email()).roles("RESTAURANT_OWNER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/owner/restaurants/{id}", ownerARestaurant.id())
                        .with(user(ownerB.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ownerRestaurantJson("Hijacked Name")))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/owner/restaurants/{id}/status", ownerARestaurant.id())
                        .with(user(ownerB.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"open\":false}"))
                .andExpect(status().isForbidden());

        // Owner A cannot access an admin-managed restaurant with null owner
        mockMvc.perform(get("/api/owner/restaurants/{id}", adminRestaurant.id())
                        .with(user(ownerA.email()).roles("RESTAURANT_OWNER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotAccessOwnerEndpoints() throws Exception {
        mockMvc.perform(get("/api/owner/restaurant"))
                .andExpect(status().isForbidden());
    }

    @Test
    void pendingRestaurantCannotToggleOpenUntilApprovedByAdmin() throws Exception {
        UserResponse owner = registerOwner("Pending");
        UserResponse admin = authService.register(new com.quickbite.dto.auth.RegisterRequest(
                "Admin Helper",
                "admin-helper-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune"
        ));
        // Promote via repository is avoided here; use restaurantService directly via Admin flow
        restaurantService.onboardOwnerRestaurant(
                owner.email(),
                new OwnerRestaurantRequest(
                        "Pending Kitchen " + UUID.randomUUID(),
                        "Desc",
                        "Indian",
                        "12 MG Road",
                        "Pune",
                        "411001",
                        "9876543210",
                        new BigDecimal("20.00")
                )
        );

        mockMvc.perform(patch("/api/owner/restaurant/status")
                        .with(user(owner.email()).roles("RESTAURANT_OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"open\":false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectOwnerRegistrationAndOnboardingWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/register-owner")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "No CSRF Owner",
                                    "email": "nocsrf-%s@example.com",
                                    "password": "QuickBite123",
                                    "phone": "9876543210",
                                    "pinCode": "411001"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isForbidden());

        UserResponse owner = registerOwner("NoCsrf");

        mockMvc.perform(post("/api/owner/restaurant")
                        .with(user(owner.email()).roles("RESTAURANT_OWNER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ownerRestaurantJson("No CSRF Kitchen")))
                .andExpect(status().isForbidden());
    }
}
