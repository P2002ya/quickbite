package com.quickbite.controller;

import com.quickbite.entity.PasswordResetToken;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.PasswordResetTokenRepository;
import com.quickbite.repository.UserRepository;
import com.quickbite.service.PasswordResetService;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "quickbite.mail.enabled=true",
        "quickbite.frontend-base-url=http://localhost:5173"
})
class Phase9EPasswordResetIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JavaMailSender javaMailSender;

    private User createSavedUser(String prefix, Role role, boolean active) {
        User user = new User(
                "Phase9E " + prefix,
                prefix + "-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("InitialPass123"),
                "9822012345",
                "Pune",
                role
        );
        user.setActive(active);
        return userRepository.saveAndFlush(user);
    }

    private String extractRawTokenFromMail() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, atLeastOnce()).send(captor.capture());
        List<SimpleMailMessage> messages = captor.getAllValues();
        SimpleMailMessage last = messages.get(messages.size() - 1);
        String body = last.getText();
        assertThat(body).contains("http://localhost:5173/reset-password?token=");
        return body.replaceAll("(?s).*http://localhost:5173/reset-password\\?token=([^\\s]+).*", "$1");
    }

    @Test
    void customerAndPartnerCanResetWithSingleUseTokenAndInvalidatePreExistingSessions() throws Exception {
        User customer = createSavedUser("cust", Role.CUSTOMER, true);
        User owner = createSavedUser("owner", Role.RESTAURANT_OWNER, true);

        try {
            // Establish two existing sessions for customer
            MvcResult loginRes1 = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "email": "%s",
                                        "password": "InitialPass123"
                                    }
                                    """.formatted(customer.getEmail())))
                    .andExpect(status().isOk())
                    .andReturn();
            MockHttpSession existingSession = (MockHttpSession) loginRes1.getRequest().getSession(false);

            mockMvc.perform(get("/api/auth/me").session(existingSession))
                    .andExpect(status().isOk());

            // 1. CSRF check on forgot-password
            mockMvc.perform(post("/api/auth/forgot-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\": \"" + customer.getEmail() + "\"}"))
                    .andExpect(status().isForbidden());

            // 2. Customer requests reset with untrusted spoofed Host header (must be ignored!)
            reset(javaMailSender);
            mockMvc.perform(post("/api/auth/forgot-password")
                            .with(csrf())
                            .header("Host", "evil-phishing.example.com")
                            .header("X-Forwarded-Host", "evil.example.com")
                            .with(req -> {
                                req.setRemoteAddr("198.51.100.10");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\": \"" + customer.getEmail() + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").doesNotExist());

            String rawToken1 = extractRawTokenFromMail();
            String expectedHash1 = PasswordResetService.sha256Hex(rawToken1);
            assertThat(expectedHash1).hasSize(64).isNotEqualTo(rawToken1);

            // Request a second token -> invalidates token 1
            reset(javaMailSender);
            mockMvc.perform(post("/api/auth/forgot-password")
                            .with(csrf())
                            .with(req -> {
                                req.setRemoteAddr("198.51.100.10");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\": \"" + customer.getEmail() + "\"}"))
                    .andExpect(status().isOk());
            String rawToken2 = extractRawTokenFromMail();

            PasswordResetToken stored1 = tokenRepository.findByTokenHash(expectedHash1).orElseThrow();
            assertThat(stored1.getInvalidatedAt()).isNotNull();

            // Invalidated token 1 is rejected
            mockMvc.perform(post("/api/auth/reset-password")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "token": "%s",
                                        "newPassword": "NewStrongPass999"
                                    }
                                    """.formatted(rawToken1)))
                    .andExpect(status().isBadRequest());

            // Token 2 succeeds -> BCrypt hashed & updates password_updated_at
            mockMvc.perform(post("/api/auth/reset-password")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "token": "%s",
                                        "newPassword": "NewStrongPass999"
                                    }
                                    """.formatted(rawToken2)))
                    .andExpect(status().isOk());

            // Pre-existing session MUST now return 401 immediately
            mockMvc.perform(get("/api/auth/me").session(existingSession))
                    .andExpect(status().isUnauthorized());

            // Reusing already consumed token 2 fails
            mockMvc.perform(post("/api/auth/reset-password")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "token": "%s",
                                        "newPassword": "AnotherPass123"
                                    }
                                    """.formatted(rawToken2)))
                    .andExpect(status().isBadRequest());

            // New password works, old password fails
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "email": "%s",
                                        "password": "InitialPass123"
                                    }
                                    """.formatted(customer.getEmail())))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "email": "%s",
                                        "password": "NewStrongPass999"
                                    }
                                    """.formatted(customer.getEmail())))
                    .andExpect(status().isOk());

            // Restaurant owner recovery works cleanly too
            reset(javaMailSender);
            mockMvc.perform(post("/api/auth/forgot-password")
                            .with(csrf())
                            .with(req -> {
                                req.setRemoteAddr("198.51.100.11");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\": \"" + owner.getEmail() + "\"}"))
                    .andExpect(status().isOk());
            String ownerToken = extractRawTokenFromMail();
            mockMvc.perform(post("/api/auth/reset-password")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "token": "%s",
                                        "newPassword": "OwnerNewPass888"
                                    }
                                    """.formatted(ownerToken)))
                    .andExpect(status().isOk());
        } finally {
            tokenRepository.deleteAll();
            userRepository.deleteAllById(List.of(customer.getId(), owner.getId()));
        }
    }

    @Test
    void unknownAdminAndSuspendedAccountsProduceGenericResponseWithoutSendingMail() throws Exception {
        User admin = createSavedUser("admin", Role.ADMIN, true);
        User suspended = createSavedUser("susp", Role.CUSTOMER, false);

        try {
            reset(javaMailSender);

            for (String email : List.of(
                    "nonexistent-" + UUID.randomUUID() + "@example.com",
                    admin.getEmail(),
                    suspended.getEmail())) {
                mockMvc.perform(post("/api/auth/forgot-password")
                                .with(csrf())
                                .with(req -> {
                                    req.setRemoteAddr("198.51.100.20");
                                    return req;
                                })
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"" + email + "\"}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true))
                        .andExpect(jsonPath("$.message").value(
                                "If an active eligible account exists for that email address, a password reset link has been sent."));
            }

            verifyNoInteractions(javaMailSender);
        } finally {
            userRepository.deleteAllById(List.of(admin.getId(), suspended.getId()));
        }
    }

    @Test
    void expiredTokenAccountRateLimitIpRateLimitAndChangePasswordInvalidationAreEnforced() throws Exception {
        User cust = createSavedUser("limit", Role.CUSTOMER, true);
        try {
            // 1. Expired token fails
            String expiredRaw = "expired-" + UUID.randomUUID();
            tokenRepository.saveAndFlush(new PasswordResetToken(
                    cust,
                    PasswordResetService.sha256Hex(expiredRaw),
                    LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1)
            ));
            mockMvc.perform(post("/api/auth/reset-password")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "token": "%s",
                                        "newPassword": "ValidPass1234"
                                    }
                                    """.formatted(expiredRaw)))
                    .andExpect(status().isBadRequest());

            // 2. Per-account cap (3 issued per 15 min) + 4th stays generic 200 without sending email
            reset(javaMailSender);
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                mockMvc.perform(post("/api/auth/forgot-password")
                                .with(csrf())
                                .with(req -> {
                                    req.setRemoteAddr("198.51.100.3" + idx);
                                    return req;
                                })
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"" + cust.getEmail() + "\"}"))
                        .andExpect(status().isOk());
            }
            // Pre-existing expired token counted as 1st created row in window -> only 2 new emails emitted
            assertThat(tokenRepository.countByUser_IdAndCreatedAtAfter(
                    cust.getId(), LocalDateTime.now(ZoneOffset.UTC).minusMinutes(16))).isEqualTo(3L);

            // 3. Per-IP cap (10 requests in 15 min) rejects 11th from same remoteAddr with 429
            for (int i = 0; i < PasswordResetService.MAX_IP_REQUESTS_PER_WINDOW; i++) {
                mockMvc.perform(post("/api/auth/forgot-password")
                                .with(csrf())
                                .with(req -> {
                                    req.setRemoteAddr("198.51.100.99");
                                    return req;
                                })
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\": \"missing-" + i + "@example.com\"}"))
                        .andExpect(status().isOk());
            }
            mockMvc.perform(post("/api/auth/forgot-password")
                            .with(csrf())
                            .with(req -> {
                                req.setRemoteAddr("198.51.100.99");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\": \"missing-11@example.com\"}"))
                    .andExpect(status().isTooManyRequests());

            // 4. Changing password via /api/auth/password invalidates pre-existing session B
            MvcResult s1 = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "email": "%s",
                                        "password": "InitialPass123"
                                    }
                                    """.formatted(cust.getEmail())))
                    .andExpect(status().isOk())
                    .andReturn();
            MockHttpSession sessionA = (MockHttpSession) s1.getRequest().getSession(false);

            MvcResult s2 = mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "email": "%s",
                                        "password": "InitialPass123"
                                    }
                                    """.formatted(cust.getEmail())))
                    .andExpect(status().isOk())
                    .andReturn();
            MockHttpSession sessionB = (MockHttpSession) s2.getRequest().getSession(false);

            mockMvc.perform(patch("/api/auth/password")
                            .session(sessionA)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                        "currentPassword": "InitialPass123",
                                        "newPassword": "ChangedPass456"
                                    }
                                    """))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/auth/me").session(sessionB))
                    .andExpect(status().isUnauthorized());
        } finally {
            tokenRepository.deleteAll();
            userRepository.deleteById(cust.getId());
        }
    }

    @Test
    void concurrentResetAttemptsUsingSameTokenOnlyAllowSingleConsumption() throws Exception {
        User cust = createSavedUser("race", Role.CUSTOMER, true);
        String rawToken = "conc-" + UUID.randomUUID();
        tokenRepository.saveAndFlush(new PasswordResetToken(
                cust,
                PasswordResetService.sha256Hex(rawToken),
                LocalDateTime.now(ZoneOffset.UTC).plusMinutes(10)
        ));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            Callable<Boolean> attempt1 = () -> {
                ready.countDown();
                go.await();
                try {
                    passwordResetService.resetPassword(rawToken, "ConcurrentPass111");
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            };
            Callable<Boolean> attempt2 = () -> {
                ready.countDown();
                go.await();
                try {
                    passwordResetService.resetPassword(rawToken, "ConcurrentPass222");
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            };

            Future<Boolean> f1 = pool.submit(attempt1);
            Future<Boolean> f2 = pool.submit(attempt2);
            ready.await();
            go.countDown();

            int successes = (f1.get() ? 1 : 0) + (f2.get() ? 1 : 0);
            assertThat(successes).isEqualTo(1);
        } finally {
            pool.shutdownNow();
            tokenRepository.deleteAll();
            userRepository.deleteById(cust.getId());
        }
    }
}
