package com.quickbite.dto.restaurant;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request DTO for restaurant owner onboarding and profile updates.
 */
public record OwnerRestaurantRequest(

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

        @NotBlank(message = "Restaurant PIN code is required")
        @Pattern(
                regexp = "^[1-9][0-9]{5}$",
                message = "Enter a valid 6-digit Indian PIN code"
        )
        String pinCode,

        @NotBlank(message = "Restaurant phone number is required")
        @Size(max = 20, message = "Phone number must not exceed 20 characters")
        @Pattern(
                regexp = "^[+0-9()\\- ]{7,20}$",
                message = "Enter a valid restaurant contact number"
        )
        String phone,

        @NotNull(message = "Delivery fee is required")
        @DecimalMin(value = "0.00", message = "Delivery fee must be 0.00 or greater")
        @Digits(integer = 8, fraction = 2, message = "Delivery fee must have up to 8 digits and 2 decimal places")
        BigDecimal deliveryFee

) {
}
