
package com.quickbite.controller;

import com.quickbite.dto.auth.LoginRequest;
import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.user.ChangePasswordRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;

    public AuthController(
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository) {

        this.authService = authService;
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
            Authentication authentication) {

        authService.changePassword(authentication.getName(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Password updated successfully",
                        HttpStatus.OK.value(),
                        null
                )
        );
    }
}
