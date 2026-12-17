package com.quickbite.dto.food;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request DTO for creating or updating a restaurant menu food item.
 */
public record FoodItemRequest(

        @NotNull(message = "Category is required")
        Long categoryId,

        @NotBlank(message = "Food item name is required")
        @Size(max = 150, message = "Food item name must not exceed 150 characters")
        String name,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00", message = "Price must be 0.00 or greater")
        @Digits(integer = 8, fraction = 2, message = "Price must have up to 8 digits and 2 decimal places")
        BigDecimal price,

        @NotNull(message = "Vegetarian flag is required")
        Boolean vegetarian,

        Boolean available,

        @Size(max = 500, message = "Image URL must not exceed 500 characters")
        String imageUrl

) {
}
