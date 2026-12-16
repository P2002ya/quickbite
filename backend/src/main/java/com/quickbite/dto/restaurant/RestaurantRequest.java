
package com.quickbite.dto.restaurant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating and updating restaurant details.
 *
 * Validation is enforced by Spring Boot when @Valid is
 * applied to the controller request body.
 */
public record RestaurantRequest(

        @NotBlank(message = "Restaurant name is required")
        @Size(max = 150, message = "Restaurant name must not exceed 150 characters")
        String name,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        @NotBlank(message = "Cuisine type is required")
        @Size(max = 100, message = "Cuisine type must not exceed 100 characters")
        String cuisineType,

        @NotBlank(message = "Restaurant address is required")
        @Size(max = 500, message = "Address must not exceed 500 characters")
        String address,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must not exceed 100 characters")
        String city,

        @NotBlank(message = "Restaurant phone number is required")
        @Size(max = 20, message = "Phone number must not exceed 20 characters")
        @Pattern(
                regexp = "^[+0-9()\\- ]{7,20}$",
                message = "Enter a valid restaurant contact number"
        )
        String phone

) {
}
