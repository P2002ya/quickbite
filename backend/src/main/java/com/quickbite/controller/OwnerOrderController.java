package com.quickbite.controller;

import com.quickbite.dto.order.OwnerOrderResponse;
import com.quickbite.dto.order.RejectOrderRequest;
import com.quickbite.dto.order.RestaurantOperationsResponse;
import com.quickbite.dto.order.UpdateBusyModeRequest;
import com.quickbite.dto.order.UpdateCapacityRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.OrderLifecycleService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import jakarta.validation.Valid;

/**
 * RESTAURANT_OWNER-only order read contracts for future kitchen UI.
 */
@RestController
@RequestMapping("/api/owner/orders")
public class OwnerOrderController {

    private final OrderLifecycleService orderLifecycleService;

    public OwnerOrderController(OrderLifecycleService orderLifecycleService) {
        this.orderLifecycleService = orderLifecycleService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OwnerOrderResponse>>> getMyOrders(
            Authentication authentication) {

        return ResponseEntity.ok(ApiResponse.success(
                "Owner orders retrieved successfully",
                HttpStatus.OK.value(),
                orderLifecycleService.getOwnerOrders(authentication.getName())
        ));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> getMyOrder(
            @PathVariable Long orderId,
            Authentication authentication) {

        return ResponseEntity.ok(ApiResponse.success(
                "Owner order retrieved successfully",
                HttpStatus.OK.value(),
                orderLifecycleService.getOwnerOrder(authentication.getName(), orderId)
        ));
    }

    @PostMapping("/{orderId}/accept")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> acceptOrder(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Order accepted successfully",
                HttpStatus.OK.value(),
                orderLifecycleService.acceptOrder(authentication.getName(), orderId)
        ));
    }

    @PostMapping("/{orderId}/reject")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> rejectOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody RejectOrderRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Order rejected successfully",
                HttpStatus.OK.value(),
                orderLifecycleService.rejectOrder(authentication.getName(), orderId, request.reason())
        ));
    }

    @PostMapping("/{orderId}/start-preparation")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> startPreparation(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Preparation started",
                HttpStatus.OK.value(),
                orderLifecycleService.startPreparation(authentication.getName(), orderId)
        ));
    }

    @PostMapping("/{orderId}/ready")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> markReady(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Order marked ready",
                HttpStatus.OK.value(),
                orderLifecycleService.markReady(authentication.getName(), orderId)
        ));
    }

    @PostMapping("/{orderId}/out-for-delivery")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> markOutForDelivery(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Order marked out for delivery",
                HttpStatus.OK.value(),
                orderLifecycleService.markOutForDelivery(authentication.getName(), orderId)
        ));
    }

    @PostMapping("/{orderId}/delivered")
    public ResponseEntity<ApiResponse<OwnerOrderResponse>> confirmDelivered(
            @PathVariable Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Delivery confirmed",
                HttpStatus.OK.value(),
                orderLifecycleService.confirmDelivered(authentication.getName(), orderId)
        ));
    }

    @GetMapping("/operations")
    public ResponseEntity<ApiResponse<RestaurantOperationsResponse>> getOperations(
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Restaurant operations retrieved successfully",
                HttpStatus.OK.value(),
                orderLifecycleService.getOperations(authentication.getName())
        ));
    }

    @PatchMapping("/operations/capacity")
    public ResponseEntity<ApiResponse<RestaurantOperationsResponse>> updateCapacity(
            @Valid @RequestBody UpdateCapacityRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Kitchen capacity updated",
                HttpStatus.OK.value(),
                orderLifecycleService.updateCapacity(authentication.getName(), request.capacity())
        ));
    }

    @PatchMapping("/operations/busy-mode")
    public ResponseEntity<ApiResponse<RestaurantOperationsResponse>> updateBusyMode(
            @Valid @RequestBody UpdateBusyModeRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Busy mode updated",
                HttpStatus.OK.value(),
                orderLifecycleService.updateBusyMode(authentication.getName(), request.busy())
        ));
    }
}
