
package com.quickbite.service;

import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RegistrationIntegrationTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private static final String TEST_PASSWORD =
            "QuickBiteTest123";

    private String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@example.com";
    }

    @Test
    void shouldRegisterCustomerSuccessfully() {

        String email = uniqueEmail();

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                email,
                TEST_PASSWORD,
                "9876543210",
                "Pune, Maharashtra"
        );

        UserResponse response =
                authService.register(request);

        entityManager.flush();
        entityManager.clear();

        User savedUser = userRepository.findByEmail(email)
                .orElseThrow();

        assertThat(response.id()).isNotNull();

        assertThat(response.id())
                .isEqualTo(savedUser.getId());

        assertThat(response.fullName())
                .isEqualTo("Test Customer");

        assertThat(savedUser.getRole())
                .isEqualTo(Role.CUSTOMER);

        assertThat(savedUser.getActive()).isTrue();

        assertThat(savedUser.getPasswordHash())
                .isNotEqualTo(TEST_PASSWORD);

        assertThat(
                passwordEncoder.matches(
                    TEST_PASSWORD,
                    savedUser.getPasswordHash()
                )
        ).isTrue();
    }

    @Test
    void shouldNormalizeEmailBeforeRegistration() {

        String email = uniqueEmail()
                .toUpperCase(Locale.ROOT);

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                email,
                TEST_PASSWORD,
                "9876543210",
                "Pune"
        );

        UserResponse response =
                authService.register(request);

        entityManager.flush();
        entityManager.clear();

        String normalizedEmail =
                email.toLowerCase(Locale.ROOT);

        assertThat(response.email())
                .isEqualTo(normalizedEmail);

        User savedUser =
                userRepository.findByEmail(normalizedEmail)
                        .orElseThrow();

        assertThat(savedUser.getEmail())
                .isEqualTo(normalizedEmail);
    }

    @Test
    void shouldRejectDuplicateEmail() {

        String email = uniqueEmail();

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                email,
                TEST_PASSWORD,
                "9876543210",
                "Pune"
        );

        authService.register(request);

        RegisterRequest duplicateRequest =
                new RegisterRequest(
                    "Another Customer",
                    email.toUpperCase(Locale.ROOT),
                    TEST_PASSWORD,
                    "9876543210",
                    "Mumbai"
                );

        assertThatThrownBy(() ->
                authService.register(duplicateRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Email is already registered");
    }

    @Test
    void shouldRegisterCustomerWithoutAddress() {

        String email = uniqueEmail();

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                email,
                TEST_PASSWORD,
                "9876543210",
                null
        );

        UserResponse response =
                authService.register(request);

        entityManager.flush();
        entityManager.clear();

        assertThat(response.address()).isNull();

        User savedUser =
                userRepository.findByEmail(email)
                        .orElseThrow();

        assertThat(savedUser.getAddress()).isNull();
    }

    @Test
    void shouldRejectPasswordExceeding72Utf8Bytes() {

        String longPassword = "é".repeat(37);

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                uniqueEmail(),
                longPassword,
                "9876543210",
                "Pune"
        );

        assertThatThrownBy(() ->
                authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(
                    "Password must not exceed 72 UTF-8 bytes"
                );
    }
}
