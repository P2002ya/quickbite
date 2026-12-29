package com.quickbite.controller;

import com.quickbite.dto.checkout.CheckoutPlaceOrderRequest;
import com.quickbite.dto.checkout.CheckoutPreviewRequest;
import com.quickbite.dto.checkout.CheckoutPreviewResponse;
import com.quickbite.dto.checkout.CouponSummaryResponse;
import com.quickbite.dto.checkout.OrderResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.CheckoutService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CUSTOMER-only transactional checkout, coupon preview, and idempotent order placement endpoints.
 */
@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @GetMapping("/coupons")
    public ResponseEntity<ApiResponse<List<CouponSummaryResponse>>> getAvailableCoupons(
            Authentication authentication) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Available coupons retrieved successfully",
                        HttpStatus.OK.value(),
                        checkoutService.getAvailableCoupons(authentication.getName())
                )
        );
    }

    @PostMapping("/preview")
    public ResponseEntity<ApiResponse<CheckoutPreviewResponse>> previewCheckout(
            @Valid @RequestBody(required = false) CheckoutPreviewRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Checkout preview calculated successfully",
                        HttpStatus.OK.value(),
                        checkoutService.previewCheckout(authentication.getName(), request)
                )
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(
            @Valid @RequestBody CheckoutPlaceOrderRequest request,
            Authentication authentication) {

        OrderResponse order = checkoutService.placeOrder(authentication.getName(), request);
        HttpStatus status = order.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;

        String msg = order.paymentActionRequired()
                ? "Simulated UPI payment failed — retry payment or cancel attempt. Your cart has been preserved."
                : order.idempotentReplay()
                    ? "Order retrieved from existing checkout request"
                    : "Order placed successfully";

        return ResponseEntity.status(status)
                .body(ApiResponse.success(msg, status.value(), order));
    }
}
