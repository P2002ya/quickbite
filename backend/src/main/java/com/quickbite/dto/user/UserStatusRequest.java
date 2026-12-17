package com.quickbite.dto.user;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for administrator user account suspension or reactivation.
 */
public record UserStatusRequest(

        @NotNull(message = "Account active status is required")
        Boolean active

) {
}
