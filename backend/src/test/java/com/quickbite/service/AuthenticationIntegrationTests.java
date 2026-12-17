
package com.quickbite.service;

import com.quickbite.dto.auth.LoginRequest;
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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthenticationIntegrationTests {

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

        return "test-" + UUID.randomUUID()
                + "@example.com";
    }

    private UserResponse registerTestCustomer() {

        RegisterRequest request = new RegisterRequest(
                "Test Customer",
                uniqueEmail(),
                TEST_PASSWORD,
                "9876543210",
                "Pune, Maharashtra"
        );

        UserResponse response =
                authService.register(request);

        entityManager.flush();
        entityManager.clear();

        return response;
    }

    @Test
    void shouldAuthenticateCustomerWithValidCredentials() {

        UserResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email(),
                TEST_PASSWORD
        );

        Authentication authentication =
                authService.authenticate(request);

        assertThat(authentication.isAuthenticated())
                .isTrue();

        assertThat(authentication.getName())
                .isEqualTo(customer.email());

        assertThat(authentication.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder(
                "ROLE_CUSTOMER",
                "FACTOR_PASSWORD"
        );

        assertThat(authentication.getCredentials())
                .isNull();
    }

    @Test
    void shouldRejectIncorrectPassword() {

        UserResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email(),
                "IncorrectPassword123"
        );

        assertThatThrownBy(() ->
                authService.authenticate(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void shouldRejectUnregisteredEmail() {

        LoginRequest request = new LoginRequest(
                uniqueEmail(),
                TEST_PASSWORD
        );

        assertThatThrownBy(() ->
                authService.authenticate(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void shouldAuthenticateUsingUppercaseEmail() {

        UserResponse customer = registerTestCustomer();

        LoginRequest request = new LoginRequest(
                customer.email().toUpperCase(Locale.ROOT),
                TEST_PASSWORD
        );

        Authentication authentication =
                authService.authenticate(request);

        assertThat(authentication.isAuthenticated())
                .isTrue();

        assertThat(authentication.getName())
                .isEqualTo(customer.email());
    }

    @Test
    void shouldRejectDisabledCustomerAccount() {

        UserResponse customer = registerTestCustomer();

        User user = userRepository
                .findByEmail(customer.email())
                .orElseThrow();

        user.setActive(false);

        userRepository.saveAndFlush(user);

        entityManager.clear();

        LoginRequest request = new LoginRequest(
                customer.email(),
                TEST_PASSWORD
        );

        assertThatThrownBy(() ->
                authService.authenticate(request))
                .isInstanceOf(DisabledException.class);
    }

    @Test
    void shouldAuthenticateAdminWithAdminAuthority() {

        String email = uniqueEmail();

        User admin = new User();

        admin.setFullName("Test Administrator");
        admin.setEmail(email);

        admin.setPasswordHash(
                passwordEncoder.encode(TEST_PASSWORD)
        );

        admin.setPhone("9876543210");
        admin.setAddress("Pune, Maharashtra");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);

        userRepository.saveAndFlush(admin);

        entityManager.clear();

        LoginRequest request = new LoginRequest(
                email,
                TEST_PASSWORD
        );

        Authentication authentication =
                authService.authenticate(request);

        assertThat(authentication.isAuthenticated())
                .isTrue();

        assertThat(authentication.getName())
                .isEqualTo(email);

        assertThat(authentication.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder(
                "ROLE_ADMIN",
                "FACTOR_PASSWORD"
        );
    }

    @Test
    void shouldRetrieveAuthenticatedUserDetails() {

        UserResponse customer = registerTestCustomer();

        Authentication authentication =
                authService.authenticate(
                    new LoginRequest(
                        customer.email(),
                        TEST_PASSWORD
                    )
                );

        UserResponse response =
                authService.getCurrentUser(
                    authentication.getName()
                );

        assertThat(response.id())
                .isEqualTo(customer.id());

        assertThat(response.email())
                .isEqualTo(customer.email());

        assertThat(response.fullName())
                .isEqualTo("Test Customer");

        assertThat(response.role())
                .isEqualTo(Role.CUSTOMER);

        assertThat(response.active()).isTrue();
    }

    @Test
    void shouldRejectLoginPasswordExceeding72Utf8Bytes() {

        UserResponse customer = registerTestCustomer();

        String longPassword = "é".repeat(37);

        LoginRequest request = new LoginRequest(
                customer.email(),
                longPassword
        );

        assertThatThrownBy(() ->
                authService.authenticate(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(
                    "Password must not exceed 72 UTF-8 bytes"
                );
    }
}
