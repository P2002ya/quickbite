package com.quickbite.exception;

import com.quickbite.dto.cart.CartConflictResponse;

/**
 * Thrown when adding an item from a different restaurant requires customer confirmation.
 */
public class CartRestaurantConflictException extends RuntimeException {

    private final CartConflictResponse details;

    public CartRestaurantConflictException(String message, CartConflictResponse details) {
        super(message);
        this.details = details;
    }

    public CartConflictResponse getDetails() {
        return details;
    }
}
