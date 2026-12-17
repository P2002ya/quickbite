
package com.quickbite.controller;

import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.service.RestaurantService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AdminRestaurantControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestaurantService restaurantService;

    private String restaurantJson(String name, String city) {
        return """
                {
                    "name": "%s",
                    "description": "Test restaurant",
                    "cuisineType": "Indian",
                    "address": "123 Test Road",
                    "city": "%s",
                    "phone": "9876543210"
                }
                """.formatted(name, city);
    }

    private RestaurantResponse createTestRestaurant() {
        return restaurantService.createRestaurant(
                new RestaurantRequest(
                        "QB-" + UUID.randomUUID(),
                        "Test restaurant",
                        "Indian",
                        "123 Test Road",
                        "Pune",
                        "9876543210"
                )
        );
    }

    @Test
    void guestCannotAccessAdminRestaurants() throws Exception {
        mockMvc.perform(get("/api/admin/restaurants"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotAccessAdminRestaurants() throws Exception {
        mockMvc.perform(get("/api/admin/restaurants"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanListRestaurants() throws Exception {
        mockMvc.perform(get("/api/admin/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanViewClosedRestaurant() throws Exception {

        RestaurantResponse restaurant = createTestRestaurant();

        restaurantService.updateRestaurantStatus(
                restaurant.id(),
                new RestaurantStatusRequest(false)
        );

        mockMvc.perform(get(
                        "/api/admin/restaurants/{id}",
                        restaurant.id()
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id")
                        .value(restaurant.id()))
                .andExpect(jsonPath("$.data.open").value(false));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateRestaurant() throws Exception {

        mockMvc.perform(
                post("/api/admin/restaurants")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurantJson(
                                "QB-" + UUID.randomUUID(),
                                "Pune"
                        ))
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.open").value(true));
    }

    @Test
    void guestCannotCreateRestaurant() throws Exception {

        mockMvc.perform(
                post("/api/admin/restaurants")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurantJson(
                                "QB-" + UUID.randomUUID(),
                                "Pune"
                        ))
        )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotCreateRestaurant() throws Exception {

        mockMvc.perform(
                post("/api/admin/restaurants")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurantJson(
                                "QB-" + UUID.randomUUID(),
                                "Pune"
                        ))
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotCreateWithoutCsrf() throws Exception {

        mockMvc.perform(
                post("/api/admin/restaurants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurantJson(
                                "QB-" + UUID.randomUUID(),
                                "Pune"
                        ))
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateRestaurant() throws Exception {

        RestaurantResponse restaurant = createTestRestaurant();

        String newName = "QB-" + UUID.randomUUID();

        mockMvc.perform(
                put("/api/admin/restaurants/{id}", restaurant.id())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurantJson(newName, "Mumbai"))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(newName))
                .andExpect(jsonPath("$.data.city").value("Mumbai"))
                .andExpect(jsonPath("$.data.id")
                        .value(restaurant.id()));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCloseRestaurant() throws Exception {

        RestaurantResponse restaurant = createTestRestaurant();

        mockMvc.perform(
                patch("/api/admin/restaurants/{id}/status",
                        restaurant.id())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"open\":false}")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.open").value(false));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeStatusWithoutCsrf() throws Exception {

        RestaurantResponse restaurant = createTestRestaurant();

        mockMvc.perform(
                patch("/api/admin/restaurants/{id}/status",
                        restaurant.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"open\":false}")
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidRestaurantDataReturns400() throws Exception {

        mockMvc.perform(
                post("/api/admin/restaurants")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restaurantJson("   ", "Pune"))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.data.name").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void missingOpeningStatusReturns400() throws Exception {

        RestaurantResponse restaurant = createTestRestaurant();

        mockMvc.perform(
                patch("/api/admin/restaurants/{id}/status",
                        restaurant.id())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"open\":null}")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.open").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void nonexistentRestaurantReturns404() throws Exception {

        mockMvc.perform(
                get("/api/admin/restaurants/{id}", Long.MAX_VALUE)
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
