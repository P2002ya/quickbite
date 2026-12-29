package com.quickbite.dto.order;

public record RestaurantOperationsResponse(
        Long restaurantId,
        String restaurantName,
        long activeOrderCount,
        int maximumCapacity,
        int remainingCapacity,
        int utilizationPercent,
        boolean capacityReached,
        boolean workloadExceedsCapacity,
        boolean busyMode
) {
}
