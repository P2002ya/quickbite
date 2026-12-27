package com.quickbite.service;

import com.quickbite.dto.auth.LoginRequest;
import com.quickbite.dto.auth.OwnerRegisterRequest;
import com.quickbite.dto.auth.RegisterRequest;
import com.quickbite.dto.user.ChangePasswordRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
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
        return registerUserWithRole(
                request.fullName(),
                request.email(),
                request.password(),
                request.phone(),
                request.address(),
                null,
                Role.CUSTOMER
        );
    }

    @Transactional
    public UserResponse registerOwner(OwnerRegisterRequest request) {
        return registerUserWithRole(
                request.fullName(),
                request.email(),
                request.password(),
                request.phone(),
                request.address(),
                request.pinCode(),
                Role.RESTAURANT_OWNER
        );
    }

    private UserResponse registerUserWithRole(
            String fullName,
            String rawEmail,
            String password,
            String phone,
            String address,
            String pinCode,
            Role assignedRole) {

        String email = normalizeEmail(rawEmail);

        validatePasswordLength(password);

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email is already registered");
        }

        User user = new User();

        user.setFullName(fullName.trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setPhone(phone.trim());
        user.setAddress(
                address == null || address.isBlank()
                        ? null
                        : address.trim()
        );
        user.setPinCode(
                pinCode == null || pinCode.isBlank()
                        ? null
                        : pinCode.trim()
        );

        user.setRole(assignedRole);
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

        return authenticationManager.authenticate(authenticationToken);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        if (request == null) {
            throw new BadRequestException("Password change request is required");
        }
        User user = userRepository
                .findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccessDeniedException("User account is suspended");
        }

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }

        validatePasswordLength(request.newPassword());
        if (request.newPassword().length() < 8) {
            throw new BadRequestException("New password must be at least 8 characters");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password");
        }

        LocalDateTime nowUtc = LocalDateTime.ofInstant(
                Instant.now().truncatedTo(ChronoUnit.MICROS),
                ZoneOffset.UTC
        );
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordUpdatedAt(PasswordResetService.nextStrictTimestampAfter(user.getPasswordUpdatedAt(), nowUtc));
        userRepository.saveAndFlush(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {

        User user = userRepository
                .findByEmail(normalizeEmail(email))
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccessDeniedException("User account is suspended");
        }

        return mapToUserResponse(user);
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getAddress(),
                user.getPinCode(),
                user.getRole(),
                user.getActive()
        );
    }

    private UserResponse mapToUserResponse(User user) {
        return toUserResponse(user);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordLength(String password) {

        if (password == null || password.isBlank()) {
            throw new BadRequestException("Password is required");
        }

        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > 72) {
            throw new BadRequestException(
                    "Password must not exceed 72 UTF-8 bytes");
        }
    }
}
