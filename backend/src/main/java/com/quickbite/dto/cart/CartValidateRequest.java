package com.quickbite.dto.cart;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Optional request payload carrying client-observed prices for Cart Guardian comparison.
 */
public record CartValidateRequest(
        Map<Long, BigDecimal> knownPrices
) {
}
