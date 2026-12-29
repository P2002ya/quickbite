package com.quickbite.controller;

import com.quickbite.dto.checkout.OrderResponse;
import com.quickbite.dto.checkout.RetryPaymentRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.CheckoutService;
import com.quickbite.service.OrderEventService;
import com.quickbite.service.OrderLifecycleService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.http.MediaType;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * CUSTOMER-only order receipt, history, simulated UPI retry, and unpaid recovery endpoints.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final CheckoutService checkoutService;
    private final OrderEventService orderEventService;
    private final OrderLifecycleService orderLifecycleService;

    public OrderController(CheckoutService checkoutService, OrderEventService orderEventService,
                           OrderLifecycleService orderLifecycleService) {
        this.checkoutService = checkoutService;
        this.orderEventService = orderEventService;
        this.orderLifecycleService = orderLifecycleService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getMyOrders(Authentication authentication) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Orders retrieved successfully",
                        HttpStatus.OK.value(),
                        checkoutService.getCustomerOrders(authentication.getName())
                )
        );
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderReceipt(
            @PathVariable Long orderId,
            Authentication authentication) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Order receipt retrieved successfully",
                        HttpStatus.OK.value(),
                        checkoutService.getCustomerOrderReceipt(authentication.getName(), orderId)
                )
        );
    }

    @GetMapping(value = "/{orderId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamOrderEvents(
            @PathVariable Long orderId,
            Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication required");
        }
        return orderEventService.subscribe(authentication.getName(), orderId);
    }

    @PostMapping("/{orderId}/retry-payment")
    public ResponseEntity<ApiResponse<OrderResponse>> retryPayment(
            @PathVariable Long orderId,
            @Valid @RequestBody(required = false) RetryPaymentRequest request,
            Authentication authentication) {

        OrderResponse updated = checkoutService.retryPayment(authentication.getName(), orderId, request);
        String msg = updated.paymentActionRequired()
                ? "Simulated UPI retry failed. You may retry again or cancel."
                : "Simulated UPI payment completed successfully";

        return ResponseEntity.ok(ApiResponse.success(msg, HttpStatus.OK.value(), updated));
    }

    @PostMapping("/{orderId}/cancel-payment")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelUnpaidOrder(
            @PathVariable Long orderId,
            Authentication authentication) {

        OrderResponse cancelled = checkoutService.cancelUnpaidOrder(authentication.getName(), orderId);
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Unpaid simulated UPI order cancelled; cart preserved.",
                        HttpStatus.OK.value(),
                        cancelled
                )
        );
    }

    @PostMapping("/{orderId}/cancel-before-acceptance")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelBeforeAcceptance(
            @PathVariable Long orderId,
            Authentication authentication) {
        orderLifecycleService.cancelBeforeAcceptance(authentication.getName(), orderId);
        OrderResponse receipt = checkoutService.getCustomerOrderReceipt(authentication.getName(), orderId);
        return ResponseEntity.ok(ApiResponse.success(
                "Order cancelled before restaurant acceptance.",
                HttpStatus.OK.value(),
                receipt
        ));
    }
}
