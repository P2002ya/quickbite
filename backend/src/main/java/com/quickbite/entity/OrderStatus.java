package com.quickbite.entity;

/**
 * Approved order lifecycle statuses for QuickBite.
 * CONFIRMED is presented as "Accepted" in the customer and kitchen UI.
 */
public enum OrderStatus {
    PLACED,
    CONFIRMED,
    PREPARING,
    READY,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED,
    REJECTED
}
