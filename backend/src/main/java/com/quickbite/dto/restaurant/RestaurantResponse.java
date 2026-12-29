package com.quickbite.dto.restaurant;

import com.quickbite.entity.ApprovalStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for restaurant information.
 *
 * Used by public, restaurant owner, and admin APIs.
 * Does not expose JPA entity relationships or sensitive owner details.
 */
public record RestaurantResponse(

        Long id,

        String name,

        String description,

        String cuisineType,

        String address,

        String city,

        String phone,

        Boolean open,

        BigDecimal rating,

        LocalDateTime createdAt,

        LocalDateTime updatedAt,

        Long ownerId,

        String ownerName,

        String pinCode,

        BigDecimal deliveryFee,

        ApprovalStatus approvalStatus,

        String rejectionReason,

        LocalDateTime reviewedAt,

        Boolean active,

        String suspendedReason,

        Boolean busyMode

) {
}
