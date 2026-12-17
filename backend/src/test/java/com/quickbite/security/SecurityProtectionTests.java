
package com.quickbite.security;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.test.context.support.WithMockUser;

import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class SecurityProtectionTests {

    @Autowired
    private MockMvc mockMvc;

    private static final String ALLOWED_ORIGIN =
            "http://localhost:5173";

    private static final String UNAPPROVED_ORIGIN =
            "https://untrusted.example";

    private static final String REGISTER_JSON = """
            {
                "fullName": "Test Customer",
                "email": "security-test@example.com",
                "password": "QuickBiteTest123",
                "phone": "9876543210",
                "address": "Pune, Maharashtra"
            }
            """;

    private static final String LOGIN_JSON = """
            {
                "email": "security-test@example.com",
                "password": "QuickBiteTest123"
            }
            """;

    @Test
    void shouldAllowConfiguredFrontendOrigin()
            throws Exception {

        mockMvc.perform(
                get("/api/auth/csrf")
                    .header(
                        HttpHeaders.ORIGIN,
                        ALLOWED_ORIGIN
                    )
        )
                .andExpect(status().isOk())

                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        ALLOWED_ORIGIN
                ))

                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS,
                        "true"
                ));
    }

    @Test
    void shouldRejectUnapprovedOrigin()
            throws Exception {

        mockMvc.perform(
                get("/api/auth/csrf")
                    .header(
                        HttpHeaders.ORIGIN,
                        UNAPPROVED_ORIGIN
                    )
        )
                .andExpect(status().isForbidden())

                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN
                ));
    }

    @Test
    void shouldAllowValidCorsPreflightRequest()
            throws Exception {

        mockMvc.perform(
                options("/api/auth/login")

                    .header(
                        HttpHeaders.ORIGIN,
                        ALLOWED_ORIGIN
                    )

                    .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                        "POST"
                    )

                    .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                        "Content-Type, X-CSRF-TOKEN"
                    )
        )
                .andExpect(status().isOk())

                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        ALLOWED_ORIGIN
                ))

                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        containsString("POST")
                ))

                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                        containsString("X-CSRF-TOKEN")
                ))

                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS,
                        "true"
                ));
    }

    @Test
    void shouldRejectUnapprovedPreflightOrigin()
            throws Exception {

        mockMvc.perform(
                options("/api/auth/login")

                    .header(
                        HttpHeaders.ORIGIN,
                        UNAPPROVED_ORIGIN
                    )

                    .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                        "POST"
                    )
        )
                .andExpect(status().isForbidden())

                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN
                ));
    }

    @Test
    void shouldRejectUnapprovedPreflightHeader()
            throws Exception {

        mockMvc.perform(
                options("/api/auth/login")

                    .header(
                        HttpHeaders.ORIGIN,
                        ALLOWED_ORIGIN
                    )

                    .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                        "POST"
                    )

                    .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                        "X-Unapproved-Header"
                    )
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectRegistrationWithoutCsrfToken()
            throws Exception {

        mockMvc.perform(
                post("/api/auth/register")

                    .contentType(MediaType.APPLICATION_JSON)

                    .content(REGISTER_JSON)
        )
                .andExpect(status().isForbidden())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(403));
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken()
            throws Exception {

        mockMvc.perform(
                post("/api/auth/login")

                    .contentType(MediaType.APPLICATION_JSON)

                    .content(LOGIN_JSON)
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectInvalidCsrfToken()
            throws Exception {

        mockMvc.perform(
                post("/api/auth/register")

                    .with(csrf().useInvalidToken())

                    .contentType(MediaType.APPLICATION_JSON)

                    .content(REGISTER_JSON)
        )
                .andExpect(status().isForbidden())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.message")
                        .value("Access denied"));
    }

    @Test
    void shouldReturnStandardUnauthorizedJsonResponse()
            throws Exception {

        mockMvc.perform(
                get("/api/auth/me")
        )
                .andExpect(status().isUnauthorized())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(401))

                .andExpect(jsonPath("$.message")
                        .value("Authentication required"))

                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                ));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldReturnStandardForbiddenJsonResponse()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/security-check")
        )
                .andExpect(status().isForbidden())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(403))

                .andExpect(jsonPath("$.message")
                        .value("Access denied"))

                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                ));
    }
}
