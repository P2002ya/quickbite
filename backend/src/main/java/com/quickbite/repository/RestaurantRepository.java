package com.quickbite.repository;

import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Restaurant;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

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

    // FC-05 ownership, approval & active visibility queries

    Optional<Restaurant> findByOwner_Id(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Restaurant r WHERE r.owner.id = :ownerId")
    Optional<Restaurant> findByOwnerIdForUpdate(@Param("ownerId") Long ownerId);

    boolean existsByOwner_Id(Long ownerId);

    List<Restaurant> findByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus approvalStatus);

    List<Restaurant> findByOpenTrueAndActiveTrueAndApprovalStatusOrderByRatingDesc(ApprovalStatus approvalStatus);

    Optional<Restaurant> findByIdAndActiveTrueAndApprovalStatus(Long id, ApprovalStatus approvalStatus);

    /**
     * Search publicly eligible (open, active, and approved) restaurants using optional filters.
     *
     * A null filter means that filter is not applied.
     *
     * Name: partial, case-insensitive match.
     * City: exact, case-insensitive match.
     * Cuisine: exact, case-insensitive match.
     *
     * Closed, pending, rejected, and suspended restaurants are excluded.
     */
    @Query("""
        SELECT r
        FROM Restaurant r
        WHERE r.open = true
          AND r.active = true
          AND r.approvalStatus = com.quickbite.entity.ApprovalStatus.APPROVED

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

    /**
     * Search publicly eligible restaurants including optional PIN-code serviceability filter.
     */
    @Query("""
        SELECT r
        FROM Restaurant r
        WHERE r.open = true
          AND r.active = true
          AND r.approvalStatus = com.quickbite.entity.ApprovalStatus.APPROVED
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
          AND (
              :pinCode IS NULL
              OR EXISTS (
                  SELECT 1
                  FROM RestaurantServiceArea sa
                  WHERE sa.restaurant.id = r.id
                    AND sa.active = true
                    AND sa.pinCode = :pinCode
              )
          )
        ORDER BY r.rating DESC, r.name ASC
        """)
    List<Restaurant> searchOpenRestaurantsWithPinCode(
            @Param("name") String name,
            @Param("city") String city,
            @Param("cuisineType") String cuisineType,
            @Param("pinCode") String pinCode
    );
}
