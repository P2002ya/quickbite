package com.quickbite.dto.cart;

/**
 * Conflict details returned when a cart mutation hits a restaurant or delivery-location conflict.
 */
public record CartConflictResponse(
        String reasonCode,
        Long currentRestaurantId,
        String currentRestaurantName,
        Long requestedRestaurantId,
        String requestedRestaurantName,
        String deliveryPinCode
) {
    public CartConflictResponse(
            Long currentRestaurantId,
            String currentRestaurantName,
            Long requestedRestaurantId,
            String requestedRestaurantName) {
        this(
                "RESTAURANT_CONFLICT",
                currentRestaurantId,
                currentRestaurantName,
                requestedRestaurantId,
                requestedRestaurantName,
                null
        );
    }
}
