package com.quickbite.dto.user;

import com.quickbite.entity.Role;

/**
 * Response DTO containing user profile information
 * without exposing sensitive authentication data.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String address,
        String pinCode,
        Role role,
        Boolean active
) {
    /**
     * Backward-compatible 7-argument constructor preserving Phase 3–6 callers.
     */
    public UserResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String address,
            Role role,
            Boolean active) {
        this(id, fullName, email, phone, address, null, role, active);
    }
}
