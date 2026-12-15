package com.quickbite.dto.user;

import com.quickbite.entity.Role;

/**
 * Response DTO containing customer profile information
 * without exposing sensitive authentication data.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String address,
        Role role,
        Boolean active
) {
}
