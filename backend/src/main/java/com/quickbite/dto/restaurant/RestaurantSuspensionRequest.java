package com.quickbite.dto.restaurant;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for suspending or reactivating a restaurant by an administrator.
 */
public record RestaurantSuspensionRequest(

        @NotNull(message = "Active status is required")
        Boolean active,

        @Size(max = 500, message = "Suspension reason must not exceed 500 characters")
        String reason

) {
}
