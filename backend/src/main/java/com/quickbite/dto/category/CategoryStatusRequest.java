package com.quickbite.dto.category;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for activating or deactivating a category.
 */
public record CategoryStatusRequest(

        @NotNull(message = "Category active status is required")
        Boolean active

) {
}
