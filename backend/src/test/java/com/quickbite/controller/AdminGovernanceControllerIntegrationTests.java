package com.quickbite.controller;

import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.restaurant.OwnerRestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.UserRepository;
import com.quickbite.service.AuthService;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AdminGovernanceControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private UserRepository userRepository;

    private User createAdminUser() {
        UserResponse created = authService.register(new RegisterRequest(
                "Gov Admin",
                "gov-admin-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune"
        ));
        User entity = userRepository.findById(created.id()).orElseThrow();
        entity.setRole(Role.ADMIN);
        return userRepository.saveAndFlush(entity);
    }

    private UserResponse createOwnerUser() {
        return authService.registerOwner(new OwnerRegisterRequest(
                "Gov Owner",
                "gov-owner-" + UUID.randomUUID() + "@example.com",
                "QuickBite123",
                "9876543210",
                "Pune",
                "411001"
        ));
    }

    @Test
    void adminCanApproveAndRejectAndSuspendRestaurants() throws Exception {
        User admin = createAdminUser();
        UserResponse owner = createOwnerUser();

        RestaurantResponse onboarded = restaurantService.onboardOwnerRestaurant(
                owner.email(),
                new OwnerRestaurantRequest(
                        "Governance Bistro " + UUID.randomUUID(),
                        "Desc",
                        "Indian",
                        "55 FC Road",
                        "Pune",
                        "411004",
                        "9876543210",
                        new BigDecimal("15.00")
                )
        );

        // Hidden publicly while PENDING
        mockMvc.perform(get("/api/restaurants/{id}", onboarded.id()))
                .andExpect(status().isNotFound());

        // Approve
        mockMvc.perform(patch("/api/admin/restaurants/{id}/approve", onboarded.id())
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value(ApprovalStatus.APPROVED.name()));

        // Now visible publicly
        mockMvc.perform(get("/api/restaurants/{id}", onboarded.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryFee").value(15.00));

        // Suspend
        mockMvc.perform(patch("/api/admin/restaurants/{id}/suspension", onboarded.id())
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false,\"reason\":\"Hygiene review\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false))
                .andExpect(jsonPath("$.data.open").value(false));

        // Hidden publicly when suspended
        mockMvc.perform(get("/api/restaurants/{id}", onboarded.id()))
                .andExpect(status().isNotFound());

        // Reject
        mockMvc.perform(patch("/api/admin/restaurants/{id}/reject", onboarded.id())
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Incomplete FSSAI info\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value(ApprovalStatus.REJECTED.name()))
                .andExpect(jsonPath("$.data.rejectionReason").value("Incomplete FSSAI info"));
    }

    @Test
    void adminCanSuspendOtherUserAccountsAndCannotSelfSuspend() throws Exception {
        User admin = createAdminUser();
        UserResponse owner = createOwnerUser();

        mockMvc.perform(get("/api/admin/users")
                        .with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        // Suspend owner account
        mockMvc.perform(patch("/api/admin/users/{id}/status", owner.id())
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        // Suspended owner cannot access /api/owner/restaurant (filter revokes session with 401)
        mockMvc.perform(get("/api/owner/restaurant")
                        .with(user(owner.email()).roles("RESTAURANT_OWNER")))
                .andExpect(status().isUnauthorized());

        // Admin cannot self-suspend
        mockMvc.perform(patch("/api/admin/users/{id}/status", admin.getId())
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isBadRequest());

        // Governance endpoints enforce CSRF protection
        mockMvc.perform(patch("/api/admin/users/{id}/status", owner.id())
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":true}"))
                .andExpect(status().isForbidden());
    }
}
