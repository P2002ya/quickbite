package com.quickbite.response;

/**
 * Standard response structure for QuickBite REST APIs.
 */
public record ApiResponse<T>(
        boolean success,
        String message,
        int status,
        T data
) {

    public static <T> ApiResponse<T> success(
            String message, int status, T data) {

        return new ApiResponse<>(true, message, status, data);
    }

    public static <T> ApiResponse<T> error(
            String message, int status, T data) {

        return new ApiResponse<>(false, message, status, data);
    }
}
