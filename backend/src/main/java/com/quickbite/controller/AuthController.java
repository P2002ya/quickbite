
package com.quickbite.controller;

import com.quickbite.dto.auth.ForgotPasswordRequest;
import com.quickbite.dto.auth.LoginRequest;
import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.auth.ResetPasswordRequest;
import com.quickbite.dto.user.ChangePasswordRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.security.ActiveUserSessionFilter;
import com.quickbite.service.AuthService;
import com.quickbite.service.PasswordResetService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository) {

        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.securityContextRepository = securityContextRepository;
        this.csrfTokenRepository = csrfTokenRepository;
    }

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<Map<String, String>>> csrf(
            CsrfToken csrfToken) {

        Map<String, String> tokenData = Map.of(
                "headerName", csrfToken.getHeaderName(),
                "parameterName", csrfToken.getParameterName(),
                "token", csrfToken.getToken()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                    ApiResponse.success(
                        "CSRF token retrieved successfully",
                        HttpStatus.OK.value(),
                        tokenData
                    )
                );
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse user = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    ApiResponse.success(
                        "Registration successful",
                        HttpStatus.CREATED.value(),
                        user
                    )
                );
    }

    @PostMapping("/register-owner")
    public ResponseEntity<ApiResponse<UserResponse>> registerOwner(
            @Valid @RequestBody OwnerRegisterRequest request) {

        UserResponse user = authService.registerOwner(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    ApiResponse.success(
                        "Restaurant owner registration successful",
                        HttpStatus.CREATED.value(),
                        user
                    )
                );
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        Authentication authentication =
                authService.authenticate(request);

        UserResponse user = authService.getCurrentUser(
                authentication.getName()
        );

        // Protect against session fixation
        ChangeSessionIdAuthenticationStrategy sessionStrategy =
                new ChangeSessionIdAuthenticationStrategy();

        sessionStrategy.onAuthentication(
                authentication,
                httpRequest,
                httpResponse
        );

        // Invalidate the previous CSRF token
        CsrfAuthenticationStrategy csrfStrategy =
                new CsrfAuthenticationStrategy(csrfTokenRepository);

        csrfStrategy.onAuthentication(
                authentication,
                httpRequest,
                httpResponse
        );

        // Create authenticated security context
        SecurityContext securityContext =
                SecurityContextHolder.createEmptyContext();

        securityContext.setAuthentication(authentication);

        SecurityContextHolder.setContext(securityContext);

        // Persist authentication in the HTTP session
        securityContextRepository.saveContext(
                securityContext,
                httpRequest,
                httpResponse
        );

        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.setAttribute(
                    ActiveUserSessionFilter.SESSION_AUTH_UTC_ATTR,
                    Instant.now().truncatedTo(ChronoUnit.MICROS).toString()
            );
        }

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                    ApiResponse.success(
                        "Login successful",
                        HttpStatus.OK.value(),
                        user
                    )
                );
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> currentUser(
            Authentication authentication) {

        UserResponse user = authService.getCurrentUser(
                authentication.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                    ApiResponse.success(
                        "User retrieved successfully",
                        HttpStatus.OK.value(),
                        user
                    )
                );
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {

        // Remove the existing CSRF token
        csrfTokenRepository.saveToken(null, request, response);

        // Clear authentication and invalidate the session
        SecurityContextLogoutHandler logoutHandler =
                new SecurityContextLogoutHandler();

        logoutHandler.setSecurityContextRepository(
                securityContextRepository);

        logoutHandler.logout(
                request,
                response,
                authentication
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                    ApiResponse.success(
                        "Logout successful",
                        HttpStatus.OK.value(),
                        null
                    )
                );
    }

    @PatchMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            Authentication authentication) {

        authService.changePassword(authentication.getName(), request);

        // Invalidate existing session tokens across devices; end active session cleanly so user re-authenticates
        csrfTokenRepository.saveToken(null, httpRequest, httpResponse);
        SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();
        logoutHandler.setSecurityContextRepository(securityContextRepository);
        logoutHandler.logout(httpRequest, httpResponse, authentication);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Password updated successfully. Please sign in again with your new password.",
                        HttpStatus.OK.value(),
                        null
                )
        );
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {

        passwordResetService.requestPasswordReset(
                request.email(),
                httpRequest.getRemoteAddr()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "If an active eligible account exists for that email address, a password reset link has been sent.",
                                HttpStatus.OK.value(),
                                null
                        )
                );
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.resetPassword(request.token(), request.newPassword());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Your password has been reset successfully. Sign in with your new password.",
                                HttpStatus.OK.value(),
                                null
                        )
                );
    }
}
