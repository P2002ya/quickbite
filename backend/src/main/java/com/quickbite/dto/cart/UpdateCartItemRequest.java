package com.quickbite.dto.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request payload for updating a cart line item's quantity.
 */
public record UpdateCartItemRequest(

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 20, message = "Quantity cannot exceed 20 per item")
        Integer quantity,

        String deliveryPinCode,

        @Positive(message = "Delivery address ID must be a positive number")
        Long deliveryAddressId
) {
    public UpdateCartItemRequest(Integer quantity) {
        this(quantity, null, null);
    }
}
