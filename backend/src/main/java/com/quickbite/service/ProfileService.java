package com.quickbite.service;

import com.quickbite.dto.user.UpdateProfileRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Service for customer profile and default delivery address management.
 */
@Service
@Transactional(readOnly = true)
public class ProfileService {

    private static final Pattern PIN_CODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");

    private final UserRepository userRepository;

    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse getCustomerProfile(String email) {
        User customer = findActiveCustomer(email);
        return AuthService.toUserResponse(customer);
    }

    @Transactional
    public UserResponse updateCustomerProfile(String email, UpdateProfileRequest request) {
        if (request == null) {
            throw new BadRequestException("Profile details are required");
        }

        User customer = findActiveCustomer(email);

        String cleanName = request.fullName() == null ? "" : request.fullName().strip();
        String cleanPhone = request.phone() == null ? "" : request.phone().strip();
        String cleanAddress = (request.address() == null || request.address().isBlank())
                ? null
                : request.address().strip();
        String cleanPin = (request.pinCode() == null || request.pinCode().isBlank())
                ? null
                : request.pinCode().strip();

        if (cleanPin != null && !PIN_CODE_PATTERN.matcher(cleanPin).matches()) {
            throw new BadRequestException("Enter a valid 6-digit Indian PIN code");
        }

        customer.setFullName(cleanName);
        customer.setPhone(cleanPhone);
        customer.setAddress(cleanAddress);
        customer.setPinCode(cleanPin);

        return AuthService.toUserResponse(userRepository.saveAndFlush(customer));
    }

    private User findActiveCustomer(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }
}
