package com.quickbite.dto.restaurant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for adding a delivery PIN-code service area to a restaurant.
 */
public record ServiceAreaRequest(

        @NotBlank(message = "PIN code is required")
        @Pattern(
                regexp = "^[1-9][0-9]{5}$",
                message = "Enter a valid 6-digit Indian PIN code"
        )
        String pinCode,

        @Size(max = 100, message = "Area name must not exceed 100 characters")
        String areaName

) {
}
