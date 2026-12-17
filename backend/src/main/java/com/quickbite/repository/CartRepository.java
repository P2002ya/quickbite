package com.quickbite.repository;

import com.quickbite.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Repository for QuickBite customer shopping carts.
 */
public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findByUser_Id(Long userId);

    boolean existsByUser_Id(Long userId);

    @Query("""
        SELECT DISTINCT c
        FROM Cart c
        LEFT JOIN FETCH c.restaurant r
        LEFT JOIN FETCH c.items i
        LEFT JOIN FETCH i.foodItem f
        LEFT JOIN FETCH f.category cat
        WHERE c.user.id = :userId
        """)
    Optional<Cart> findDetailedByUserId(@Param("userId") Long userId);
}
