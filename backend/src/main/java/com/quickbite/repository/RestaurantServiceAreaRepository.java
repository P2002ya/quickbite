package com.quickbite.repository;

import com.quickbite.entity.RestaurantServiceArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for restaurant delivery PIN-code service areas.
 */
public interface RestaurantServiceAreaRepository extends JpaRepository<RestaurantServiceArea, Long> {

    List<RestaurantServiceArea> findByRestaurant_IdOrderByPinCodeAsc(Long restaurantId);

    List<RestaurantServiceArea> findByRestaurant_IdAndActiveTrueOrderByPinCodeAsc(Long restaurantId);

    Optional<RestaurantServiceArea> findByRestaurant_IdAndPinCode(Long restaurantId, String pinCode);

    Optional<RestaurantServiceArea> findByRestaurant_IdAndPinCodeAndActiveTrue(Long restaurantId, String pinCode);

    boolean existsByRestaurant_IdAndPinCodeAndActiveTrue(Long restaurantId, String pinCode);
}
