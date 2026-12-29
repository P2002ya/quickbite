package com.quickbite.dto.checkout;

import com.quickbite.entity.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Public summary of an active promotional coupon for customer selection during checkout.
 */
public record CouponSummaryResponse(
        String code,
        String description,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal minOrderAmount,
        BigDecimal maxDiscountAmount,
        LocalDateTime validUntil,
        boolean eligibleForSubtotal
) {
}
