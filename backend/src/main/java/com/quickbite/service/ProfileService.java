package com.quickbite.service;

import com.quickbite.dto.user.SaveAddressRequest;
import com.quickbite.dto.user.SavedAddressResponse;
import com.quickbite.dto.user.UpdateAccountInfoRequest;
import com.quickbite.dto.user.UpdateProfileRequest;
import com.quickbite.dto.user.UserResponse;
import com.quickbite.entity.AddressLabel;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.CustomerAddressRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Authoritative service for customer profile identity, saved delivery addresses,
 * transactional default selection, and legacy users.address/pin_code compatibility.
 */
@Service
@Transactional(readOnly = true)
public class ProfileService {

    private static final Pattern PIN_CODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");

    private final UserRepository userRepository;
    private final CustomerAddressRepository customerAddressRepository;

    public ProfileService(
            UserRepository userRepository,
            CustomerAddressRepository customerAddressRepository) {
        this.userRepository = userRepository;
        this.customerAddressRepository = customerAddressRepository;
    }

    // --------------------------------------------------
    // CUSTOMER ACCOUNT PROFILE
    // --------------------------------------------------

    public UserResponse getCustomerProfile(String email) {
        User customer = findActiveCustomer(email);
        return AuthService.toUserResponse(customer);
    }

    @Transactional
    public UserResponse updateAccountInfo(String email, UpdateAccountInfoRequest request) {
        if (request == null) {
            throw new BadRequestException("Account details are required");
        }

        User customer = findActiveCustomerForUpdate(email);
        customer.setFullName(request.fullName().strip());
        customer.setPhone(request.phone().strip());
        return AuthService.toUserResponse(userRepository.saveAndFlush(customer));
    }

    @Transactional
    public UserResponse updateCustomerProfile(String email, UpdateProfileRequest request) {
        if (request == null) {
            throw new BadRequestException("Profile details are required");
        }

        User customer = findActiveCustomerForUpdate(email);
        Long customerId = customer.getId();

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

        if (cleanAddress != null) {
            boolean complete = cleanPin != null;
            Optional<CustomerAddress> existingDefault =
                    customerAddressRepository.findByUser_IdAndDefaultAddressTrue(customerId);

            if (existingDefault.isPresent()) {
                CustomerAddress def = existingDefault.get();
                def.setRecipientName(cleanName);
                def.setPhone(cleanPhone);
                def.setAddressLine(cleanAddress);
                def.setPinCode(cleanPin);
                def.setDeliveryComplete(complete);
                customerAddressRepository.saveAndFlush(def);
            } else {
                List<CustomerAddress> existingAll =
                        customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customerId);
                if (existingAll.size() == 1 && !Boolean.TRUE.equals(existingAll.get(0).getDeliveryComplete())) {
                    CustomerAddress legacyOnly = existingAll.get(0);
                    legacyOnly.setRecipientName(cleanName);
                    legacyOnly.setPhone(cleanPhone);
                    legacyOnly.setAddressLine(cleanAddress);
                    legacyOnly.setPinCode(cleanPin);
                    legacyOnly.setDeliveryComplete(complete);
                    if (complete) {
                        legacyOnly.setDefaultAddress(true);
                    }
                    customerAddressRepository.saveAndFlush(legacyOnly);
                } else {
                    CustomerAddress created = new CustomerAddress(
                            customer,
                            AddressLabel.HOME,
                            cleanName,
                            cleanPhone,
                            cleanAddress,
                            cleanPin,
                            complete
                    );
                    created.setDeliveryComplete(complete);
                    customerAddressRepository.saveAndFlush(created);
                }
            }
            User updated = syncLegacyUserAddressFields(customerId);
            return AuthService.toUserResponse(updated);
        }

        return AuthService.toUserResponse(userRepository.saveAndFlush(customer));
    }

    // --------------------------------------------------
    // SAVED ADDRESSES CRUD & ATOMIC DEFAULT MANAGEMENT
    // --------------------------------------------------

    public List<SavedAddressResponse> getCustomerAddresses(String email) {
        User customer = findActiveCustomer(email);
        return customerAddressRepository
                .findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customer.getId())
                .stream()
                .map(ProfileService::toSavedAddressResponse)
                .toList();
    }

    @Transactional
    public SavedAddressResponse createAddress(String email, SaveAddressRequest request) {
        if (request == null) {
            throw new BadRequestException("Address details are required");
        }

        User customer = findActiveCustomerForUpdate(email);
        Long customerId = customer.getId();

        String cleanPin = normalizeAndValidatePin(request.pinCode());
        List<CustomerAddress> existing =
                customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customerId);

        boolean hasUsableDefault = existing.stream()
                .anyMatch(a -> Boolean.TRUE.equals(a.getDefaultAddress())
                        && Boolean.TRUE.equals(a.getDeliveryComplete()));

        boolean makeDefault = Boolean.TRUE.equals(request.defaultAddress()) || !hasUsableDefault;

        if (makeDefault) {
            customerAddressRepository.clearDefaultForUser(customerId);
            customer = userRepository.findById(customerId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        }

        CustomerAddress created = new CustomerAddress(
                customer,
                request.label(),
                request.recipientName().strip(),
                request.phone().strip(),
                request.addressLine().strip(),
                cleanPin,
                makeDefault
        );
        created.setLandmark(normalizeOptional(request.landmark()));
        created.setCity(normalizeOptional(request.city()));
        created.setDeliveryComplete(true);

        CustomerAddress saved = customerAddressRepository.saveAndFlush(created);
        syncLegacyUserAddressFields(customerId);
        return toSavedAddressResponse(saved);
    }

    @Transactional
    public SavedAddressResponse updateAddress(
            String email,
            Long addressId,
            SaveAddressRequest request) {

        if (request == null) {
            throw new BadRequestException("Address details are required");
        }

        User customer = findActiveCustomerForUpdate(email);
        Long customerId = customer.getId();
        CustomerAddress address = findOwnedAddress(addressId, customerId);

        String cleanPin = normalizeAndValidatePin(request.pinCode());
        boolean wasDefault = Boolean.TRUE.equals(address.getDefaultAddress());

        List<CustomerAddress> allAddresses =
                customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customerId);
        boolean otherCompleteDefaultExists = allAddresses.stream()
                .anyMatch(a -> !a.getId().equals(addressId)
                        && Boolean.TRUE.equals(a.getDefaultAddress())
                        && Boolean.TRUE.equals(a.getDeliveryComplete()));

        boolean makeDefault;
        if (Boolean.TRUE.equals(request.defaultAddress())) {
            makeDefault = true;
        } else if (Boolean.FALSE.equals(request.defaultAddress())) {
            makeDefault = false;
        } else {
            makeDefault = wasDefault || !otherCompleteDefaultExists;
        }

        if (makeDefault && !wasDefault) {
            customerAddressRepository.clearDefaultForUser(customerId);
            address = findOwnedAddress(addressId, customerId);
        }

        address.setLabel(request.label());
        address.setRecipientName(request.recipientName().strip());
        address.setPhone(request.phone().strip());
        address.setAddressLine(request.addressLine().strip());
        address.setLandmark(normalizeOptional(request.landmark()));
        address.setCity(normalizeOptional(request.city()));
        address.setPinCode(cleanPin);
        address.setDeliveryComplete(true);
        address.setDefaultAddress(makeDefault);

        CustomerAddress saved = customerAddressRepository.saveAndFlush(address);

        if (wasDefault && !makeDefault) {
            promoteMostRecentCompleteDefaultIfMissing(customerId);
        }

        syncLegacyUserAddressFields(customerId);
        return toSavedAddressResponse(saved);
    }

    @Transactional
    public SavedAddressResponse setDefaultAddress(String email, Long addressId) {
        User customer = findActiveCustomerForUpdate(email);
        Long customerId = customer.getId();
        CustomerAddress address = findOwnedAddress(addressId, customerId);

        if (!Boolean.TRUE.equals(address.getDeliveryComplete())
                || address.getPinCode() == null
                || !PIN_CODE_PATTERN.matcher(address.getPinCode()).matches()) {
            throw new BadRequestException(
                    "Complete your address with a valid 6-digit PIN code before setting it as default");
        }

        if (!Boolean.TRUE.equals(address.getDefaultAddress())) {
            customerAddressRepository.clearDefaultForUser(customerId);
            address = findOwnedAddress(addressId, customerId);
            address.setDefaultAddress(true);
            address = customerAddressRepository.saveAndFlush(address);
        }

        syncLegacyUserAddressFields(customerId);
        return toSavedAddressResponse(address);
    }

    @Transactional
    public void deleteAddress(String email, Long addressId) {
        User customer = findActiveCustomerForUpdate(email);
        Long customerId = customer.getId();
        CustomerAddress address = findOwnedAddress(addressId, customerId);

        boolean wasDefault = Boolean.TRUE.equals(address.getDefaultAddress());
        customerAddressRepository.delete(address);
        customerAddressRepository.flush();

        if (wasDefault) {
            promoteMostRecentCompleteDefaultIfMissing(customerId);
        }

        syncLegacyUserAddressFields(customerId);
    }

    // --------------------------------------------------
    // HELPERS & AUTHORITATIVE LEGACY SYNC
    // --------------------------------------------------

    public static SavedAddressResponse toSavedAddressResponse(CustomerAddress address) {
        return new SavedAddressResponse(
                address.getId(),
                address.getLabel(),
                address.getRecipientName(),
                address.getPhone(),
                address.getAddressLine(),
                address.getLandmark(),
                address.getCity(),
                address.getPinCode(),
                Boolean.TRUE.equals(address.getDefaultAddress()),
                Boolean.TRUE.equals(address.getDeliveryComplete())
        );
    }

    private void promoteMostRecentCompleteDefaultIfMissing(Long customerId) {
        List<CustomerAddress> remaining =
                customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customerId);

        boolean hasDefault = remaining.stream()
                .anyMatch(a -> Boolean.TRUE.equals(a.getDefaultAddress()));
        if (hasDefault) {
            return;
        }

        // Only complete addresses can become a usable delivery default
        remaining.stream()
                .filter(a -> Boolean.TRUE.equals(a.getDeliveryComplete())
                        && a.getPinCode() != null
                        && PIN_CODE_PATTERN.matcher(a.getPinCode()).matches())
                .findFirst()
                .ifPresent(candidate -> {
                    candidate.setDefaultAddress(true);
                    customerAddressRepository.saveAndFlush(candidate);
                });
    }

    private User syncLegacyUserAddressFields(Long customerId) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Optional<CustomerAddress> currentDefault =
                customerAddressRepository.findByUser_IdAndDefaultAddressTrue(customerId);

        if (currentDefault.isPresent()) {
            CustomerAddress def = currentDefault.get();
            customer.setAddress(def.getAddressLine());
            customer.setPinCode(def.getPinCode());
        } else {
            List<CustomerAddress> allRemaining =
                    customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(customerId);
            if (allRemaining.isEmpty()) {
                customer.setAddress(null);
                customer.setPinCode(null);
            } else {
                CustomerAddress fallback = allRemaining.get(0);
                customer.setAddress(fallback.getAddressLine());
                customer.setPinCode(fallback.getPinCode());
            }
        }

        return userRepository.saveAndFlush(customer);
    }

    private CustomerAddress findOwnedAddress(Long addressId, Long customerId) {
        if (addressId == null || addressId <= 0) {
            throw new BadRequestException("Address ID must be a positive number");
        }
        CustomerAddress address = customerAddressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved address not found"));
        if (!address.getUser().getId().equals(customerId)) {
            throw new AccessDeniedException("Access denied");
        }
        return address;
    }

    private String normalizeAndValidatePin(String rawPin) {
        String cleanPin = rawPin == null ? "" : rawPin.strip();
        if (!PIN_CODE_PATTERN.matcher(cleanPin).matches()) {
            throw new BadRequestException("Enter a valid 6-digit Indian PIN code");
        }
        return cleanPin;
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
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

    private User findActiveCustomerForUpdate(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }
}
