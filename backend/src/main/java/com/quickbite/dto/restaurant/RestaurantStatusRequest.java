
package com.quickbite.dto.restaurant;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for changing restaurant opening status.
 *
 * Only authenticated administrators can use the
 * corresponding restaurant management endpoint.
 */
public record RestaurantStatusRequest(

        @NotNull(message = "Restaurant opening status is required")
        Boolean open

) {
}
