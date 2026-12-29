package com.quickbite.controller;

import com.quickbite.dto.checkout.OrderResponse;
import com.quickbite.dto.checkout.RetryPaymentRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.CheckoutService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CUSTOMER-only order receipt, history, simulated UPI retry, and unpaid recovery endpoints.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final CheckoutService checkoutService;

    public OrderController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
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
}
