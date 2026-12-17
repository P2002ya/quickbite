package com.quickbite.controller;

import com.quickbite.dto.user.UserResponse;
import com.quickbite.dto.user.UserStatusRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.AdminUserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ADMIN-only user account listing and suspension endpoints.
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {

        List<UserResponse> users = adminUserService.getAllUsers();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Users retrieved successfully",
                        HttpStatus.OK.value(),
                        users
                )
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusRequest request,
            Authentication authentication) {

        UserResponse user = adminUserService.updateUserStatus(
                id,
                request,
                authentication.getName()
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "User account status updated successfully",
                        HttpStatus.OK.value(),
                        user
                )
        );
    }
}
