package com.quickbite.repository;

import com.quickbite.entity.CouponRedemption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository for transactional coupon redemption audit entries.
 */
public interface CouponRedemptionRepository extends JpaRepository<CouponRedemption, Long> {

    boolean existsByCoupon_IdAndUser_Id(Long couponId, Long userId);

    boolean existsByOrder_Id(Long orderId);

    Optional<CouponRedemption> findByOrder_Id(Long orderId);

    long countByCoupon_Id(Long couponId);
}
