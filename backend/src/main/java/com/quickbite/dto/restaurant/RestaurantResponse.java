
package com.quickbite.dto.restaurant;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for restaurant information.
 *
 * Used by public restaurant APIs and admin APIs.
 * Does not expose JPA entity relationships.
 */
public record RestaurantResponse(

        Long id,

        String name,

        String description,

        String cuisineType,

        String address,

        String city,

        String phone,

        Boolean open,

        BigDecimal rating,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}
