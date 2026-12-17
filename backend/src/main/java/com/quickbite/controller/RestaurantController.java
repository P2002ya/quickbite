
package com.quickbite.controller;

import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.RestaurantService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public restaurant REST APIs.
 *
 * Guests and customers can browse restaurants.
 * Business logic is handled by RestaurantService.
 */
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;

    public RestaurantController(
            RestaurantService restaurantService) {

        this.restaurantService = restaurantService;
    }

    /**
     * GET /api/restaurants
     *
     * Retrieve currently open restaurants.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<RestaurantResponse>>>
            getOpenRestaurants() {

        List<RestaurantResponse> restaurants =
                restaurantService.getOpenRestaurants();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurants retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurants
                )
        );
    }

    /**
     * GET /api/restaurants/search
     *
     * Example:
     * /api/restaurants/search?city=Pune&cuisineType=Chinese
     *
     * All filters are optional.
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<RestaurantResponse>>>
            searchRestaurants(

                    @RequestParam(required = false)
                    String name,

                    @RequestParam(required = false)
                    String city,

                    @RequestParam(required = false)
                    String cuisineType) {

        List<RestaurantResponse> restaurants =
                restaurantService.searchRestaurants(
                        name,
                        city,
                        cuisineType
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant search completed successfully",
                        HttpStatus.OK.value(),
                        restaurants
                )
        );
    }

    /**
     * GET /api/restaurants/{id}
     *
     * Retrieve one restaurant by its ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            getRestaurantById(

                    @PathVariable Long id) {

        RestaurantResponse restaurant =
                restaurantService.getPublicRestaurantById(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }
}
