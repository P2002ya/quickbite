package com.quickbite.dto.food;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for toggling food item availability.
 */
public record FoodItemAvailabilityRequest(

        @NotNull(message = "Availability status is required")
        Boolean available

) {
}
