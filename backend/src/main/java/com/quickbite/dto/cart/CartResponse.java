package com.quickbite.dto.cart;

import java.math.BigDecimal;
import java.util.List;

/**
 * Full customer cart summary with server-calculated totals and Intelligent Cart Guardian status.
 */
public record CartResponse(
        Long cartId,
        Long restaurantId,
        String restaurantName,
        String restaurantCity,
        Boolean restaurantOpen,
        Boolean restaurantActive,
        String restaurantApprovalStatus,
        BigDecimal deliveryFee,
        BigDecimal subtotal,
        BigDecimal totalAmount,
        int itemCount,
        int distinctItemCount,
        boolean empty,
        boolean checkoutReady,
        String deliveryPinCode,
        boolean locationServiceable,
        String serviceAreaName,
        String incompatibilityReason,
        List<String> warnings,
        List<CartItemResponse> items
) {
}
