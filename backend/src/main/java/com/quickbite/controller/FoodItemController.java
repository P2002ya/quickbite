package com.quickbite.controller;

import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.FoodItemService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Public food search and Smart Meal Finder REST APIs.
 */
@RestController
@RequestMapping("/api/food-items")
public class FoodItemController {

    private final FoodItemService foodItemService;

    public FoodItemController(FoodItemService foodItemService) {
        this.foodItemService = foodItemService;
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<FoodItemResponse>>> searchFoodItems(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean vegetarian,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String pinCode) {

        List<FoodItemResponse> items = foodItemService.searchSmartMeals(
                query,
                categoryId,
                vegetarian,
                minPrice,
                maxPrice,
                pinCode
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food items retrieved successfully",
                        HttpStatus.OK.value(),
                        items
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FoodItemResponse>> getFoodItemById(
            @PathVariable Long id) {

        FoodItemResponse item = foodItemService.getPublicFoodItemById(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Food item retrieved successfully",
                        HttpStatus.OK.value(),
                        item
                )
        );
    }
}
