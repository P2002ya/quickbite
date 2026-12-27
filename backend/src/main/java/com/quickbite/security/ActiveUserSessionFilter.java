package com.quickbite.security;

import com.quickbite.entity.User;
import com.quickbite.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;

/**
 * Verifies on each request that an authenticated database user remains active
 * and that the HTTP session has not been superseded by a password change or reset.
 */
@Component
public class ActiveUserSessionFilter extends OncePerRequestFilter {

    public static final String SESSION_AUTH_UTC_ATTR = "QB_AUTH_UTC_ISO";

    private final UserRepository userRepository;

    public ActiveUserSessionFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.getName() != null) {

            String normalizedEmail = authentication.getName().trim().toLowerCase(Locale.ROOT);
            Optional<User> dbUser = userRepository.findByEmail(normalizedEmail);

            if (dbUser.isPresent()) {
                User user = dbUser.get();
                String expectedAuthority = "ROLE_" + user.getRole().name();
                boolean hasExpectedRole = authentication.getAuthorities().stream()
                        .anyMatch(authority -> expectedAuthority.equals(authority.getAuthority()));

                boolean credentialSuperseded = false;
                HttpSession existingSession = request.getSession(false);
                if (existingSession != null && user.getPasswordUpdatedAt() != null) {
                    Object authTimeAttr = existingSession.getAttribute(SESSION_AUTH_UTC_ATTR);
                    if (authTimeAttr instanceof String authIso) {
                        try {
                            Instant sessionAuthInstant = Instant.parse(authIso);
                            Instant pwdUpdatedInstant = user.getPasswordUpdatedAt().toInstant(ZoneOffset.UTC);
                            if (pwdUpdatedInstant.isAfter(sessionAuthInstant)) {
                                credentialSuperseded = true;
                            }
                        } catch (Exception ignored) {
                            credentialSuperseded = true;
                        }
                    }
                }

                if (!Boolean.TRUE.equals(user.getActive()) || !hasExpectedRole || credentialSuperseded) {
                    SecurityContextHolder.clearContext();

                    HttpSession session = request.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }

                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.setHeader("Cache-Control", "no-store");
                    response.getWriter().write("""
                            {
                                "success": false,
                                "message": "Account is suspended or session is no longer valid",
                                "status": 401,
                                "data": null
                            }
                            """);
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
