package com.quickbite.controller;

import com.quickbite.dto.food.FoodItemAvailabilityRequest;
import com.quickbite.dto.food.FoodItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.FoodItemService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RESTAURANT_OWNER-only menu management APIs with strict ownership enforcement.
 */
@RestController
@RequestMapping("/api/owner/menu")
public class OwnerMenuController {

    private final FoodItemService foodItemService;

    public OwnerMenuController(FoodItemService foodItemService) {
        this.foodItemService = foodItemService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FoodItemResponse>>> getMyMenu(
            Authentication authentication) {

        List<FoodItemResponse> items = foodItemService.getOwnerMenu(authentication.getName());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Menu retrieved successfully",
                        HttpStatus.OK.value(),
                        items
                )
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FoodItemResponse>> createFoodItem(
            @Valid @RequestBody FoodItemRequest request,
            Authentication authentication) {

        FoodItemResponse created =
                foodItemService.createOwnerFoodItem(authentication.getName(), request);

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

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FoodItemResponse>> updateFoodItem(
            @PathVariable Long id,
            @Valid @RequestBody FoodItemRequest request,
            Authentication authentication) {

        FoodItemResponse updated =
                foodItemService.updateOwnerFoodItem(authentication.getName(), id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food item updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<FoodItemResponse>> updateFoodItemAvailability(
            @PathVariable Long id,
            @Valid @RequestBody FoodItemAvailabilityRequest request,
            Authentication authentication) {

        FoodItemResponse updated =
                foodItemService.updateOwnerFoodItemAvailability(
                        authentication.getName(),
                        id,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food item availability updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFoodItem(
            @PathVariable Long id,
            Authentication authentication) {

        foodItemService.deleteOwnerFoodItem(authentication.getName(), id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food item deleted successfully",
                        HttpStatus.OK.value(),
                        null
                )
        );
    }
}
