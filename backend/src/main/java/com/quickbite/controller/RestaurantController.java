package com.quickbite.controller;

import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.ServiceAreaResponse;
import com.quickbite.dto.restaurant.ServiceabilityResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.FoodItemService;
import com.quickbite.service.RestaurantService;
import com.quickbite.service.ServiceAreaService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Public restaurant, menu, and PIN-code serviceability REST APIs.
 */
@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final FoodItemService foodItemService;
    private final ServiceAreaService serviceAreaService;

    public RestaurantController(
            RestaurantService restaurantService,
            FoodItemService foodItemService,
            ServiceAreaService serviceAreaService) {

        this.restaurantService = restaurantService;
        this.foodItemService = foodItemService;
        this.serviceAreaService = serviceAreaService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RestaurantResponse>>> getOpenRestaurants() {
        List<RestaurantResponse> restaurants = restaurantService.getOpenRestaurants();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurants retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurants
                )
        );
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<RestaurantResponse>>> searchRestaurants(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisineType,
            @RequestParam(required = false) String pinCode) {

        List<RestaurantResponse> restaurants =
                restaurantService.searchRestaurants(name, city, cuisineType, pinCode);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant search completed successfully",
                        HttpStatus.OK.value(),
                        restaurants
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RestaurantResponse>> getRestaurantById(
            @PathVariable Long id) {

        RestaurantResponse restaurant = restaurantService.getPublicRestaurantById(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    @GetMapping("/{id}/menu")
    public ResponseEntity<ApiResponse<List<FoodItemResponse>>> getRestaurantMenu(
            @PathVariable Long id,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean vegetarian,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeUnavailable) {

        List<FoodItemResponse> menu = foodItemService.getPublicRestaurantMenu(
                id,
                categoryId,
                vegetarian,
                maxPrice,
                search,
                includeUnavailable
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant menu retrieved successfully",
                        HttpStatus.OK.value(),
                        menu
                )
        );
    }

    @GetMapping("/{id}/service-areas")
    public ResponseEntity<ApiResponse<List<ServiceAreaResponse>>> getRestaurantServiceAreas(
            @PathVariable Long id) {

        List<ServiceAreaResponse> areas = serviceAreaService.getPublicServiceAreas(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Service areas retrieved successfully",
                        HttpStatus.OK.value(),
                        areas
                )
        );
    }

    @GetMapping("/{id}/serviceability")
    public ResponseEntity<ApiResponse<ServiceabilityResponse>> checkServiceability(
            @PathVariable Long id,
            @RequestParam String pinCode) {

        ServiceabilityResponse result = serviceAreaService.checkServiceability(id, pinCode);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Serviceability checked successfully",
                        HttpStatus.OK.value(),
                        result
                )
        );
    }
}
