
package com.quickbite.dto;

import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.auth.LoginRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthDtoValidationTests {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidRegistrationRequest() {

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                "customer@example.com",
                "QuickBite123",
                "9876543210",
                "Pune, Maharashtra"
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectBlankFullName() {

        RegisterRequest request = new RegisterRequest(
                "",
                "customer@example.com",
                "QuickBite123",
                "9876543210",
                "Pune"
        );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                    violation.getPropertyPath()
                            .toString().equals("fullName")
                );
    }

    @Test
    void shouldRejectInvalidEmail() {

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                "invalid-email",
                "QuickBite123",
                "9876543210",
                "Pune"
        );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                    violation.getPropertyPath()
                            .toString().equals("email")
                );
    }

    @Test
    void shouldRejectShortPassword() {

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                "customer@example.com",
                "123",
                "9876543210",
                "Pune"
        );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                    violation.getPropertyPath()
                            .toString().equals("password")
                );
    }

    @Test
    void shouldRejectInvalidPhoneNumber() {

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                "customer@example.com",
                "QuickBite123",
                "12345",
                "Pune"
        );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                    violation.getPropertyPath()
                            .toString().equals("phone")
                );
    }

    @Test
    void shouldAcceptRegistrationWithoutAddress() {

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                "customer@example.com",
                "QuickBite123",
                "9876543210",
                null
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldAcceptValidLoginRequest() {

        LoginRequest request = new LoginRequest(
                "customer@example.com",
                "QuickBite123"
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectBlankLoginPassword() {

        LoginRequest request = new LoginRequest(
                "customer@example.com",
                ""
        );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                    violation.getPropertyPath()
                            .toString().equals("password")
                );
    }

    @Test
    void shouldNotExposePasswordsInToString() {

        String password = "QuickBiteSecret123";

        RegisterRequest registerRequest =
                new RegisterRequest(
                    "Test Customer",
                    "customer@example.com",
                    password,
                    "9876543210",
                    "Pune"
                );

        LoginRequest loginRequest =
                new LoginRequest(
                    "customer@example.com",
                    password
                );

        assertThat(registerRequest.toString())
                .doesNotContain(password);

        assertThat(loginRequest.toString())
                .doesNotContain(password);
    }
}
