package com.quickbite.exception;

import com.quickbite.dto.cart.CartConflictResponse;
import org.springframework.http.HttpStatus;

/**
 * Exception representing a structured cart validation or delivery serviceability conflict.
 */
public class CartValidationException extends RuntimeException {

    private final HttpStatus status;
    private final String reasonCode;
    private final CartConflictResponse details;

    public CartValidationException(
            HttpStatus status,
            String reasonCode,
            String message,
            CartConflictResponse details) {
        super(message);
        this.status = status;
        this.reasonCode = reasonCode;
        this.details = details;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getReasonCode() {
        return reasonCode;
    }

    public CartConflictResponse getDetails() {
        return details;
    }
}
