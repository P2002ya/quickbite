
package com.quickbite.repository;

import com.quickbite.entity.Restaurant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository for QuickBite restaurants.
 *
 * Handles database queries only.
 * Business rules belong in RestaurantService.
 */
public interface RestaurantRepository
        extends JpaRepository<Restaurant, Long> {

    // Existing Phase 3 methods — preserved

    List<Restaurant> findByOpenTrue();

    List<Restaurant> findByCityIgnoreCase(String city);

    List<Restaurant> findByCuisineTypeIgnoreCase(String cuisineType);

    List<Restaurant> findByNameContainingIgnoreCase(String name);

    List<Restaurant> findByOpenTrueOrderByRatingDesc();


    /**
     * Search open restaurants using optional filters.
     *
     * A null filter means that filter is not applied.
     *
     * Name: partial, case-insensitive match.
     * City: exact, case-insensitive match.
     * Cuisine: exact, case-insensitive match.
     *
     * Closed restaurants are excluded.
     */
    @Query("""
        SELECT r
        FROM Restaurant r
        WHERE r.open = true

          AND (
              :name IS NULL
              OR LOCATE(LOWER(:name), LOWER(r.name)) > 0
          )

          AND (
              :city IS NULL
              OR LOWER(r.city) = LOWER(:city)
          )

          AND (
              :cuisineType IS NULL
              OR LOWER(r.cuisineType) = LOWER(:cuisineType)
          )

        ORDER BY r.rating DESC, r.name ASC
        """)
    List<Restaurant> searchOpenRestaurants(

            @Param("name") String name,

            @Param("city") String city,

            @Param("cuisineType") String cuisineType
    );
}
