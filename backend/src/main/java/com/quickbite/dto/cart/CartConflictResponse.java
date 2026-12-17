package com.quickbite.dto.cart;

/**
 * Conflict details returned when a customer adds an item from a different restaurant.
 */
public record CartConflictResponse(
        Long currentRestaurantId,
        String currentRestaurantName,
        Long requestedRestaurantId,
        String requestedRestaurantName
) {
}
