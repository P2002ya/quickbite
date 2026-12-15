package com.quickbite.repository;

import com.quickbite.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for individual QuickBite shopping cart items.
 */
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByCart_Id(Long cartId);

    Optional<CartItem> findByCart_IdAndFoodItem_Id(
            Long cartId, Long foodItemId);

    Optional<CartItem> findByIdAndCart_Id(
            Long id, Long cartId);

    long countByCart_Id(Long cartId);
}
