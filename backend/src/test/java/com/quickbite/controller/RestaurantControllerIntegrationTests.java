
package com.quickbite.controller;

import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.service.RestaurantService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RestaurantControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestaurantService restaurantService;

    private RestaurantResponse createRestaurant(
            String name,
            String city,
            String cuisine) {

        RestaurantRequest request = new RestaurantRequest(
                name,
                "Test restaurant description",
                cuisine,
                "123 Test Road",
                city,
                "9876543210"
        );

        return restaurantService.createRestaurant(request);
    }

    @Test
    void shouldAllowGuestToListOpenRestaurants()
            throws Exception {

        mockMvc.perform(get("/api/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void shouldAllowGuestToViewRestaurantDetails()
            throws Exception {

        RestaurantResponse restaurant = createRestaurant(
                "QB-" + UUID.randomUUID(),
                "Pune",
                "Indian"
        );

        mockMvc.perform(get(
                        "/api/restaurants/{id}",
                        restaurant.id()
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(restaurant.id()))
                .andExpect(jsonPath("$.data.name")
                        .value(restaurant.name()))
                .andExpect(jsonPath("$.data.city")
                        .value("Pune"))
                .andExpect(jsonPath("$.data.open")
                        .value(true));
    }

    @Test
    void shouldSearchUsingCombinedFilters()
            throws Exception {

        String prefix = "QB-" + UUID.randomUUID();

        RestaurantResponse matching = createRestaurant(
                prefix + " Kitchen",
                "Pune",
                "Chinese"
        );

        createRestaurant(
                prefix + " Mumbai",
                "Mumbai",
                "Chinese"
        );

        createRestaurant(
                prefix + " Indian",
                "Pune",
                "Indian"
        );

        mockMvc.perform(
                get("/api/restaurants/search")
                        .param("name", prefix)
                        .param("city", "pUnE")
                        .param("cuisineType", "CHINESE")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id")
                        .value(matching.id()))
                .andExpect(jsonPath("$.data[1]")
                        .doesNotExist());
    }

    @Test
    void shouldExcludeClosedRestaurantsFromSearch()
            throws Exception {

        String name = "QB-" + UUID.randomUUID();

        RestaurantResponse restaurant = createRestaurant(
                name,
                "Pune",
                "Indian"
        );

        restaurantService.updateRestaurantStatus(
                restaurant.id(),
                new RestaurantStatusRequest(false)
        );

        mockMvc.perform(
                get("/api/restaurants/search")
                        .param("name", name)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void shouldAllowViewingClosedRestaurantDetails()
            throws Exception {

        RestaurantResponse restaurant = createRestaurant(
                "QB-" + UUID.randomUUID(),
                "Pune",
                "Indian"
        );

        restaurantService.updateRestaurantStatus(
                restaurant.id(),
                new RestaurantStatusRequest(false)
        );

        mockMvc.perform(
                get("/api/restaurants/{id}", restaurant.id())
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.open")
                        .value(false));
    }

    @Test
    void shouldReturn404ForMissingRestaurant()
            throws Exception {

        mockMvc.perform(
                get("/api/restaurants/{id}", Long.MAX_VALUE)
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void shouldRejectInvalidRestaurantId()
            throws Exception {

        mockMvc.perform(
                get("/api/restaurants/{id}", 0)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(400));
    }
}
