
package com.quickbite.controller;

import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.service.AuthService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class AuthControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    private static final String TEST_PASSWORD =
            "QuickBiteTest123";

    private String uniqueEmail() {

        return "test-" + UUID.randomUUID()
                + "@example.com";
    }

    private UserResponse registerTestCustomer() {

        return authService.register(
                new RegisterRequest(
                    "Test Customer",
                    uniqueEmail(),
                    TEST_PASSWORD,
                    "9876543210",
                    "Pune, Maharashtra"
                )
        );
    }

    private String registrationJson(String email) {

        return """
                {
                    "fullName": "Test Customer",
                    "email": "%s",
                    "password": "QuickBiteTest123",
                    "phone": "9876543210",
                    "address": "Pune, Maharashtra"
                }
                """.formatted(email);
    }

    private String loginJson(
            String email,
            String password) {

        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }

    @Test
    void shouldRetrieveCsrfToken() throws Exception {

        mockMvc.perform(get("/api/auth/csrf"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success")
                        .value(true))

                .andExpect(jsonPath("$.status")
                        .value(200))

                .andExpect(jsonPath("$.data.headerName")
                        .value("X-CSRF-TOKEN"))

                .andExpect(jsonPath("$.data.token")
                        .isNotEmpty());
    }

    @Test
    void shouldRegisterCustomerThroughApi()
            throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(
                post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registrationJson(email))
        )

                .andExpect(status().isCreated())

                .andExpect(jsonPath("$.success")
                        .value(true))

                .andExpect(jsonPath("$.status")
                        .value(201))

                .andExpect(jsonPath("$.data.id")
                        .isNumber())

                .andExpect(jsonPath("$.data.email")
                        .value(email))

                .andExpect(jsonPath("$.data.role")
                        .value("CUSTOMER"))

                .andExpect(jsonPath("$.data.active")
                        .value(true))

                .andExpect(jsonPath("$.data.password")
                        .doesNotExist())

                .andExpect(jsonPath("$.data.passwordHash")
                        .doesNotExist());
    }

    @Test
    void shouldRejectDuplicateRegistration()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        mockMvc.perform(
                post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        registrationJson(customer.email())
                    )
        )

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(400))

                .andExpect(jsonPath("$.message")
                        .value("Email is already registered"));
    }

    @Test
    void shouldRejectInvalidRegistrationData()
            throws Exception {

        String invalidRequest = """
                {
                    "fullName": "",
                    "email": "invalid-email",
                    "password": "123",
                    "phone": "12345"
                }
                """;

        mockMvc.perform(
                post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidRequest)
        )

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))

                .andExpect(jsonPath("$.data.fullName")
                        .exists())

                .andExpect(jsonPath("$.data.email")
                        .exists())

                .andExpect(jsonPath("$.data.password")
                        .exists())

                .andExpect(jsonPath("$.data.phone")
                        .exists());
    }

    @Test
    void shouldLoginWithValidCredentials()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        mockMvc.perform(
                post("/api/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        loginJson(
                            customer.email(),
                            TEST_PASSWORD
                        )
                    )
        )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success")
                        .value(true))

                .andExpect(jsonPath("$.message")
                        .value("Login successful"))

                .andExpect(jsonPath("$.data.email")
                        .value(customer.email()))

                .andExpect(jsonPath("$.data.role")
                        .value("CUSTOMER"))

                .andExpect(jsonPath("$.data.passwordHash")
                        .doesNotExist());
    }

    @Test
    void shouldRejectInvalidLoginCredentials()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        mockMvc.perform(
                post("/api/auth/login")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        loginJson(
                            customer.email(),
                            "IncorrectPassword123"
                        )
                    )
        )

                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(401))

                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password"));
    }

    @Test
    void shouldRejectUnauthenticatedCurrentUserRequest()
            throws Exception {

        mockMvc.perform(get("/api/auth/me"))

                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(401))

                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));
    }

    @Test
    void shouldRejectMalformedRegistrationJson()
            throws Exception {

        mockMvc.perform(
                post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{ invalid-json")
        )

                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.message")
                        .value("Invalid request body"));
    }
}
