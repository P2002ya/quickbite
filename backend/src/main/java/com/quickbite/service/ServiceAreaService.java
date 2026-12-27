package com.quickbite.service;

import com.quickbite.dto.restaurant.ServiceAreaRequest;
import com.quickbite.dto.restaurant.ServiceAreaResponse;
import com.quickbite.dto.restaurant.ServiceabilityResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Service for restaurant delivery PIN-code service areas and serviceability checks.
 */
@Service
@Transactional(readOnly = true)
public class ServiceAreaService {

    private static final Pattern PIN_CODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");

    private final RestaurantServiceAreaRepository serviceAreaRepository;
    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;

    public ServiceAreaService(
            RestaurantServiceAreaRepository serviceAreaRepository,
            RestaurantRepository restaurantRepository,
            UserRepository userRepository) {

        this.serviceAreaRepository = serviceAreaRepository;
        this.restaurantRepository = restaurantRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // PUBLIC: SERVICE AREAS & PIN CHECK
    // --------------------------------------------------

    public List<ServiceAreaResponse> getPublicServiceAreas(Long restaurantId) {
        Restaurant restaurant = findPublicRestaurant(restaurantId);
        return serviceAreaRepository
                .findByRestaurant_IdAndActiveTrueOrderByPinCodeAsc(restaurant.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ServiceabilityResponse checkServiceability(Long restaurantId, String rawPinCode) {
        Restaurant restaurant = findPublicRestaurant(restaurantId);
        String cleanPin = validatePinCode(rawPinCode);

        Optional<RestaurantServiceArea> match =
                findActiveServiceArea(restaurant.getId(), cleanPin);

        return new ServiceabilityResponse(
                restaurant.getId(),
                cleanPin,
                match.isPresent(),
                match.map(RestaurantServiceArea::getAreaName).orElse(null)
        );
    }

    public Optional<RestaurantServiceArea> findActiveServiceArea(Long restaurantId, String validPinCode) {
        if (restaurantId == null || validPinCode == null || !PIN_CODE_PATTERN.matcher(validPinCode).matches()) {
            return Optional.empty();
        }
        return serviceAreaRepository.findByRestaurant_IdAndPinCodeAndActiveTrue(restaurantId, validPinCode);
    }

    public boolean isValidPinCodeFormat(String rawPinCode) {
        return rawPinCode != null && PIN_CODE_PATTERN.matcher(rawPinCode.strip()).matches();
    }

    // --------------------------------------------------
    // OWNER: ISOLATED SERVICE AREA MANAGEMENT
    // --------------------------------------------------

    public List<ServiceAreaResponse> getOwnerServiceAreas(String ownerEmail) {
        User owner = findActiveOwner(ownerEmail);
        Restaurant restaurant = findOwnedRestaurant(owner);

        return serviceAreaRepository
                .findByRestaurant_IdOrderByPinCodeAsc(restaurant.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ServiceAreaResponse addOwnerServiceArea(
            String ownerEmail,
            ServiceAreaRequest request) {

        User owner = findActiveOwner(ownerEmail);
        Restaurant restaurant = findOwnedRestaurant(owner);

        if (!Boolean.TRUE.equals(restaurant.getActive())) {
            throw new BadRequestException("Suspended restaurants cannot modify service areas");
        }

        return addServiceAreaForRestaurant(restaurant, request);
    }

    @Transactional
    public ServiceAreaResponse updateOwnerServiceAreaStatus(
            String ownerEmail,
            Long areaId,
            Boolean active) {

        if (active == null) {
            throw new BadRequestException("Active status is required");
        }

        User owner = findActiveOwner(ownerEmail);
        RestaurantServiceArea area = findServiceArea(areaId);
        verifyServiceAreaOwnership(area, owner);

        if (!Boolean.TRUE.equals(area.getRestaurant().getActive())) {
            throw new BadRequestException("Suspended restaurants cannot modify service areas");
        }

        area.setActive(active);
        return toResponse(serviceAreaRepository.saveAndFlush(area));
    }

    @Transactional
    public void deleteOwnerServiceArea(String ownerEmail, Long areaId) {
        User owner = findActiveOwner(ownerEmail);
        RestaurantServiceArea area = findServiceArea(areaId);
        verifyServiceAreaOwnership(area, owner);

        if (!Boolean.TRUE.equals(area.getRestaurant().getActive())) {
            throw new BadRequestException("Suspended restaurants cannot remove service areas");
        }

        serviceAreaRepository.delete(area);
        serviceAreaRepository.flush();
    }

    // --------------------------------------------------
    // ADMIN: SERVICE AREA MANAGEMENT
    // --------------------------------------------------

    public List<ServiceAreaResponse> getServiceAreasForAdmin(Long restaurantId) {
        Restaurant restaurant = findRestaurant(restaurantId);
        return serviceAreaRepository
                .findByRestaurant_IdOrderByPinCodeAsc(restaurant.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ServiceAreaResponse addServiceAreaForAdmin(
            Long restaurantId,
            ServiceAreaRequest request) {

        Restaurant restaurant = findRestaurant(restaurantId);
        return addServiceAreaForRestaurant(restaurant, request);
    }

    @Transactional
    public ServiceAreaResponse updateServiceAreaStatusForAdmin(Long areaId, Boolean active) {
        if (active == null) {
            throw new BadRequestException("Active status is required");
        }
        RestaurantServiceArea area = findServiceArea(areaId);
        area.setActive(active);
        return toResponse(serviceAreaRepository.saveAndFlush(area));
    }

    // --------------------------------------------------
    // PRIVATE HELPERS
    // --------------------------------------------------

    private ServiceAreaResponse addServiceAreaForRestaurant(
            Restaurant restaurant,
            ServiceAreaRequest request) {

        if (request == null) {
            throw new BadRequestException("Service area details are required");
        }

        String cleanPin = validatePinCode(request.pinCode());
        String cleanArea = (request.areaName() == null || request.areaName().isBlank())
                ? null
                : request.areaName().strip();

        if (cleanArea != null && cleanArea.length() > 100) {
            throw new BadRequestException("Area name must not exceed 100 characters");
        }

        if (serviceAreaRepository
                .findByRestaurant_IdAndPinCode(restaurant.getId(), cleanPin)
                .isPresent()) {
            throw new BadRequestException("PIN code " + cleanPin + " is already added for this restaurant");
        }

        RestaurantServiceArea area = new RestaurantServiceArea(restaurant, cleanPin, cleanArea);
        return toResponse(serviceAreaRepository.saveAndFlush(area));
    }

    private String validatePinCode(String rawPinCode) {
        if (rawPinCode == null || rawPinCode.isBlank()) {
            throw new BadRequestException("PIN code is required");
        }
        String cleanPin = rawPinCode.strip();
        if (!PIN_CODE_PATTERN.matcher(cleanPin).matches()) {
            throw new BadRequestException("Enter a valid 6-digit Indian PIN code");
        }
        return cleanPin;
    }

    private Restaurant findPublicRestaurant(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Restaurant ID must be a positive number");
        }
        return restaurantRepository
                .findByIdAndActiveTrueAndApprovalStatus(id, ApprovalStatus.APPROVED)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Restaurant not found with ID: " + id));
    }

    private Restaurant findRestaurant(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Restaurant ID must be a positive number");
        }
        return restaurantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Restaurant not found with ID: " + id));
    }

    private User findActiveOwner(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.RESTAURANT_OWNER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private Restaurant findOwnedRestaurant(User owner) {
        return restaurantRepository.findByOwner_Id(owner.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("No restaurant registered for this owner"));
    }

    private RestaurantServiceArea findServiceArea(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Service area ID must be a positive number");
        }
        return serviceAreaRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Service area not found with ID: " + id));
    }

    private void verifyServiceAreaOwnership(RestaurantServiceArea area, User owner) {
        Restaurant restaurant = area.getRestaurant();
        if (restaurant.getOwner() == null || !restaurant.getOwner().getId().equals(owner.getId())) {
            throw new AccessDeniedException("You do not have permission to manage this service area");
        }
    }

    private ServiceAreaResponse toResponse(RestaurantServiceArea area) {
        return new ServiceAreaResponse(
                area.getId(),
                area.getRestaurant().getId(),
                area.getPinCode(),
                area.getAreaName(),
                area.getActive(),
                area.getCreatedAt(),
                area.getUpdatedAt()
        );
    }
}
