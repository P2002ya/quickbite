package com.quickbite.dto.restaurant;

import java.time.LocalDateTime;

/**
 * Response DTO for a restaurant's PIN-code service area.
 */
public record ServiceAreaResponse(

        Long id,
        Long restaurantId,
        String pinCode,
        String areaName,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
