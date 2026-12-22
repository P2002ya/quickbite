package com.quickbite.repository;

import com.quickbite.entity.FoodItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * Repository for QuickBite restaurant menu items.
 */
public interface FoodItemRepository extends JpaRepository<FoodItem, Long> {

    List<FoodItem> findByRestaurant_Id(Long restaurantId);

    List<FoodItem> findByRestaurant_IdAndAvailableTrue(Long restaurantId);

    List<FoodItem> findByCategory_IdAndAvailableTrue(Long categoryId);

    List<FoodItem> findByNameContainingIgnoreCaseAndAvailableTrue(String name);

    List<FoodItem> findByRestaurant_IdAndCategory_IdAndAvailableTrue(
            Long restaurantId, Long categoryId);

    List<FoodItem> findByRestaurant_IdAndVegetarianTrueAndAvailableTrue(
            Long restaurantId);

    List<FoodItem> findByRestaurant_IdOrderByNameAsc(Long restaurantId);

    boolean existsByRestaurant_IdAndNameIgnoreCase(Long restaurantId, String name);

    java.util.Optional<FoodItem> findByRestaurant_IdAndNameIgnoreCase(Long restaurantId, String name);

    /**
     * Public menu for an approved, active restaurant with optional filters.
     */
    @Query("""
        SELECT f
        FROM FoodItem f
        JOIN FETCH f.category c
        JOIN FETCH f.restaurant r
        WHERE r.id = :restaurantId
          AND r.active = true
          AND r.approvalStatus = com.quickbite.entity.ApprovalStatus.APPROVED
          AND c.active = true
          AND (:availableOnly = false OR f.available = true)
          AND (:categoryId IS NULL OR c.id = :categoryId)
          AND (:vegetarian IS NULL OR f.vegetarian = :vegetarian)
          AND (:maxPrice IS NULL OR f.price <= :maxPrice)
          AND (
              :search IS NULL
              OR LOCATE(LOWER(:search), LOWER(f.name)) > 0
              OR (f.description IS NOT NULL AND LOCATE(LOWER(:search), LOWER(f.description)) > 0)
          )
        ORDER BY c.name ASC, f.name ASC
        """)
    List<FoodItem> findPublicRestaurantMenu(
            @Param("restaurantId") Long restaurantId,
            @Param("availableOnly") boolean availableOnly,
            @Param("categoryId") Long categoryId,
            @Param("vegetarian") Boolean vegetarian,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("search") String search
    );

    /**
     * Global food search & Smart Meal Finder across open, active, approved restaurants.
     */
    @Query("""
        SELECT f
        FROM FoodItem f
        JOIN FETCH f.category c
        JOIN FETCH f.restaurant r
        WHERE r.open = true
          AND r.active = true
          AND r.approvalStatus = com.quickbite.entity.ApprovalStatus.APPROVED
          AND c.active = true
          AND f.available = true
          AND (
              :query IS NULL
              OR LOCATE(LOWER(:query), LOWER(f.name)) > 0
              OR (f.description IS NOT NULL AND LOCATE(LOWER(:query), LOWER(f.description)) > 0)
              OR LOCATE(LOWER(:query), LOWER(r.name)) > 0
              OR LOCATE(LOWER(:query), LOWER(c.name)) > 0
          )
          AND (:categoryId IS NULL OR c.id = :categoryId)
          AND (:vegetarian IS NULL OR f.vegetarian = :vegetarian)
          AND (:minPrice IS NULL OR f.price >= :minPrice)
          AND (:maxPrice IS NULL OR f.price <= :maxPrice)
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
        ORDER BY f.price ASC, r.rating DESC, f.name ASC
        """)
    List<FoodItem> searchSmartMeals(
            @Param("query") String query,
            @Param("categoryId") Long categoryId,
            @Param("vegetarian") Boolean vegetarian,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("pinCode") String pinCode
    );
}
