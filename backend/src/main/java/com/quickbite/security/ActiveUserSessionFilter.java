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
import java.util.Locale;
import java.util.Optional;

/**
 * Verifies on each request that an authenticated database user remains active.
 * Immediately revokes existing HTTP sessions when an account is suspended.
 */
@Component
public class ActiveUserSessionFilter extends OncePerRequestFilter {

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

                if (!Boolean.TRUE.equals(user.getActive()) || !hasExpectedRole) {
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
