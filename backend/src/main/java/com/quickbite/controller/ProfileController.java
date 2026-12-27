package com.quickbite.controller;

import com.quickbite.dto.user.ChangePasswordRequest;
import com.quickbite.dto.user.SaveAddressRequest;
import com.quickbite.dto.user.SavedAddressResponse;
import com.quickbite.dto.user.UpdateAccountInfoRequest;
import com.quickbite.dto.user.UpdateProfileRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.AuthService;
import com.quickbite.service.ProfileService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CUSTOMER-only profile, saved delivery address CRUD, and password management endpoints.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;
    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;
    private final CsrfTokenRepository csrfTokenRepository;

    public ProfileController(
            ProfileService profileService,
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository) {
        this.profileService = profileService;
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
        this.csrfTokenRepository = csrfTokenRepository;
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

    @PatchMapping
    public ResponseEntity<ApiResponse<UserResponse>> updateAccountInfo(
            @Valid @RequestBody UpdateAccountInfoRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Account details updated successfully",
                        HttpStatus.OK.value(),
                        profileService.updateAccountInfo(authentication.getName(), request)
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
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            Authentication authentication) {

        authService.changePassword(authentication.getName(), request);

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

    @PostMapping("/addresses")
    public ResponseEntity<ApiResponse<SavedAddressResponse>> createAddress(
            @Valid @RequestBody SaveAddressRequest request,
            Authentication authentication) {

        SavedAddressResponse created =
                profileService.createAddress(authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Saved address added successfully",
                        HttpStatus.CREATED.value(),
                        created
                ));
    }

    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse<SavedAddressResponse>> updateAddress(
            @PathVariable Long addressId,
            @Valid @RequestBody SaveAddressRequest request,
            Authentication authentication) {

        SavedAddressResponse updated =
                profileService.updateAddress(authentication.getName(), addressId, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Saved address updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }

    @PatchMapping("/addresses/{addressId}/default")
    public ResponseEntity<ApiResponse<SavedAddressResponse>> setDefaultAddress(
            @PathVariable Long addressId,
            Authentication authentication) {

        SavedAddressResponse updated =
                profileService.setDefaultAddress(authentication.getName(), addressId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Default delivery address updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }

    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable Long addressId,
            Authentication authentication) {

        profileService.deleteAddress(authentication.getName(), addressId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Saved address deleted successfully",
                        HttpStatus.OK.value(),
                        null
                )
        );
    }
}
