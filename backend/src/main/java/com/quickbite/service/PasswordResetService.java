package com.quickbite.service;

import com.quickbite.entity.PasswordResetToken;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.TooManyRequestsException;
import com.quickbite.repository.PasswordResetTokenRepository;
import com.quickbite.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Secure password recovery service using CSPRNG single-use tokens, SHA-256 hashing,
 * bounded rate limiting, user-level locking, and env-configured SMTP delivery.
 */
@Service
public class PasswordResetService {

    private static final Logger logger = LoggerFactory.getLogger(PasswordResetService.class);

    public static final int TOKEN_EXPIRY_MINUTES = 15;
    public static final int MAX_ACCOUNT_REQUESTS_PER_WINDOW = 3;
    public static final int MAX_IP_REQUESTS_PER_WINDOW = 10;
    public static final int RATE_LIMIT_WINDOW_MINUTES = 15;
    private static final int MAX_TRACKED_IPS = 5000;
    private static final int RAW_TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentHashMap<String, IpWindow> ipWindows = new ConcurrentHashMap<>();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String mailFrom;
    private final String frontendBaseUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${quickbite.mail.enabled:false}") boolean mailEnabled,
            @Value("${quickbite.mail.from:no-reply@quickbite.local}") String mailFrom,
            @Value("${quickbite.frontend-base-url:http://localhost:5173}") String frontendBaseUrl) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom == null || mailFrom.isBlank() ? "no-reply@quickbite.local" : mailFrom.strip();
        this.frontendBaseUrl = validateTrustedBaseUrl(frontendBaseUrl);
    }

    @Transactional
    public void requestPasswordReset(String rawEmail, String remoteAddr) {
        enforceIpRateLimit(remoteAddr);

        if (rawEmail == null || rawEmail.isBlank()) {
            return;
        }
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        LocalDateTime nowUtc = currentUtcMicros();

        User user = userRepository.findByEmailForUpdate(email).orElse(null);
        if (!isEligibleForSelfServiceRecovery(user)) {
            // Do not disclose whether the email exists, is inactive, or belongs to an ADMIN
            return;
        }

        long recentCount = tokenRepository.countByUser_IdAndCreatedAtAfter(
                user.getId(),
                nowUtc.minusMinutes(RATE_LIMIT_WINDOW_MINUTES)
        );
        if (recentCount >= MAX_ACCOUNT_REQUESTS_PER_WINDOW) {
            logger.warn("Per-account password reset frequency threshold reached for userId={}", user.getId());
            return;
        }

        // Invalidate previously issued active tokens so only the latest link works
        tokenRepository.invalidateActiveTokensForUser(user.getId(), nowUtc);

        String rawToken = generateRawToken();
        String tokenHash = sha256Hex(rawToken);
        PasswordResetToken resetToken = new PasswordResetToken(
                user,
                tokenHash,
                nowUtc.plusMinutes(TOKEN_EXPIRY_MINUTES)
        );
        tokenRepository.saveAndFlush(resetToken);

        sendResetEmail(user.getEmail(), user.getFullName(), rawToken);
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequestException("Invalid or expired password reset link");
        }
        validateNewPassword(newPassword);

        String tokenHash = sha256Hex(rawToken.strip());
        PasswordResetToken initialLookup = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset link"));

        // Lock the owning user first so concurrent resets across the same or different tokens serialize safely
        User user = userRepository.findByIdForUpdate(initialLookup.getUser().getId())
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset link"));

        if (!isEligibleForSelfServiceRecovery(user)) {
            throw new BadRequestException("This account is not eligible for password reset");
        }

        PasswordResetToken token = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset link"));

        LocalDateTime nowUtc = currentUtcMicros();
        if (token.getUsedAt() != null
                || token.getInvalidatedAt() != null
                || token.getExpiresAt().isBefore(nowUtc)) {
            throw new BadRequestException("Invalid or expired password reset link");
        }

        LocalDateTime effectiveUpdateTs = nextStrictTimestampAfter(user.getPasswordUpdatedAt(), nowUtc);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordUpdatedAt(effectiveUpdateTs);
        userRepository.saveAndFlush(user);

        token.setUsedAt(nowUtc);
        tokenRepository.saveAndFlush(token);
        tokenRepository.invalidateActiveTokensForUser(user.getId(), nowUtc);

        logger.info("Password reset completed for userId={}", user.getId());
    }

    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    public static LocalDateTime nextStrictTimestampAfter(LocalDateTime existing, LocalDateTime candidateNowUtc) {
        if (existing == null || candidateNowUtc.isAfter(existing)) {
            return candidateNowUtc;
        }
        return existing.plusNanos(1_000L);
    }

    private void enforceIpRateLimit(String remoteAddr) {
        String key = (remoteAddr == null || remoteAddr.isBlank()) ? "unknown" : remoteAddr.strip();
        Instant now = Instant.now();

        if (ipWindows.size() >= MAX_TRACKED_IPS) {
            ipWindows.entrySet().removeIf(entry ->
                    entry.getValue().windowStart.plusSeconds(RATE_LIMIT_WINDOW_MINUTES * 60L).isBefore(now));
            if (ipWindows.size() >= MAX_TRACKED_IPS) {
                ipWindows.clear();
            }
        }

        IpWindow window = ipWindows.compute(key, (k, existing) -> {
            if (existing == null
                    || existing.windowStart.plusSeconds(RATE_LIMIT_WINDOW_MINUTES * 60L).isBefore(now)) {
                return new IpWindow(now, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });

        if (window.count.get() > MAX_IP_REQUESTS_PER_WINDOW) {
            throw new TooManyRequestsException(
                    "Too many password recovery attempts. Please wait 15 minutes before trying again.");
        }
    }

    private void sendResetEmail(String recipientEmail, String recipientName, String rawToken) {
        if (!mailEnabled || mailSender == null) {
            logger.warn("SMTP mail delivery is disabled or unconfigured (quickbite.mail.enabled={}). Password reset email was not transmitted.", mailEnabled);
            return;
        }

        String encodedToken = URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        String resetUrl = frontendBaseUrl + "/reset-password?token=" + encodedToken;
        String safeName = (recipientName == null || recipientName.isBlank()) ? "QuickBite User" : recipientName.strip();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(recipientEmail);
        message.setSubject("QuickBite Password Reset Request");
        message.setText("""
                Hello %s,

                We received a request to reset your QuickBite account password.
                Use the link below within %d minutes to choose a new password (single use only):

                %s

                If you did not request this reset, you can safely ignore this email. Your existing password remains unchanged.
                """.formatted(safeName, TOKEN_EXPIRY_MINUTES, resetUrl));

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            // Never log resetUrl or token
            logger.error("Failed to dispatch password reset email via configured SMTP provider: {}", ex.getMessage());
        }
    }

    private boolean isEligibleForSelfServiceRecovery(User user) {
        if (user == null || !Boolean.TRUE.equals(user.getActive())) {
            return false;
        }
        return user.getRole() == Role.CUSTOMER || user.getRole() == Role.RESTAURANT_OWNER;
    }

    private void validateNewPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new BadRequestException("New password is required");
        }
        if (password.length() < 8) {
            throw new BadRequestException("New password must be at least 8 characters");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password must not exceed 72 UTF-8 bytes");
        }
    }

    private String generateRawToken() {
        byte[] bytes = new byte[RAW_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private LocalDateTime currentUtcMicros() {
        return LocalDateTime.ofInstant(Instant.now().truncatedTo(ChronoUnit.MICROS), ZoneOffset.UTC);
    }

    private String validateTrustedBaseUrl(String rawUrl) {
        String candidate = (rawUrl == null || rawUrl.isBlank()) ? "http://localhost:5173" : rawUrl.strip();
        URI uri = URI.create(candidate);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!("http".equals(scheme) || "https".equals(scheme)) || uri.getHost() == null) {
            throw new IllegalArgumentException("quickbite.frontend-base-url must be a valid HTTP/HTTPS URL");
        }
        return candidate.endsWith("/") ? candidate.substring(0, candidate.length() - 1) : candidate;
    }

    private record IpWindow(Instant windowStart, AtomicInteger count) {
    }
}
