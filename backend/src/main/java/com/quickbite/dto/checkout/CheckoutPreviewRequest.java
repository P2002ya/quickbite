package com.quickbite.dto.checkout;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request payload to compute authoritative server-side checkout pricing and eligibility preview.
 */
public record CheckoutPreviewRequest(

        @Positive(message = "Delivery address ID must be a positive number")
        Long deliveryAddressId,

        String deliveryPinCode,

        @Size(max = 40, message = "Coupon code must not exceed 40 characters")
        String couponCode
) {
}
