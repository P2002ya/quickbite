
package com.quickbite.service;

import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.entity.Restaurant;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.RestaurantRepository;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class RestaurantService {

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+0-9()\\- ]{7,20}$");

    private final RestaurantRepository restaurantRepository;

    // Constructor injection
    public RestaurantService(
            RestaurantRepository restaurantRepository) {

        this.restaurantRepository = restaurantRepository;
    }

    // --------------------------------------------------
    // PUBLIC: GET ALL OPEN RESTAURANTS
    // --------------------------------------------------

    public List<RestaurantResponse> getOpenRestaurants() {

        return restaurantRepository
                .findByOpenTrueOrderByRatingDesc()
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

        String cleanName = normalizeFilter(name);
        String cleanCity = normalizeFilter(city);
        String cleanCuisine = normalizeFilter(cuisineType);

        List<Restaurant> restaurants;

        if (cleanName == null
                && cleanCity == null
                && cleanCuisine == null) {

            restaurants = restaurantRepository
                    .findByOpenTrueOrderByRatingDesc();

        } else {

            restaurants = restaurantRepository
                    .searchOpenRestaurants(
                            cleanName,
                            cleanCity,
                            cleanCuisine
                    );
        }

        return restaurants.stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------
    // PUBLIC: GET RESTAURANT DETAILS
    // --------------------------------------------------

    public RestaurantResponse getRestaurantById(Long id) {

        Restaurant restaurant = findRestaurant(id);

        return toResponse(restaurant);
    }

    // --------------------------------------------------
    // ADMIN: GET ALL RESTAURANTS
    // --------------------------------------------------

    public List<RestaurantResponse> getAllRestaurants() {

        return restaurantRepository
                .findAll(Sort.by("name"))
                .stream()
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
    // PRIVATE: FIND RESTAURANT
    // --------------------------------------------------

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
    // PRIVATE: APPLY DETAILS
    // --------------------------------------------------

    private void applyRestaurantDetails(
            Restaurant restaurant,
            RestaurantRequest request) {

        restaurant.setName(request.name().strip());

        restaurant.setDescription(
                normalizeOptional(request.description())
        );

        restaurant.setCuisineType(
                request.cuisineType().strip()
        );

        restaurant.setAddress(request.address().strip());

        restaurant.setCity(request.city().strip());

        restaurant.setPhone(request.phone().strip());
    }

    // --------------------------------------------------
    // PRIVATE: VALIDATION
    // --------------------------------------------------

    private void validateRestaurantRequest(
            RestaurantRequest request) {

        if (request == null) {
            throw new BadRequestException(
                    "Restaurant details are required"
            );
        }

        validateRequired(request.name(), "Restaurant name", 150);

        validateOptional(request.description(), "Description", 1000);

        validateRequired(request.cuisineType(), "Cuisine type", 100);

        validateRequired(request.address(), "Address", 500);

        validateRequired(request.city(), "City", 100);

        validateRequired(request.phone(), "Phone number", 20);

        if (!PHONE_PATTERN.matcher(request.phone().strip()).matches()) {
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
                restaurant.getUpdatedAt()
        );
    }
}
