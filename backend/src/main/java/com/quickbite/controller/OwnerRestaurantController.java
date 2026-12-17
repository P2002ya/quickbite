package com.quickbite.controller;

import com.quickbite.dto.restaurant.OwnerRestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.RestaurantService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * RESTAURANT_OWNER-only onboarding and isolated restaurant management APIs.
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerRestaurantController {

    private final RestaurantService restaurantService;

    public OwnerRestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping("/restaurant")
    public ResponseEntity<ApiResponse<RestaurantResponse>> getMyRestaurant(
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.getOwnerRestaurant(authentication.getName());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Owner restaurant retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    @PostMapping("/restaurant")
    public ResponseEntity<ApiResponse<RestaurantResponse>> onboardRestaurant(
            @Valid @RequestBody OwnerRestaurantRequest request,
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.onboardOwnerRestaurant(authentication.getName(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Restaurant submitted for administrator approval",
                                HttpStatus.CREATED.value(),
                                restaurant
                        )
                );
    }

    @PutMapping("/restaurant")
    public ResponseEntity<ApiResponse<RestaurantResponse>> updateMyRestaurant(
            @Valid @RequestBody OwnerRestaurantRequest request,
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.updateMyRestaurant(authentication.getName(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant details updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    @PatchMapping("/restaurant/status")
    public ResponseEntity<ApiResponse<RestaurantResponse>> updateMyRestaurantStatus(
            @Valid @RequestBody RestaurantStatusRequest request,
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.updateMyRestaurantStatus(authentication.getName(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant status updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    @GetMapping("/restaurants/{id}")
    public ResponseEntity<ApiResponse<RestaurantResponse>> getOwnedRestaurantById(
            @PathVariable Long id,
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.getOwnedRestaurantById(authentication.getName(), id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Owner restaurant retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    @PutMapping("/restaurants/{id}")
    public ResponseEntity<ApiResponse<RestaurantResponse>> updateOwnedRestaurantById(
            @PathVariable Long id,
            @Valid @RequestBody OwnerRestaurantRequest request,
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.updateOwnedRestaurant(authentication.getName(), id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant details updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    @PatchMapping("/restaurants/{id}/status")
    public ResponseEntity<ApiResponse<RestaurantResponse>> updateOwnedRestaurantStatusById(
            @PathVariable Long id,
            @Valid @RequestBody RestaurantStatusRequest request,
            Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.updateOwnedRestaurantStatus(authentication.getName(), id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant status updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }
}
