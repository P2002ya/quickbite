package com.quickbite.controller;

import com.quickbite.dto.food.FoodItemAvailabilityRequest;
import com.quickbite.dto.food.FoodItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.dto.restaurant.ServiceAreaRequest;
import com.quickbite.dto.restaurant.ServiceAreaResponse;
import com.quickbite.dto.user.UserStatusRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.FoodItemService;
import com.quickbite.service.ServiceAreaService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ADMIN-only endpoints for managing menus and service areas (including legacy restaurants).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminMenuController {

    private final FoodItemService foodItemService;
    private final ServiceAreaService serviceAreaService;

    public AdminMenuController(
            FoodItemService foodItemService,
            ServiceAreaService serviceAreaService) {

        this.foodItemService = foodItemService;
        this.serviceAreaService = serviceAreaService;
    }

    @GetMapping("/restaurants/{restaurantId}/menu")
    public ResponseEntity<ApiResponse<List<FoodItemResponse>>> getRestaurantMenu(
            @PathVariable Long restaurantId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant menu retrieved successfully",
                        HttpStatus.OK.value(),
                        foodItemService.getRestaurantMenuForAdmin(restaurantId)
                )
        );
    }

    @PostMapping("/restaurants/{restaurantId}/menu")
    public ResponseEntity<ApiResponse<FoodItemResponse>> createFoodItem(
            @PathVariable Long restaurantId,
            @Valid @RequestBody FoodItemRequest request) {

        FoodItemResponse created =
                foodItemService.createFoodItemForAdmin(restaurantId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Food item created successfully",
                                HttpStatus.CREATED.value(),
                                created
                        )
                );
    }

    @PutMapping("/menu/{id}")
    public ResponseEntity<ApiResponse<FoodItemResponse>> updateFoodItem(
            @PathVariable Long id,
            @Valid @RequestBody FoodItemRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food item updated successfully",
                        HttpStatus.OK.value(),
                        foodItemService.updateFoodItemForAdmin(id, request)
                )
        );
    }

    @PatchMapping("/menu/{id}/availability")
    public ResponseEntity<ApiResponse<FoodItemResponse>> updateFoodItemAvailability(
            @PathVariable Long id,
            @Valid @RequestBody FoodItemAvailabilityRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food item availability updated successfully",
                        HttpStatus.OK.value(),
                        foodItemService.updateFoodItemAvailabilityForAdmin(id, request)
                )
        );
    }

    @GetMapping("/restaurants/{restaurantId}/service-areas")
    public ResponseEntity<ApiResponse<List<ServiceAreaResponse>>> getServiceAreas(
            @PathVariable Long restaurantId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Service areas retrieved successfully",
                        HttpStatus.OK.value(),
                        serviceAreaService.getServiceAreasForAdmin(restaurantId)
                )
        );
    }

    @PostMapping("/restaurants/{restaurantId}/service-areas")
    public ResponseEntity<ApiResponse<ServiceAreaResponse>> addServiceArea(
            @PathVariable Long restaurantId,
            @Valid @RequestBody ServiceAreaRequest request) {

        ServiceAreaResponse created =
                serviceAreaService.addServiceAreaForAdmin(restaurantId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Service area added successfully",
                                HttpStatus.CREATED.value(),
                                created
                        )
                );
    }

    @PatchMapping("/service-areas/{id}/status")
    public ResponseEntity<ApiResponse<ServiceAreaResponse>> updateServiceAreaStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Service area status updated successfully",
                        HttpStatus.OK.value(),
                        serviceAreaService.updateServiceAreaStatusForAdmin(id, request.active())
                )
        );
    }
}
