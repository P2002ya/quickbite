package com.quickbite.dto.order;

/**
 * Backend-derived lifecycle actions exposed to future customer and kitchen UI.
 */
public enum OrderLifecycleAction {
    ACCEPT,
    REJECT,
    MARK_PREPARING,
    MARK_READY,
    MARK_OUT_FOR_DELIVERY,
    MARK_DELIVERED,
    CANCEL_ORDER
}
