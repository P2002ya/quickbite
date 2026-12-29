package com.quickbite.dto.order;

/**
 * A state-derived action contract. Disabled actions explain why future UI must not enable them.
 */
public record PermittedActionResponse(
        OrderLifecycleAction action,
        boolean enabled,
        String reason
) {
}
