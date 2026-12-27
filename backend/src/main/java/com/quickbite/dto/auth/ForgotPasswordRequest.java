package com.quickbite.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload to initiate password recovery for an eligible CUSTOMER or RESTAURANT_OWNER account.
 */
public record ForgotPasswordRequest(

        @NotBlank(message = "Email address is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email
) {
}
