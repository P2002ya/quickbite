
package com.quickbite.service;

import com.quickbite.dto.auth.LoginRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        validatePasswordLength(request.password());

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException(
                    "Email is already registered");
        }

        User user = new User();

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.password()));
        user.setPhone(request.phone().trim());

        String address = request.address();

        user.setAddress(
                address == null || address.isBlank()
                        ? null
                        : address.trim()
        );

        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        try {
            User savedUser = userRepository.saveAndFlush(user);

            return mapToUserResponse(savedUser);

        } catch (DataIntegrityViolationException exception) {

            throw new BadRequestException(
                    "Unable to register with the supplied details");
        }
    }

    public Authentication authenticate(LoginRequest request) {

        String email = normalizeEmail(request.email());

        validatePasswordLength(request.password());

        UsernamePasswordAuthenticationToken authenticationToken =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        email,
                        request.password()
                );

        return authenticationManager.authenticate(
                authenticationToken);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository
                .findByEmail(normalizeEmail(email))
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));

        return mapToUserResponse(user);
    }

    private UserResponse mapToUserResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getAddress(),
                user.getRole(),
                user.getActive()
        );
    }

    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordLength(String password) {

        if (password == null || password.isBlank()) {
            throw new BadRequestException(
                    "Password is required");
        }

        int passwordBytes =
                password.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > 72) {
            throw new BadRequestException(
                    "Password must not exceed 72 UTF-8 bytes");
        }
    }
}
