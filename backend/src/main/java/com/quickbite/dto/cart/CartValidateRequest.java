package com.quickbite.dto.cart;

import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Optional request payload carrying client-observed prices and active delivery location.
 */
public record CartValidateRequest(
        Map<Long, BigDecimal> knownPrices,
        String deliveryPinCode,
        @Positive(message = "Delivery address ID must be a positive number")
        Long deliveryAddressId
) {
    public CartValidateRequest(Map<Long, BigDecimal> knownPrices) {
        this(knownPrices, null, null);
    }
}
