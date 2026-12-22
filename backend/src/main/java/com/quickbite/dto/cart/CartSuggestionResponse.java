package com.quickbite.dto.cart;

import java.math.BigDecimal;
import java.util.List;

/**
 * Intelligent Cart Guardian same-restaurant replacement suggestions for an unavailable cart item.
 */
public record CartSuggestionResponse(
        Long cartItemId,
        Long unavailableFoodItemId,
        String unavailableFoodName,
        BigDecimal originalPrice,
        List<CartReplacementOption> suggestions
) {

    public record CartReplacementOption(
            Long foodItemId,
            String name,
            String categoryName,
            BigDecimal unitPrice,
            BigDecimal priceDifference,
            Boolean vegetarian,
            String imageUrl,
            String reason
    ) {
    }
}
