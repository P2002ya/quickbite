package com.quickbite.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for public restaurant owner registration.
 * Role is always assigned as RESTAURANT_OWNER on the server.
 */
public record OwnerRegisterRequest(

    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    String email,

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must contain 8 to 72 characters")
    String password,

    @NotBlank(message = "Phone number is required")
    @Pattern(
        regexp = "^[6-9][0-9]{9}$",
        message = "Enter a valid 10-digit Indian mobile number"
    )
    String phone,

    @Size(max = 500, message = "Address must not exceed 500 characters")
    String address,

    @Pattern(
        regexp = "^$|^[1-9][0-9]{5}$",
        message = "Enter a valid 6-digit Indian PIN code"
    )
    String pinCode

) {

    @Override
    public String toString() {
        return "OwnerRegisterRequest[password=PROTECTED]";
    }
}
