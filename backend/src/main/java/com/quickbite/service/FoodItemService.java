package com.quickbite.service;

import com.quickbite.dto.food.FoodItemAvailabilityRequest;
import com.quickbite.dto.food.FoodItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Service for restaurant menu management, public menus, and Smart Meal Finder search.
 */
@Service
@Transactional(readOnly = true)
public class FoodItemService {

    private static final Pattern PIN_CODE_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");

    private final FoodItemRepository foodItemRepository;
    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public FoodItemService(
            FoodItemRepository foodItemRepository,
            RestaurantRepository restaurantRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {

        this.foodItemRepository = foodItemRepository;
        this.restaurantRepository = restaurantRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // --------------------------------------------------
    // PUBLIC: MENU & SMART MEAL FINDER SEARCH
    // --------------------------------------------------

    public List<FoodItemResponse> getPublicRestaurantMenu(
            Long restaurantId,
            Long categoryId,
            Boolean vegetarian,
            BigDecimal maxPrice,
            String search,
            boolean includeUnavailable) {

        if (restaurantId == null || restaurantId <= 0) {
            throw new BadRequestException("Restaurant ID must be a positive number");
        }

        validatePriceFilter(null, maxPrice);

        // Verify restaurant is publicly visible (approved & active)
        restaurantRepository
                .findByIdAndActiveTrueAndApprovalStatus(restaurantId, ApprovalStatus.APPROVED)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Restaurant not found with ID: " + restaurantId));

        return foodItemRepository
                .findPublicRestaurantMenu(
                        restaurantId,
                        !includeUnavailable,
                        categoryId,
                        vegetarian,
                        maxPrice,
                        normalizeFilter(search)
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<FoodItemResponse> searchSmartMeals(
            String query,
            Long categoryId,
            Boolean vegetarian,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String pinCode) {

        validatePriceFilter(minPrice, maxPrice);

        String cleanPin = normalizeFilter(pinCode);
        if (cleanPin != null && !PIN_CODE_PATTERN.matcher(cleanPin).matches()) {
            throw new BadRequestException("Enter a valid 6-digit Indian PIN code");
        }

        return foodItemRepository
                .searchSmartMeals(
                        normalizeFilter(query),
                        categoryId,
                        vegetarian,
                        minPrice,
                        maxPrice,
                        cleanPin
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public FoodItemResponse getPublicFoodItemById(Long id) {
        FoodItem item = findFoodItem(id);
        Restaurant restaurant = item.getRestaurant();

        if (!Boolean.TRUE.equals(restaurant.getActive())
                || restaurant.getApprovalStatus() != ApprovalStatus.APPROVED
                || !Boolean.TRUE.equals(item.getCategory().getActive())) {
            throw new ResourceNotFoundException("Food item not found with ID: " + id);
        }

        return toResponse(item);
    }

    // --------------------------------------------------
    // RESTAURANT OWNER: ISOLATED MENU MANAGEMENT
    // --------------------------------------------------

    public List<FoodItemResponse> getOwnerMenu(String ownerEmail) {
        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findOwnedRestaurant(owner);

        return foodItemRepository.findByRestaurant_IdOrderByNameAsc(restaurant.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FoodItemResponse createOwnerFoodItem(String ownerEmail, FoodItemRequest request) {
        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        Restaurant restaurant = findOwnedRestaurant(owner);

        if (!Boolean.TRUE.equals(restaurant.getActive())) {
            throw new BadRequestException(
                    "Suspended restaurants cannot add menu items");
        }

        return createFoodItemForRestaurant(restaurant, request);
    }

    @Transactional
    public FoodItemResponse updateOwnerFoodItem(
            String ownerEmail,
            Long foodItemId,
            FoodItemRequest request) {

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        FoodItem item = findFoodItem(foodItemId);
        verifyFoodItemOwnership(item, owner);

        if (!Boolean.TRUE.equals(item.getRestaurant().getActive())) {
            throw new BadRequestException(
                    "Suspended restaurants cannot update menu items");
        }

        return applyAndSaveFoodItem(item, request);
    }

    @Transactional
    public FoodItemResponse updateOwnerFoodItemAvailability(
            String ownerEmail,
            Long foodItemId,
            FoodItemAvailabilityRequest request) {

        if (request == null || request.available() == null) {
            throw new BadRequestException("Availability status is required");
        }

        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        FoodItem item = findFoodItem(foodItemId);
        verifyFoodItemOwnership(item, owner);

        if (!Boolean.TRUE.equals(item.getRestaurant().getActive())) {
            throw new BadRequestException(
                    "Suspended restaurants cannot modify menu availability");
        }

        item.setAvailable(request.available());
        return toResponse(foodItemRepository.saveAndFlush(item));
    }

    @Transactional
    public void deleteOwnerFoodItem(String ownerEmail, Long foodItemId) {
        User owner = findActiveUser(ownerEmail, Role.RESTAURANT_OWNER);
        FoodItem item = findFoodItem(foodItemId);
        verifyFoodItemOwnership(item, owner);

        if (!Boolean.TRUE.equals(item.getRestaurant().getActive())) {
            throw new BadRequestException(
                    "Suspended restaurants cannot delete menu items");
        }

        try {
            foodItemRepository.delete(item);
            foodItemRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException(
                    "Food item cannot be deleted because it is referenced by existing orders; mark it unavailable instead");
        }
    }

    // --------------------------------------------------
    // ADMIN: MENU MANAGEMENT (E.G. PLATFORM RESTAURANTS)
    // --------------------------------------------------

    public List<FoodItemResponse> getRestaurantMenuForAdmin(Long restaurantId) {
        Restaurant restaurant = findRestaurant(restaurantId);
        return foodItemRepository.findByRestaurant_IdOrderByNameAsc(restaurant.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FoodItemResponse createFoodItemForAdmin(Long restaurantId, FoodItemRequest request) {
        Restaurant restaurant = findRestaurant(restaurantId);
        return createFoodItemForRestaurant(restaurant, request);
    }

    @Transactional
    public FoodItemResponse updateFoodItemForAdmin(Long foodItemId, FoodItemRequest request) {
        FoodItem item = findFoodItem(foodItemId);
        return applyAndSaveFoodItem(item, request);
    }

    @Transactional
    public FoodItemResponse updateFoodItemAvailabilityForAdmin(
            Long foodItemId,
            FoodItemAvailabilityRequest request) {

        if (request == null || request.available() == null) {
            throw new BadRequestException("Availability status is required");
        }

        FoodItem item = findFoodItem(foodItemId);
        item.setAvailable(request.available());
        return toResponse(foodItemRepository.saveAndFlush(item));
    }

    // --------------------------------------------------
    // PRIVATE HELPERS
    // --------------------------------------------------

    private FoodItemResponse createFoodItemForRestaurant(
            Restaurant restaurant,
            FoodItemRequest request) {

        validateFoodItemRequest(request);
        Category category = findActiveCategory(request.categoryId());

        FoodItem item = new FoodItem();
        item.setRestaurant(restaurant);
        item.setCategory(category);
        item.setName(request.name().strip());
        item.setDescription(normalizeOptional(request.description()));
        item.setPrice(request.price());
        item.setVegetarian(Boolean.TRUE.equals(request.vegetarian()));
        item.setAvailable(request.available() == null ? Boolean.TRUE : request.available());
        item.setImageUrl(normalizeOptional(request.imageUrl()));

        return toResponse(foodItemRepository.saveAndFlush(item));
    }

    private FoodItemResponse applyAndSaveFoodItem(FoodItem item, FoodItemRequest request) {
        validateFoodItemRequest(request);
        Category category = findActiveCategory(request.categoryId());

        item.setCategory(category);
        item.setName(request.name().strip());
        item.setDescription(normalizeOptional(request.description()));
        item.setPrice(request.price());
        item.setVegetarian(Boolean.TRUE.equals(request.vegetarian()));
        if (request.available() != null) {
            item.setAvailable(request.available());
        }
        item.setImageUrl(normalizeOptional(request.imageUrl()));

        return toResponse(foodItemRepository.saveAndFlush(item));
    }

    private void validateFoodItemRequest(FoodItemRequest request) {
        if (request == null) {
            throw new BadRequestException("Food item details are required");
        }
        if (request.categoryId() == null || request.categoryId() <= 0) {
            throw new BadRequestException("Valid category is required");
        }
        if (request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("Food item name is required");
        }
        if (request.name().strip().length() > 150) {
            throw new BadRequestException("Food item name must not exceed 150 characters");
        }
        if (request.description() != null && request.description().strip().length() > 1000) {
            throw new BadRequestException("Description must not exceed 1000 characters");
        }
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Price must be 0.00 or greater");
        }
        if (request.vegetarian() == null) {
            throw new BadRequestException("Vegetarian indicator is required");
        }
        if (request.imageUrl() != null && request.imageUrl().strip().length() > 500) {
            throw new BadRequestException("Image URL must not exceed 500 characters");
        }
    }

    private void validatePriceFilter(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Minimum price must be 0.00 or greater");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Maximum price must be 0.00 or greater");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("Minimum price cannot exceed maximum price");
        }
    }

    private User findActiveUser(String email, Role expectedRole) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != expectedRole) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private Restaurant findOwnedRestaurant(User owner) {
        return restaurantRepository.findByOwner_Id(owner.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("No restaurant registered for this owner"));
    }

    private void verifyFoodItemOwnership(FoodItem item, User owner) {
        Restaurant restaurant = item.getRestaurant();
        if (restaurant.getOwner() == null || !restaurant.getOwner().getId().equals(owner.getId())) {
            throw new AccessDeniedException("You do not have permission to manage this food item");
        }
    }

    private Restaurant findRestaurant(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Restaurant ID must be a positive number");
        }
        return restaurantRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Restaurant not found with ID: " + id));
    }

    private Category findActiveCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found with ID: " + id));
        if (!Boolean.TRUE.equals(category.getActive())) {
            throw new BadRequestException("Selected category is inactive");
        }
        return category;
    }

    private FoodItem findFoodItem(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Food item ID must be a positive number");
        }
        return foodItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Food item not found with ID: " + id));
    }

    private String normalizeFilter(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
    }

    private FoodItemResponse toResponse(FoodItem item) {
        Restaurant restaurant = item.getRestaurant();
        Category category = item.getCategory();

        return new FoodItemResponse(
                item.getId(),
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getOpen(),
                restaurant.getCity(),
                restaurant.getDeliveryFee(),
                category.getId(),
                category.getName(),
                item.getName(),
                item.getDescription(),
                item.getPrice(),
                item.getAvailable(),
                item.getVegetarian(),
                item.getImageUrl(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
