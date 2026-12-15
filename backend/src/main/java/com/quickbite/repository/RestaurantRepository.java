package com.quickbite.repository;

import com.quickbite.entity.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository for QuickBite restaurants.
 */
public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    List<Restaurant> findByOpenTrue();

    List<Restaurant> findByCityIgnoreCase(String city);

    List<Restaurant> findByCuisineTypeIgnoreCase(String cuisineType);

    List<Restaurant> findByNameContainingIgnoreCase(String name);

    List<Restaurant> findByOpenTrueOrderByRatingDesc();
}
