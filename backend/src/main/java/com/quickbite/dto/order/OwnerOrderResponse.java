package com.quickbite.dto.order;

import com.quickbite.dto.checkout.OrderResponse;
import com.quickbite.entity.OrderStatus;
import com.quickbite.entity.PaymentMethod;
import com.quickbite.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Owner-scoped order contract for future kitchen UI. List summaries omit private delivery details.
 */
public record OwnerOrderResponse(
        Long id,
        Long restaurantId,
        String restaurantName,
        OrderStatus status,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        boolean kitchenEligible,
        boolean activeKitchenQueueEligible,
        BigDecimal subtotalAmount,
        BigDecimal deliveryFeeSnapshot,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        Integer itemCount,
        String dishSummary,
        String deliveryName,
        String deliveryPhone,
        String deliveryAddress,
        String deliveryPinCode,
        String cookingInstructions,
        String deliveryInstructions,
        Long waitingForAcceptanceMinutes,
        Long preparationElapsedMinutes,
        Long preparationDurationMinutes,
        boolean needsAttention,
        String attentionReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<OrderResponse.OrderItemResponse> items,
        List<OrderResponse.OrderStatusHistoryResponse> statusHistory,
        List<PermittedActionResponse> permittedActions
) {
}
