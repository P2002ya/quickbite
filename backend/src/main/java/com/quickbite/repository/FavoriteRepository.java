package com.quickbite.repository;

import com.quickbite.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for customer favorite restaurants.
 */
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    boolean existsByUser_IdAndRestaurant_Id(Long userId, Long restaurantId);

    Optional<Favorite> findByUser_IdAndRestaurant_Id(Long userId, Long restaurantId);

    @Query("""
        SELECT f
        FROM Favorite f
        JOIN FETCH f.restaurant r
        WHERE f.user.id = :userId
        ORDER BY f.createdAt DESC
        """)
    List<Favorite> findByUserIdWithRestaurant(@Param("userId") Long userId);

    void deleteByUser_IdAndRestaurant_Id(Long userId, Long restaurantId);
}
