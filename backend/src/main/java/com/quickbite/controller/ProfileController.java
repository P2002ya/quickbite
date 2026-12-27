package com.quickbite.controller;

import com.quickbite.dto.user.ChangePasswordRequest;
import com.quickbite.dto.user.SavedAddressResponse;
import com.quickbite.dto.user.UpdateProfileRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.AuthService;
import com.quickbite.service.ProfileService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CUSTOMER-only profile, default delivery address, and password management endpoints.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;
    private final AuthService authService;

    public ProfileController(ProfileService profileService, AuthService authService) {
        this.profileService = profileService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<UserResponse>> getProfile(Authentication authentication) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Profile retrieved successfully",
                        HttpStatus.OK.value(),
                        profileService.getCustomerProfile(authentication.getName())
                )
        );
    }

    @GetMapping("/addresses")
    public ResponseEntity<ApiResponse<List<SavedAddressResponse>>> getAddresses(Authentication authentication) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Saved addresses retrieved successfully",
                        HttpStatus.OK.value(),
                        profileService.getCustomerAddresses(authentication.getName())
                )
        );
    }

    @PutMapping
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Profile updated successfully",
                        HttpStatus.OK.value(),
                        profileService.updateCustomerProfile(authentication.getName(), request)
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
