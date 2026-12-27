package com.quickbite.exception;

/**
 * Thrown when a security-sensitive endpoint exceeds its configured rate limit.
 */
public class TooManyRequestsException extends RuntimeException {

    public TooManyRequestsException(String message) {
        super(message);
    }
}
