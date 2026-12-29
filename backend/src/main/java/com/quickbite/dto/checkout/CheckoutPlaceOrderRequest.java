package com.quickbite.dto.checkout;

import com.quickbite.entity.PaymentMethod;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Idempotent checkout placement payload; financial totals are always calculated server-side.
 */
public record CheckoutPlaceOrderRequest(

        @NotBlank(message = "Checkout request ID is required")
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{8,64}$",
                message = "Checkout request ID must be 8–64 alphanumeric, hyphen, or underscore characters"
        )
        String checkoutRequestId,

        @NotNull(message = "Delivery address ID is required")
        @Positive(message = "Delivery address ID must be a positive number")
        Long deliveryAddressId,

        String deliveryPinCode,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @Pattern(
                regexp = "^(|SUCCESS|FAILURE)$",
                message = "Simulation outcome must be SUCCESS or FAILURE"
        )
        String simulateOutcome,

        @Size(max = 40, message = "Coupon code must not exceed 40 characters")
        String couponCode,

        @Size(max = 300, message = "Cooking instructions must not exceed 300 characters")
        String cookingInstructions,

        @Size(max = 300, message = "Delivery instructions must not exceed 300 characters")
        String deliveryInstructions
) {
}
