package com.quickbite.exception;

import com.quickbite.dto.cart.CartConflictResponse;
import com.quickbite.exception.CartValidationException;
import com.quickbite.exception.TooManyRequestsException;
import com.quickbite.response.ApiResponse;

import jakarta.persistence.OptimisticLockException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Centralized exception handling for QuickBite REST APIs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFound(
            ResourceNotFoundException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(
                        ex.getMessage(),
                        HttpStatus.NOT_FOUND.value(),
                        null));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(
            BadRequestException ex) {

        return ResponseEntity.badRequest()
                .body(ApiResponse.error(
                        ex.getMessage(),
                        HttpStatus.BAD_REQUEST.value(),
                        null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>>
            handleValidationException(
                    MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()));

        return ResponseEntity.badRequest()
                .body(ApiResponse.error(
                        "Validation failed",
                        HttpStatus.BAD_REQUEST.value(),
                        errors));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequestBody(
            HttpMessageNotReadableException ex) {

        return ResponseEntity.badRequest()
                .body(ApiResponse.error(
                        "Invalid request body",
                        HttpStatus.BAD_REQUEST.value(),
                        null));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        return ResponseEntity.badRequest()
                .body(ApiResponse.error(
                        "Invalid value for parameter: " + ex.getName(),
                        HttpStatus.BAD_REQUEST.value(),
                        null));
    }


@ExceptionHandler(AuthenticationException.class)
public ResponseEntity<ApiResponse<Void>> handleAuthenticationException(
        AuthenticationException exception) {

    return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(
                ApiResponse.error(
                    "Invalid email or password",
                    HttpStatus.UNAUTHORIZED.value(),
                    null
                )
            );
}

@ExceptionHandler(CartRestaurantConflictException.class)
public ResponseEntity<ApiResponse<CartConflictResponse>> handleCartRestaurantConflict(
        CartRestaurantConflictException ex) {

    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                ApiResponse.error(
                    ex.getMessage(),
                    HttpStatus.CONFLICT.value(),
                    ex.getDetails()
                )
            );
}

@ExceptionHandler(CartValidationException.class)
public ResponseEntity<ApiResponse<CartConflictResponse>> handleCartValidationException(
        CartValidationException ex) {

    return ResponseEntity
            .status(ex.getStatus())
            .body(
                ApiResponse.error(
                    ex.getMessage(),
                    ex.getStatus().value(),
                    ex.getDetails()
                )
            );
}

@ExceptionHandler({
    ObjectOptimisticLockingFailureException.class,
    OptimisticLockException.class
})
public ResponseEntity<ApiResponse<Void>> handleOptimisticLockConflict(Exception ex) {

    logger.warn("Concurrent cart or order modification detected: {}", ex.getMessage());

    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                ApiResponse.error(
                    "Your cart was modified concurrently. Please refresh and try again.",
                    HttpStatus.CONFLICT.value(),
                    null
                )
            );
}

@ExceptionHandler(TooManyRequestsException.class)
public ResponseEntity<ApiResponse<Void>> handleTooManyRequests(
        TooManyRequestsException ex) {

    return ResponseEntity
            .status(HttpStatus.TOO_MANY_REQUESTS)
            .body(
                ApiResponse.error(
                    ex.getMessage(),
                    HttpStatus.TOO_MANY_REQUESTS.value(),
                    null
                )
            );
}

@ExceptionHandler(AccessDeniedException.class)
public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(
        AccessDeniedException exception) {

    return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(
                ApiResponse.error(
                    "Access denied",
                    HttpStatus.FORBIDDEN.value(),
                    null
                )
            );
}

}
