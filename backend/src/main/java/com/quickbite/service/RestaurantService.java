package com.quickbite.service;

import com.quickbite.dto.restaurant.OwnerRestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantRejectionRequest;
import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.dto.restaurant.RestaurantSuspensionRequest;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class RestaurantService {

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+0-9()\\- ]{7,20}$");

    private static final Pattern PIN_CODE_PATTERN =
            Pattern.compile("^[1-9][0-9]{5}$");

    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;

    public RestaurantService(
            RestaurantRepository restaurantRepository,
            UserRepository userRepository) {

        this.restaurantRepository = restaurantRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // PUBLIC: GET ALL OPEN, ACTIVE, APPROVED RESTAURANTS
    // --------------------------------------------------

    public List<RestaurantResponse> getOpenRestaurants() {

        return restaurantRepository
                .findByOpenTrueAndActiveTrueAndApprovalStatusOrderByRatingDesc(
                        ApprovalStatus.APPROVED
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------
    // PUBLIC: SEARCH RESTAURANTS
    // --------------------------------------------------

    public List<RestaurantResponse> searchRestaurants(
            String name,
            String city,
            String cuisineType) {
        return searchRestaurants(name, city, cuisineType, null);
    }

    public List<RestaurantResponse> searchRestaurants(
            String name,
            String city,
            String cuisineType,
            String pinCode) {

        String cleanName = normalizeFilter(name);
        String cleanCity = normalizeFilter(city);
        String cleanCuisine = normalizeFilter(cuisineType);
        String cleanPin = normalizeFilter(pinCode);

        if (cleanPin != null && !PIN_CODE_PATTERN.matcher(cleanPin).matches()) {
            throw new BadRequestException("Enter a valid 6-digit Indian PIN code");
        }

        List<Restaurant> restaurants;

        if (cleanName == null
                && cleanCity == null
                && cleanCuisine == null
                && cleanPin == null) {

            restaurants = restaurantRepository
                    .findByOpenTrueAndActiveTrueAndApprovalStatusOrderByRatingDesc(
                            ApprovalStatus.APPROVED
                    );

        } else {

            restaurants = restaurantRepository
                    .searchOpenRestaurantsWithPinCode(
                            cleanName,
                            cleanCity,
                            cleanCuisine,
                            cleanPin
                    );
        }

        return restaurants.stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------
    // PUBLIC: GET APPROVED, ACTIVE RESTAURANT DETAILS
    // --------------------------------------------------

    public RestaurantResponse getPublicRestaurantById(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException(
                    "Restaurant ID must be a positive number"
            );
        }

        Restaurant restaurant = restaurantRepository
                .findByIdAndActiveTrueAndApprovalStatus(
                        id,
                        ApprovalStatus.APPROVED
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Restaurant not found with ID: " + id
                        )
                );

        return toResponse(restaurant);
    }

    // --------------------------------------------------
    // ADMIN / INTERNAL: GET RESTAURANT DETAILS BY ID
    // --------------------------------------------------

    public RestaurantResponse getRestaurantById(Long id) {

        Restaurant restaurant = findRestaurant(id);

        return toResponse(restaurant);
    }

    // --------------------------------------------------
    // ADMIN: GET ALL RESTAURANTS (OPTIONAL APPROVAL FILTER)
    // --------------------------------------------------

    public List<RestaurantResponse> getAllRestaurants() {
        return getAllRestaurants(null);
    }

    public List<RestaurantResponse> getAllRestaurants(ApprovalStatus approvalStatus) {

        List<Restaurant> restaurants = approvalStatus == null
                ? restaurantRepository.findAll(Sort.by("name"))
                : restaurantRepository.findByApprovalStatusOrderByCreatedAtDesc(approvalStatus);

        return restaurants.stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------
    // ADMIN: CREATE RESTAURANT
    // --------------------------------------------------

    @Transactional
    public RestaurantResponse createRestaurant(
            RestaurantRequest request) {

        validateRestaurantRequest(request);

        Restaurant restaurant = new Restaurant();

        applyRestaurantDetails(restaurant, request);

        restaurant.setApprovalStatus(ApprovalStatus.APPROVED);
        restaurant.setActive(true);
        restaurant.setOpen(true);

        Restaurant savedRestaurant =
                restaurantRepository.saveAndFlush(restaurant);

        return toResponse(savedRestaurant);
    }

    // --------------------------------------------------
    // ADMIN: UPDATE RESTAURANT
    // --------------------------------------------------

    @Transactional
    public RestaurantResponse updateRestaurant(
            Long id,
            RestaurantRequest request) {

        validateRestaurantRequest(request);

        Restaurant restaurant = findRestaurant(id);

        applyRestaurantDetails(restaurant, request);

        Restaurant savedRestaurant =
                restaurantRepository.saveAndFlush(restaurant);

        return toResponse(savedRestaurant);
    }

    // --------------------------------------------------
    // ADMIN: CHANGE OPEN / CLOSED STATUS
    // --------------------------------------------------

    @Transactional
    public RestaurantResponse updateRestaurantStatus(
            Long id,
            RestaurantStatusRequest request) {

        if (request == null || request.open() == null) {
            throw new BadRequestException(
                    "Restaurant opening status is required"
            );
        }

        Restaurant restaurant = findRestaurant(id);

        restaurant.setOpen(request.open());

        Restaurant savedRestaurant =
                restaurantRepository.saveAndFlush(restaurant);

        return toResponse(savedRestaurant);
    }

    // --------------------------------------------------
    // ADMIN: APPROVE / REJECT / SUSPEND RESTAURANT
    // --------------------------------------------------

    @Transactional
    public RestaurantResponse approveRestaurant(Long id, String adminEmail) {

        User admin = findActiveUser(adminEmail, Role.ADMIN);
        Restaurant restaurant = findRestaurant(id);

        restaurant.setApprovalStatus(ApprovalStatus.APPROVED);
        restaurant.setRejectionReason(null);
        restaurant.setReviewedBy(admin);
        restaurant.setReviewedAt(LocalDateTime.now());

        Restaurant savedRestaurant = restaurantRepository.saveAndFlush(restaurant);
        return toResponse(savedRestaurant);
    }

    @Transactional
    public RestaurantResponse rejectRestaurant(
            Long id,
            String adminEmail,
            RestaurantRejectionRequest request) {

        if (request == null || request.reason() == null || request.reason().isBlank()) {
            throw new BadRequestException("Rejection reason is required");
        }
        validateRequired(request.reason(), "Rejection reason", 500);

        User admin = findActiveUser(adminEmail, Role.ADMIN);
        Restaurant restaurant = findRestaurant(id);

        restaurant.setApprovalStatus(ApprovalStatus.REJECTED);
        restaurant.setRejectionReason(request.reason().strip());
        restaurant.setReviewedBy(admin);
        restaurant.setReviewedAt(LocalDateTime.now());
        restaurant.setOpen(false);

        Restaurant savedRestaurant = restaurantRepository.saveAndFlush(restaurant);
        return toResponse(savedRestaurant);
    }

    @Transactional
    public RestaurantResponse updateRestaurantSuspension(
            Long id,
            RestaurantSuspensionRequest request) {

        if (request == null || request.active() == null) {
            throw new BadRequestException("Restaurant active status is required");
        }
        validateOptional(request.reason(), "Suspension reason", 500);

        Restaurant restaurant = findRestaurant(id);
        restaurant.setActive(request.active());

        if (Boolean.FALSE.equals(request.active())) {
            restaurant.setOpen(false);
            restaurant.setSuspendedReason(normalizeOptional(request.reason()));
        } else {
            restaurant.setSuspendedReason(null);
        }

        Restaurant savedRestaurant = restaurantRepository.saveAndFlush(restaurant);
        return toResponse(savedRestaurant);
    }

    // --------------------------------------------------
    // RESTAURANT OWNER: ONBOARDING & ISOLATED MANAGEMENT
    // --------------------------------------------------

    public RestaurantResponse getOwnerRestaurant(String ownerEmail) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findOwnedRestaurantForUser(owner);

        return toResponse(restaurant);
    }

    public RestaurantResponse getOwnedRestaurantById(String ownerEmail, Long id) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findRestaurant(id);
        verifyOwnership(restaurant, owner);

        return toResponse(restaurant);
    }

    @Transactional
    public RestaurantResponse onboardOwnerRestaurant(
            String ownerEmail,
            OwnerRestaurantRequest request) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);

        if (restaurantRepository.existsByOwner_Id(owner.getId())) {
            throw new BadRequestException(
                    "You already have a registered restaurant"
            );
        }

        validateOwnerRestaurantRequest(request);

        Restaurant restaurant = new Restaurant();
        restaurant.setOwner(owner);
        applyOwnerRestaurantDetails(restaurant, request);

        restaurant.setApprovalStatus(ApprovalStatus.PENDING);
        restaurant.setActive(true);
        restaurant.setOpen(true);

        Restaurant savedRestaurant = restaurantRepository.saveAndFlush(restaurant);
        return toResponse(savedRestaurant);
    }

    @Transactional
    public RestaurantResponse updateMyRestaurant(
            String ownerEmail,
            OwnerRestaurantRequest request) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findOwnedRestaurantForUser(owner);

        return performOwnerUpdate(restaurant, request);
    }

    @Transactional
    public RestaurantResponse updateOwnedRestaurant(
            String ownerEmail,
            Long id,
            OwnerRestaurantRequest request) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findRestaurant(id);
        verifyOwnership(restaurant, owner);

        return performOwnerUpdate(restaurant, request);
    }

    @Transactional
    public RestaurantResponse updateMyRestaurantStatus(
            String ownerEmail,
            RestaurantStatusRequest request) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findOwnedRestaurantForUser(owner);

        return performOwnerStatusUpdate(restaurant, request);
    }

    @Transactional
    public RestaurantResponse updateOwnedRestaurantStatus(
            String ownerEmail,
            Long id,
            RestaurantStatusRequest request) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findRestaurant(id);
        verifyOwnership(restaurant, owner);

        return performOwnerStatusUpdate(restaurant, request);
    }

    private RestaurantResponse performOwnerUpdate(
            Restaurant restaurant,
            OwnerRestaurantRequest request) {

        validateOwnerRestaurantRequest(request);

        if (!Boolean.TRUE.equals(restaurant.getActive())) {
            throw new BadRequestException(
                    "Suspended restaurants cannot be updated until reactivated by an administrator"
            );
        }

        applyOwnerRestaurantDetails(restaurant, request);

        if (restaurant.getApprovalStatus() == ApprovalStatus.REJECTED) {
            restaurant.setApprovalStatus(ApprovalStatus.PENDING);
            restaurant.setRejectionReason(null);
            restaurant.setReviewedBy(null);
            restaurant.setReviewedAt(null);
        }

        Restaurant savedRestaurant = restaurantRepository.saveAndFlush(restaurant);
        return toResponse(savedRestaurant);
    }

    private RestaurantResponse performOwnerStatusUpdate(
            Restaurant restaurant,
            RestaurantStatusRequest request) {

        if (request == null || request.open() == null) {
            throw new BadRequestException("Restaurant opening status is required");
        }

        if (!Boolean.TRUE.equals(restaurant.getActive())) {
            throw new BadRequestException(
                    "Suspended restaurants cannot change open status"
            );
        }

        if (restaurant.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BadRequestException(
                    "Restaurant must be approved before changing open status"
            );
        }

        restaurant.setOpen(request.open());
        Restaurant savedRestaurant = restaurantRepository.saveAndFlush(restaurant);
        return toResponse(savedRestaurant);
    }

    // --------------------------------------------------
    // PRIVATE: LOOKUPS & OWNERSHIP
    // --------------------------------------------------

    private User findActiveUser(String email, Role expectedRole) {

        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }

        User user = userRepository
                .findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccessDeniedException("User account is suspended");
        }

        if (user.getRole() != expectedRole) {
            throw new AccessDeniedException("Access denied");
        }

        return user;
    }

    private Restaurant findOwnedRestaurantForUser(User owner) {
        return restaurantRepository.findByOwner_Id(owner.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "No restaurant registered for this owner"
                        )
                );
    }

    private void verifyOwnership(Restaurant restaurant, User owner) {
        if (restaurant.getOwner() == null
                || !restaurant.getOwner().getId().equals(owner.getId())) {
            throw new AccessDeniedException(
                    "You do not have permission to manage this restaurant"
            );
        }
    }

    private Restaurant findRestaurant(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException(
                    "Restaurant ID must be a positive number"
            );
        }

        return restaurantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Restaurant not found with ID: " + id
                        )
                );
    }

    // --------------------------------------------------
    // PRIVATE: APPLY DETAILS & VALIDATION
    // --------------------------------------------------

    private void applyRestaurantDetails(
            Restaurant restaurant,
            RestaurantRequest request) {

        restaurant.setName(request.name().strip());
        restaurant.setDescription(normalizeOptional(request.description()));
        restaurant.setCuisineType(request.cuisineType().strip());
        restaurant.setAddress(request.address().strip());
        restaurant.setCity(request.city().strip());
        restaurant.setPhone(request.phone().strip());
    }

    private void applyOwnerRestaurantDetails(
            Restaurant restaurant,
            OwnerRestaurantRequest request) {

        restaurant.setName(request.name().strip());
        restaurant.setDescription(normalizeOptional(request.description()));
        restaurant.setCuisineType(request.cuisineType().strip());
        restaurant.setAddress(request.address().strip());
        restaurant.setCity(request.city().strip());
        restaurant.setPinCode(request.pinCode().strip());
        restaurant.setPhone(request.phone().strip());
        restaurant.setDeliveryFee(request.deliveryFee());
    }

    private void validateRestaurantRequest(
            RestaurantRequest request) {

        if (request == null) {
            throw new BadRequestException(
                    "Restaurant details are required"
            );
        }

        validateCommonRestaurantFields(
                request.name(),
                request.description(),
                request.cuisineType(),
                request.address(),
                request.city(),
                request.phone()
        );
    }

    private void validateOwnerRestaurantRequest(
            OwnerRestaurantRequest request) {

        if (request == null) {
            throw new BadRequestException(
                    "Restaurant details are required"
            );
        }

        validateCommonRestaurantFields(
                request.name(),
                request.description(),
                request.cuisineType(),
                request.address(),
                request.city(),
                request.phone()
        );

        validateRequired(request.pinCode(), "PIN code", 10);

        if (!PIN_CODE_PATTERN.matcher(request.pinCode().strip()).matches()) {
            throw new BadRequestException(
                    "Enter a valid 6-digit Indian PIN code"
            );
        }

        if (request.deliveryFee() == null
                || request.deliveryFee().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException(
                    "Delivery fee must be 0.00 or greater"
            );
        }
    }

    private void validateCommonRestaurantFields(
            String name,
            String description,
            String cuisineType,
            String address,
            String city,
            String phone) {

        validateRequired(name, "Restaurant name", 150);
        validateOptional(description, "Description", 1000);
        validateRequired(cuisineType, "Cuisine type", 100);
        validateRequired(address, "Address", 500);
        validateRequired(city, "City", 100);
        validateRequired(phone, "Phone number", 20);

        if (!PHONE_PATTERN.matcher(phone.strip()).matches()) {
            throw new BadRequestException(
                    "Enter a valid restaurant contact number"
            );
        }
    }

    private void validateRequired(
            String value,
            String field,
            int maxLength) {

        if (value == null || value.isBlank()) {
            throw new BadRequestException(field + " is required");
        }

        if (value.strip().length() > maxLength) {
            throw new BadRequestException(
                    field + " must not exceed " + maxLength + " characters"
            );
        }
    }

    private void validateOptional(
            String value,
            String field,
            int maxLength) {

        if (value != null && value.strip().length() > maxLength) {
            throw new BadRequestException(
                    field + " must not exceed " + maxLength + " characters"
            );
        }
    }

    private String normalizeFilter(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }

    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }

    // --------------------------------------------------
    // PRIVATE: ENTITY TO RESPONSE DTO
    // --------------------------------------------------

    private RestaurantResponse toResponse(Restaurant restaurant) {

        User owner = restaurant.getOwner();

        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getDescription(),
                restaurant.getCuisineType(),
                restaurant.getAddress(),
                restaurant.getCity(),
                restaurant.getPhone(),
                restaurant.getOpen(),
                restaurant.getRating(),
                restaurant.getCreatedAt(),
                restaurant.getUpdatedAt(),
                owner != null ? owner.getId() : null,
                owner != null ? owner.getFullName() : null,
                restaurant.getPinCode(),
                restaurant.getDeliveryFee(),
                restaurant.getApprovalStatus(),
                restaurant.getRejectionReason(),
                restaurant.getReviewedAt(),
                restaurant.getActive(),
                restaurant.getSuspendedReason(),
                restaurant.getBusyMode()
        );
    }
}
