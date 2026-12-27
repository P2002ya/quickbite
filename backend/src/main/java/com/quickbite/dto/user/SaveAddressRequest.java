package com.quickbite.dto.user;

import com.quickbite.entity.AddressLabel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request payload for creating or updating a saved customer delivery address.
 */
public record SaveAddressRequest(

        @NotNull(message = "Address label is required")
        AddressLabel label,

        @NotBlank(message = "Recipient name is required")
        @Size(min = 2, max = 100, message = "Recipient name must be between 2 and 100 characters")
        String recipientName,

        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = "^[6-9][0-9]{9}$",
                message = "Enter a valid 10-digit Indian mobile number"
        )
        String phone,

        @NotBlank(message = "Address line is required")
        @Size(min = 5, max = 500, message = "Address line must be between 5 and 500 characters")
        String addressLine,

        @Size(max = 150, message = "Landmark must not exceed 150 characters")
        String landmark,

        @Size(max = 100, message = "City must not exceed 100 characters")
        String city,

        @NotBlank(message = "PIN code is required")
        @Pattern(
                regexp = "^[1-9][0-9]{5}$",
                message = "Enter a valid 6-digit Indian PIN code"
        )
        String pinCode,

        Boolean defaultAddress
) {
}
