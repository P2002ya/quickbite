
package com.quickbite.controller;

import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.User;
import com.quickbite.repository.UserRepository;
import com.quickbite.service.AuthService;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class SessionIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    private static final String TEST_PASSWORD =
            "QuickBiteTest123";

    private record CsrfSession(
            MockHttpSession session,
            String headerName,
            String token
    ) {}

    private UserResponse registerTestCustomer() {

        String email = "test-" + UUID.randomUUID()
                + "@example.com";

        return authService.register(
                new RegisterRequest(
                    "Test Customer",
                    email,
                    TEST_PASSWORD,
                    "9876543210",
                    "Pune, Maharashtra"
                )
        );
    }

    private CsrfSession retrieveCsrfToken()
            throws Exception {

        return retrieveCsrfToken(new MockHttpSession());
    }

    private CsrfSession retrieveCsrfToken(
            MockHttpSession session
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                get("/api/auth/csrf")
                    .session(session)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token")
                        .isNotEmpty())
                .andReturn();

        String responseBody =
                result.getResponse().getContentAsString();

        String headerName = JsonPath.read(
                responseBody,
                "$.data.headerName"
        );

        String token = JsonPath.read(
                responseBody,
                "$.data.token"
        );

        MockHttpSession currentSession =
                (MockHttpSession) result.getRequest()
                        .getSession(false);

        assertThat(currentSession).isNotNull();

        return new CsrfSession(
                currentSession,
                headerName,
                token
        );
    }

    private MockHttpSession login(
            UserResponse customer,
            CsrfSession csrfSession
    ) throws Exception {

        String loginRequest = """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(
                    customer.email(),
                    TEST_PASSWORD
                );

        MvcResult result = mockMvc.perform(
        post("/api/auth/login")
            .session(csrfSession.session())
            .with(request -> {
                request.setRequestedSessionId(
                    csrfSession.session().getId()
                );
                request.setRequestedSessionIdValid(true);
                request.setRequestedSessionIdFromCookie(true);
                return request;
            })
            .header(
                csrfSession.headerName(),
                csrfSession.token()
            )
            .contentType(MediaType.APPLICATION_JSON)
            .content(loginRequest)
)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andReturn();

        MockHttpSession authenticatedSession =
                (MockHttpSession) result.getRequest()
                        .getSession(false);

        assertThat(authenticatedSession).isNotNull();

        return authenticatedSession;
    }

    @Test
    void shouldMaintainAuthenticationAcrossRequests()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        CsrfSession csrfSession =
                retrieveCsrfToken();

        MockHttpSession authenticatedSession =
                login(customer, csrfSession);

        mockMvc.perform(
                get("/api/auth/me")
                    .session(authenticatedSession)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.email")
                        .value(customer.email()))
                .andExpect(jsonPath("$.data.role")
                        .value("CUSTOMER"))
                .andExpect(jsonPath("$.data.passwordHash")
                        .doesNotExist());

        mockMvc.perform(
                get("/api/auth/me")
                    .session(authenticatedSession)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email")
                        .value(customer.email()));
    }

    @Test
    void shouldChangeSessionIdAfterLogin()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        CsrfSession csrfSession =
                retrieveCsrfToken();

        String originalSessionId =
                csrfSession.session().getId();

        MockHttpSession authenticatedSession =
                login(customer, csrfSession);

        assertThat(authenticatedSession.getId())
                .isNotEqualTo(originalSessionId);
    }

    @Test
    void shouldRejectRequestWithoutAuthenticatedSession()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        CsrfSession csrfSession =
                retrieveCsrfToken();

        login(customer, csrfSession);

        mockMvc.perform(get("/api/auth/me"))

                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));
    }

    @Test
    void shouldInvalidateSessionAfterLogout()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        MockHttpSession authenticatedSession =
                login(customer, retrieveCsrfToken());

        CsrfSession freshCsrf =
                retrieveCsrfToken(authenticatedSession);

        mockMvc.perform(
                post("/api/auth/logout")
                    .session(authenticatedSession)
                    .header(
                        freshCsrf.headerName(),
                        freshCsrf.token()
                    )
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success")
                        .value(true))

                .andExpect(jsonPath("$.message")
                        .value("Logout successful"));

        assertThat(authenticatedSession.isInvalid())
                .isTrue();

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectLogoutWithoutCsrfToken()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        MockHttpSession authenticatedSession =
                login(customer, retrieveCsrfToken());

        mockMvc.perform(
                post("/api/auth/logout")
                    .session(authenticatedSession)
        )
                .andExpect(status().isForbidden());

        assertThat(authenticatedSession.isInvalid())
                .isFalse();

        mockMvc.perform(
                get("/api/auth/me")
                    .session(authenticatedSession)
        )
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectOldCsrfTokenAfterLogin()
            throws Exception {

        UserResponse customer =
                registerTestCustomer();

        CsrfSession oldCsrf =
                retrieveCsrfToken();

        MockHttpSession authenticatedSession =
                login(customer, oldCsrf);

        mockMvc.perform(
                post("/api/auth/logout")
                    .session(authenticatedSession)
                    .header(
                        oldCsrf.headerName(),
                        oldCsrf.token()
                    )
        )
                .andExpect(status().isForbidden());

        assertThat(authenticatedSession.isInvalid())
                .isFalse();

        CsrfSession freshCsrf =
                retrieveCsrfToken(authenticatedSession);

        mockMvc.perform(
                post("/api/auth/logout")
                    .session(authenticatedSession)
                    .header(
                        freshCsrf.headerName(),
                        freshCsrf.token()
                    )
        )
                .andExpect(status().isOk());

        assertThat(authenticatedSession.isInvalid())
                .isTrue();
    }

    @Test
    void shouldRevokeExistingSessionWhenAccountIsSuspended()
            throws Exception {

        String ownerEmail = "suspended-owner-" + UUID.randomUUID() + "@example.com";
        UserResponse owner = authService.registerOwner(new OwnerRegisterRequest(
                "Suspended Owner",
                ownerEmail,
                TEST_PASSWORD,
                "9876543210",
                "Pune",
                "411001"
        ));

        MockHttpSession ownerSession = login(owner, retrieveCsrfToken());

        // Active session works before suspension
        mockMvc.perform(get("/api/auth/me").session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("RESTAURANT_OWNER"));

        // Suspend user in DB
        User ownerEntity = userRepository.findById(owner.id()).orElseThrow();
        ownerEntity.setActive(false);
        userRepository.saveAndFlush(ownerEntity);

        // Existing session is immediately rejected and invalidated
        mockMvc.perform(get("/api/auth/me").session(ownerSession))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        assertThat(ownerSession.isInvalid()).isTrue();
    }
}
