package com.quickbite.repository;

import com.quickbite.entity.Order;
import com.quickbite.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for QuickBite customer orders.
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<Order> findByIdAndUser_Id(Long id, Long userId);

    Optional<Order> findByUser_IdAndCheckoutRequestId(Long userId, String checkoutRequestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        WHERE o.id = :orderId
          AND o.restaurant.owner.id = :ownerId
        """)
    Optional<Order> findByIdAndRestaurantOwnerIdForUpdate(
            @Param("orderId") Long orderId,
            @Param("ownerId") Long ownerId
    );

    @Query("""
        SELECT DISTINCT o
        FROM Order o
        JOIN FETCH o.restaurant r
        LEFT JOIN FETCH o.items i
        WHERE o.restaurant.owner.id = :ownerId
        ORDER BY o.createdAt DESC
        """)
    List<Order> findByRestaurantOwnerIdOrderByCreatedAtDesc(@Param("ownerId") Long ownerId);

    @Query("""
        SELECT COUNT(o)
        FROM Order o
        WHERE o.restaurant.id = :restaurantId
          AND o.status IN (
              com.quickbite.entity.OrderStatus.CONFIRMED,
              com.quickbite.entity.OrderStatus.PREPARING,
              com.quickbite.entity.OrderStatus.READY
          )
        """)
    long countActiveKitchenWorkload(@Param("restaurantId") Long restaurantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        WHERE o.restaurant.id = :restaurantId
          AND o.status IN (
              com.quickbite.entity.OrderStatus.CONFIRMED,
              com.quickbite.entity.OrderStatus.PREPARING,
              com.quickbite.entity.OrderStatus.READY
          )
        """)
    List<Order> findActiveKitchenWorkloadForUpdate(@Param("restaurantId") Long restaurantId);

    @Query("""
        SELECT DISTINCT o
        FROM Order o
        JOIN FETCH o.restaurant r
        LEFT JOIN FETCH o.items i
        WHERE o.id = :orderId
          AND o.restaurant.owner.id = :ownerId
        """)
    Optional<Order> findDetailedByIdAndRestaurantOwnerId(
            @Param("orderId") Long orderId,
            @Param("ownerId") Long ownerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId AND o.user.id = :userId")
    Optional<Order> findByIdAndUserIdForUpdate(
            @Param("orderId") Long orderId,
            @Param("userId") Long userId
    );

    @Query("""
        SELECT DISTINCT o
        FROM Order o
        JOIN FETCH o.restaurant r
        LEFT JOIN FETCH o.items i
        WHERE o.id = :orderId AND o.user.id = :userId
        """)
    Optional<Order> findDetailedByIdAndUserId(
            @Param("orderId") Long orderId,
            @Param("userId") Long userId
    );

    @Query("""
        SELECT o
        FROM Order o
        JOIN FETCH o.restaurant r
        WHERE o.user.id = :userId
        ORDER BY o.createdAt DESC
        """)
    List<Order> findCustomerOrdersWithRestaurant(@Param("userId") Long userId);

    @Query("""
        SELECT o
        FROM Order o
        JOIN FETCH o.restaurant r
        WHERE o.restaurant.id = :restaurantId
          AND o.status IN (
              com.quickbite.entity.OrderStatus.PLACED,
              com.quickbite.entity.OrderStatus.CONFIRMED,
              com.quickbite.entity.OrderStatus.PREPARING,
              com.quickbite.entity.OrderStatus.READY,
              com.quickbite.entity.OrderStatus.OUT_FOR_DELIVERY
          )
          AND (o.paymentMethod = com.quickbite.entity.PaymentMethod.COD
               OR (o.paymentMethod = com.quickbite.entity.PaymentMethod.SIMULATED_UPI
                   AND o.paymentStatus = com.quickbite.entity.PaymentStatus.SIMULATED_PAID))
        ORDER BY o.createdAt DESC
        """)
    List<Order> findKitchenEligibleOrdersByRestaurantId(@Param("restaurantId") Long restaurantId);

    List<Order> findByRestaurant_IdOrderByCreatedAtDesc(Long restaurantId);

    List<Order> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    List<Order> findAllByOrderByCreatedAtDesc();

    long countByStatus(OrderStatus status);
}
