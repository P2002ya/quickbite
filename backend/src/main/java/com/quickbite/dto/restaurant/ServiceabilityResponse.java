package com.quickbite.dto.restaurant;

/**
 * Response DTO indicating whether a restaurant delivers to a requested PIN code.
 */
public record ServiceabilityResponse(

        Long restaurantId,
        String pinCode,
        Boolean serviceable,
        String areaName

) {
}
