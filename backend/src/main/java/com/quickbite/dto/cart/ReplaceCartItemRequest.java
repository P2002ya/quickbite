package com.quickbite.dto.cart;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Explicit customer confirmation request to swap an unavailable cart item for a valid replacement.
 */
public record ReplaceCartItemRequest(

        @NotNull(message = "Replacement food item ID is required")
        @Positive(message = "Replacement food item ID must be a positive number")
        Long replacementFoodItemId,

        String deliveryPinCode,

        @Positive(message = "Delivery address ID must be a positive number")
        Long deliveryAddressId
) {
    public ReplaceCartItemRequest(Long replacementFoodItemId) {
        this(replacementFoodItemId, null, null);
    }
}
