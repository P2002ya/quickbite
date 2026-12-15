package com.quickbite.exception;

import com.quickbite.response.ApiResponse;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void shouldHandleResourceNotFoundException() {

        ResourceNotFoundException exception =
                new ResourceNotFoundException(
                        "Restaurant not found"
                );

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleResourceNotFound(exception);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().success())
                .isFalse();

        assertThat(response.getBody().status())
                .isEqualTo(404);

        assertThat(response.getBody().message())
                .isEqualTo("Restaurant not found");

        assertThat(response.getBody().data())
                .isNull();
    }

    @Test
    void shouldHandleBadRequestException() {

        BadRequestException exception =
                new BadRequestException(
                        "Invalid cart quantity"
                );

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleBadRequest(exception);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().success())
                .isFalse();

        assertThat(response.getBody().status())
                .isEqualTo(400);

        assertThat(response.getBody().message())
                .isEqualTo("Invalid cart quantity");
    }

    @Test
    void shouldCreateSuccessfulApiResponse() {

        ApiResponse<String> response =
                ApiResponse.success(
                        "Operation successful",
                        200,
                        "Test data"
                );

        assertThat(response.success()).isTrue();

        assertThat(response.status()).isEqualTo(200);

        assertThat(response.message())
                .isEqualTo("Operation successful");

        assertThat(response.data())
                .isEqualTo("Test data");
    }
}
