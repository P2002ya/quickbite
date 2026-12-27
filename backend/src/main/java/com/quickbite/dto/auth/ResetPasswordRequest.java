package com.quickbite.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload to complete a single-use password reset with a valid recovery token.
 */
public record ResetPasswordRequest(

        @NotBlank(message = "Reset token is required")
        @Size(max = 200, message = "Invalid reset token format")
        String token,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 72, message = "New password must be between 8 and 72 characters")
        String newPassword
) {
}
