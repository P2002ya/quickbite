package com.quickbite.dto;

import com.quickbite.dto.user.UpdateProfileRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.Role;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DtoValidationTests {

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
    void shouldAcceptValidProfile() {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "Test Customer",
                        "9876543210",
                        "Pune, Maharashtra"
                );

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    void shouldRejectBlankFullName() {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "",
                        "9876543210",
                        "Pune, Maharashtra"
                );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .equals("fullName"));
    }

    @Test
    void shouldRejectInvalidPhoneNumber() {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "Test Customer",
                        "12345",
                        "Pune, Maharashtra"
                );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .equals("phone"));
    }

    @Test
    void shouldRejectBlankAddress() {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "Test Customer",
                        "9876543210",
                        ""
                );

        assertThat(validator.validate(request))
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .equals("address"));
    }

    @Test
    void shouldRejectExcessiveFieldLengths() {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "A".repeat(101),
                        "9876543210",
                        "A".repeat(501)
                );

        assertThat(validator.validate(request))
                .extracting(violation ->
                        violation.getPropertyPath().toString())
                .contains("fullName", "address");
    }

    @Test
    void shouldCreateUserResponseWithoutPasswordField() {

        UserResponse response = new UserResponse(
                1L,
                "Test Customer",
                "test@example.com",
                "9876543210",
                "Pune, Maharashtra",
                Role.CUSTOMER,
                true
        );

        assertThat(response.id()).isEqualTo(1L);

        assertThat(response.role())
                .isEqualTo(Role.CUSTOMER);

        assertThat(UserResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly(
                        "id",
                        "fullName",
                        "email",
                        "phone",
                        "address",
                        "pinCode",
                        "role",
                        "active"
                );
    }
}
