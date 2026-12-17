package com.quickbite.service;

import com.quickbite.dto.user.UserResponse;
import com.quickbite.dto.user.UserStatusRequest;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.UserRepository;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Administrator user account governance (listing and suspension/reactivation).
 */
@Service
@Transactional(readOnly = true)
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll(Sort.by("id"))
                .stream()
                .map(AuthService::toUserResponse)
                .toList();
    }

    @Transactional
    public UserResponse updateUserStatus(
            Long userId,
            UserStatusRequest request,
            String currentAdminEmail) {

        if (userId == null || userId <= 0) {
            throw new BadRequestException("User ID must be a positive number");
        }

        if (request == null || request.active() == null) {
            throw new BadRequestException("Account active status is required");
        }

        User targetUser = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found with ID: " + userId));

        if (currentAdminEmail != null
                && targetUser.getEmail().equalsIgnoreCase(
                        currentAdminEmail.trim().toLowerCase(Locale.ROOT))
                && Boolean.FALSE.equals(request.active())) {
            throw new BadRequestException("You cannot suspend your own administrator account");
        }

        targetUser.setActive(request.active());
        User savedUser = userRepository.saveAndFlush(targetUser);

        return AuthService.toUserResponse(savedUser);
    }
}
