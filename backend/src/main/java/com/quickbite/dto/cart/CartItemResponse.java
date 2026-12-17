package com.quickbite.dto.cart;

import java.math.BigDecimal;

/**
 * Cart line item response backed by live server-side dish pricing and availability.
 */
public record CartItemResponse(
        Long id,
        Long foodItemId,
        String foodName,
        String categoryName,
        Boolean categoryActive,
        BigDecimal unitPrice,
        BigDecimal previousPrice,
        boolean priceChanged,
        Integer quantity,
        BigDecimal lineTotal,
        Boolean available,
        Boolean vegetarian,
        String imageUrl,
        boolean valid,
        String warning
) {
}
