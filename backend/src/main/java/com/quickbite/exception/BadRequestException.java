package com.quickbite.exception;

/**
 * Exception thrown when a request violates
 * QuickBite validation or business rules.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
