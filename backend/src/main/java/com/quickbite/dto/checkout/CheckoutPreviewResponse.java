package com.quickbite.dto.checkout;

import com.quickbite.dto.cart.CartItemResponse;

import java.math.BigDecimal;
import java.util.List;

/**
 * Server-authoritative checkout pricing breakdown and delivery validation preview.
 */
public record CheckoutPreviewResponse(
        Long restaurantId,
        String restaurantName,
        Long deliveryAddressId,
        String deliveryLabel,
        String deliveryName,
        String deliveryPhone,
        String deliveryAddressLine,
        String deliveryPinCode,
        boolean addressComplete,
        boolean locationServiceable,
        String serviceAreaName,
        boolean checkoutReady,
        boolean busyMode,
        String busyMessage,
        BigDecimal subtotalAmount,
        BigDecimal deliveryFeeAmount,
        String appliedCouponCode,
        boolean couponValid,
        String couponMessage,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        List<String> warnings,
        List<CartItemResponse> items
) {
}
