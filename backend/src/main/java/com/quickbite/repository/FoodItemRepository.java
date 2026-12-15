package com.quickbite.repository;

import com.quickbite.entity.FoodItem;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
