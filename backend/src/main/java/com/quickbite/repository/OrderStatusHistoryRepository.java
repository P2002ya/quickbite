package com.quickbite.repository;

import com.quickbite.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository for immutable order status transition history records.
 */
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {

    List<OrderStatusHistory> findByOrder_IdOrderByCreatedAtAsc(Long orderId);

    List<OrderStatusHistory> findByOrder_IdInOrderByCreatedAtAsc(List<Long> orderIds);
}
