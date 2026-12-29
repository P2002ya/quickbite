package com.quickbite.dto.checkout;

import com.quickbite.entity.OrderStatus;
import com.quickbite.entity.PaymentMethod;
import com.quickbite.entity.PaymentStatus;
import com.quickbite.dto.order.PermittedActionResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Full order confirmation, receipt, payment state, and immutable delivery/item snapshot DTO.
 */
public record OrderResponse(
        Long id,
        String checkoutRequestId,
        Long restaurantId,
        String restaurantName,
        String restaurantCity,
        OrderStatus status,
        BigDecimal subtotalAmount,
        BigDecimal deliveryFeeSnapshot,
        String couponCodeSnapshot,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        String deliveryName,
        String deliveryPhone,
        String deliveryAddress,
        String deliveryPinCode,
        String cookingInstructions,
        String deliveryInstructions,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        String paymentReference,
        String paymentFailureReason,
        String paymentReversalReference,
        LocalDateTime paymentReversalAt,
        boolean kitchenQueued,
        boolean paymentActionRequired,
        boolean idempotentReplay,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<OrderItemResponse> items,
        List<OrderStatusHistoryResponse> statusHistory,
        List<PermittedActionResponse> permittedActions
) {
    public record OrderItemResponse(
            Long id,
            Long foodItemId,
            String foodNameSnapshot,
            BigDecimal unitPriceSnapshot,
            Integer quantity,
            BigDecimal lineTotal
    ) {}

    public record OrderStatusHistoryResponse(
            OrderStatus fromStatus,
            OrderStatus toStatus,
            String note,
            LocalDateTime createdAt
    ) {}
}
