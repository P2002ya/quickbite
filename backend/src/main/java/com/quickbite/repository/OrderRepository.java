package com.quickbite.repository;

import com.quickbite.entity.Order;
import com.quickbite.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for QuickBite customer orders.
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<Order> findByIdAndUser_Id(Long id, Long userId);

    List<Order> findByRestaurant_IdOrderByCreatedAtDesc(
            Long restaurantId);

    List<Order> findByStatusOrderByCreatedAtDesc(
            OrderStatus status);

    List<Order> findAllByOrderByCreatedAtDesc();

    long countByStatus(OrderStatus status);
}
