package com.quickbite.dto.category;

import java.time.LocalDateTime;

/**
 * Response DTO for global food category details.
 */
public record CategoryResponse(

        Long id,
        String name,
        String description,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}
