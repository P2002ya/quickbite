package com.quickbite.controller;

import com.quickbite.dto.restaurant.ServiceAreaRequest;
import com.quickbite.dto.restaurant.ServiceAreaResponse;
import com.quickbite.dto.user.UserStatusRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.ServiceAreaService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RESTAURANT_OWNER-only delivery PIN-code service area management APIs.
 */
@RestController
@RequestMapping("/api/owner/service-areas")
public class OwnerServiceAreaController {

    private final ServiceAreaService serviceAreaService;

    public OwnerServiceAreaController(ServiceAreaService serviceAreaService) {
        this.serviceAreaService = serviceAreaService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceAreaResponse>>> getMyServiceAreas(
            Authentication authentication) {

        List<ServiceAreaResponse> areas =
                serviceAreaService.getOwnerServiceAreas(authentication.getName());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Service areas retrieved successfully",
                        HttpStatus.OK.value(),
                        areas
                )
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceAreaResponse>> addServiceArea(
            @Valid @RequestBody ServiceAreaRequest request,
            Authentication authentication) {

        ServiceAreaResponse created =
                serviceAreaService.addOwnerServiceArea(authentication.getName(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Service area added successfully",
                                HttpStatus.CREATED.value(),
                                created
                        )
                );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ServiceAreaResponse>> updateServiceAreaStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusRequest request,
            Authentication authentication) {

        ServiceAreaResponse updated = serviceAreaService.updateOwnerServiceAreaStatus(
                authentication.getName(),
                id,
                request.active()
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Service area status updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteServiceArea(
            @PathVariable Long id,
            Authentication authentication) {

        serviceAreaService.deleteOwnerServiceArea(authentication.getName(), id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Service area removed successfully",
                        HttpStatus.OK.value(),
                        null
                )
        );
    }
}
