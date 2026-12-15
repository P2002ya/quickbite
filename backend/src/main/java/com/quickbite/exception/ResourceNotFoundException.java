package com.quickbite.exception;

/**
 * Exception thrown when a requested QuickBite resource
 * does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
