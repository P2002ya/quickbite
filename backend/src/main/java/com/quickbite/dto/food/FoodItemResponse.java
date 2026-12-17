package com.quickbite.dto.food;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for menu items and food search results.
 */
public record FoodItemResponse(

        Long id,
        Long restaurantId,
        String restaurantName,
        Boolean restaurantOpen,
        String restaurantCity,
        BigDecimal restaurantDeliveryFee,
        Long categoryId,
        String categoryName,
        String name,
        String description,
        BigDecimal price,
        Boolean available,
        Boolean vegetarian,
        String imageUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
