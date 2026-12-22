package com.quickbite.repository;

import com.quickbite.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for verified delivered-order restaurant reviews.
 */
public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrder_Id(Long orderId);

    Optional<Review> findByOrder_Id(Long orderId);

    @Query("""
        SELECT r
        FROM Review r
        JOIN FETCH r.user u
        WHERE r.restaurant.id = :restaurantId
        ORDER BY r.createdAt DESC
        """)
    List<Review> findByRestaurantIdWithAuthor(@Param("restaurantId") Long restaurantId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.restaurant.id = :restaurantId")
    Double calculateAverageRatingForRestaurant(@Param("restaurantId") Long restaurantId);

    long countByRestaurant_Id(Long restaurantId);
}
