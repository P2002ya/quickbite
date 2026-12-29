package com.quickbite.dto.order;

import jakarta.validation.constraints.NotNull;

public record UpdateBusyModeRequest(
        @NotNull(message = "Busy mode value is required")
        Boolean busy
) {
}
