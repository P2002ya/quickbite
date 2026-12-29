package com.quickbite.dto.order;

import com.quickbite.entity.OrderStatus;

import java.time.LocalDateTime;

/**
 * After-commit order lifecycle event consumed by customer SSE subscribers.
 */
public record OrderStatusChangedEvent(
        String eventId,
        Long orderId,
        Long customerId,
        OrderStatus status,
        LocalDateTime updatedAt,
        String action
) {
}
