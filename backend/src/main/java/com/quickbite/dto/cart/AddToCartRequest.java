package com.quickbite.dto.cart;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Request payload for adding a food item to the customer's cart.
 */
public record AddToCartRequest(

        @NotNull(message = "Food item ID is required")
        @Positive(message = "Food item ID must be a positive number")
        Long foodItemId,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 20, message = "Quantity cannot exceed 20 per item")
        Integer quantity,

        Boolean replaceCart,

        @DecimalMin(value = "0.00", message = "Expected price must be 0.00 or greater")
        BigDecimal expectedPrice,

        String deliveryPinCode,

        @Positive(message = "Delivery address ID must be a positive number")
        Long deliveryAddressId
) {
    public AddToCartRequest(
            Long foodItemId,
            Integer quantity,
            Boolean replaceCart,
            BigDecimal expectedPrice) {
        this(foodItemId, quantity, replaceCart, expectedPrice, null, null);
    }
}
