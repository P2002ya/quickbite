package com.quickbite.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Customer profile & default delivery address update request.
 */
public record UpdateProfileRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = "^[6-9][0-9]{9}$",
                message = "Enter a valid 10-digit Indian mobile number"
        )
        String phone,

        @NotBlank(message = "Address is required")
        @Size(max = 500, message = "Address must not exceed 500 characters")
        String address,

        @Pattern(
                regexp = "^(|[1-9][0-9]{5})$",
                message = "Enter a valid 6-digit Indian PIN code"
        )
        String pinCode
) {
    public UpdateProfileRequest(String fullName, String phone, String address) {
        this(fullName, phone, address, null);
    }
}
