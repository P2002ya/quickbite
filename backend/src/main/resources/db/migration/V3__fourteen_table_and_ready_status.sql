-- ============================================================================
-- QuickBite — Non-Destructive MySQL 8.0 Migration Script (V3)
-- Target Databases: quickbite_db / quickbite_test_db
-- Purpose: Upgrade 10-table schema to approved 14-table marketplace architecture:
--   - Add order discount & payment snapshot fields (orders)
--   - Support OrderStatus.READY in application layer
--   - Add favorites, reviews, coupons, coupon_redemptions
--
-- NOTES:
-- 1. Take and verify a mysqldump backup BEFORE executing against quickbite_db.
-- 2. Recovery procedure:
--      mysql -u <user> -p quickbite_db < quickbite_db_pre_v3_<timestamp>.sql
-- ============================================================================

DELIMITER $$

DROP PROCEDURE IF EXISTS quickbite_v3_migrate$$

CREATE PROCEDURE quickbite_v3_migrate()
BEGIN
    DECLARE v_table_count INT DEFAULT 0;

    IF DATABASE() NOT IN ('quickbite_db', 'quickbite_test_db') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V3 precondition failed: active database must be quickbite_db or quickbite_test_db';
    END IF;

    SELECT COUNT(*) INTO v_table_count
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME IN (
          'users', 'restaurants', 'categories', 'food_items',
          'cart', 'cart_items', 'orders', 'order_items',
          'restaurant_service_areas', 'order_status_history'
      );

    IF v_table_count <> 10 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V3 precondition failed: expected 10 baseline tables before V3 upgrade';
    END IF;

    -- 1. ORDERS: add coupon snapshot, discount_amount, payment_method, payment_status
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'coupon_code_snapshot'
    ) THEN
        ALTER TABLE orders
            ADD COLUMN coupon_code_snapshot VARCHAR(40) NULL AFTER delivery_fee_snapshot,
            ADD COLUMN discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER coupon_code_snapshot,
            ADD COLUMN payment_method VARCHAR(30) NOT NULL DEFAULT 'COD' AFTER delivery_confirmed_at,
            ADD COLUMN payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING' AFTER payment_method,
            ADD CONSTRAINT chk_orders_discount_amount CHECK (discount_amount >= 0.00);
    END IF;

    -- 2. FAVORITES: one favorite entry per (user, restaurant)
    CREATE TABLE IF NOT EXISTS favorites (
        id BIGINT NOT NULL AUTO_INCREMENT,
        user_id BIGINT NOT NULL,
        restaurant_id BIGINT NOT NULL,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_favorites PRIMARY KEY (id),
        CONSTRAINT uk_favorites_user_restaurant UNIQUE (user_id, restaurant_id),
        CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
        CONSTRAINT fk_favorites_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id) ON DELETE CASCADE,
        INDEX idx_favorites_restaurant_id (restaurant_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    -- 3. REVIEWS: verified delivered-order reviews (1..5 stars, one per order)
    CREATE TABLE IF NOT EXISTS reviews (
        id BIGINT NOT NULL AUTO_INCREMENT,
        user_id BIGINT NOT NULL,
        restaurant_id BIGINT NOT NULL,
        order_id BIGINT NOT NULL,
        rating INT NOT NULL,
        comment VARCHAR(1000) NULL,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_reviews PRIMARY KEY (id),
        CONSTRAINT uk_reviews_order_id UNIQUE (order_id),
        CONSTRAINT chk_reviews_rating CHECK (rating >= 1 AND rating <= 5),
        CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
        CONSTRAINT fk_reviews_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id) ON DELETE RESTRICT,
        CONSTRAINT fk_reviews_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT,
        INDEX idx_reviews_restaurant_id (restaurant_id),
        INDEX idx_reviews_user_id (user_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    -- 4. COUPONS: platform promotional discount rules with optimistic locking
    CREATE TABLE IF NOT EXISTS coupons (
        id BIGINT NOT NULL AUTO_INCREMENT,
        code VARCHAR(40) NOT NULL,
        description VARCHAR(255) NULL,
        discount_type VARCHAR(20) NOT NULL,
        discount_value DECIMAL(10,2) NOT NULL,
        min_order_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
        max_discount_amount DECIMAL(10,2) NULL,
        valid_from DATETIME(6) NOT NULL,
        valid_until DATETIME(6) NOT NULL,
        usage_limit INT NULL,
        times_used INT NOT NULL DEFAULT 0,
        is_active BOOLEAN NOT NULL DEFAULT TRUE,
        version BIGINT NOT NULL DEFAULT 0,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_coupons PRIMARY KEY (id),
        CONSTRAINT uk_coupons_code UNIQUE (code),
        CONSTRAINT chk_coupons_discount_value CHECK (discount_value > 0.00),
        CONSTRAINT chk_coupons_min_order CHECK (min_order_amount >= 0.00),
        CONSTRAINT chk_coupons_max_discount CHECK (max_discount_amount IS NULL OR max_discount_amount >= 0.00),
        CONSTRAINT chk_coupons_usage_limit CHECK (usage_limit IS NULL OR usage_limit >= 1),
        CONSTRAINT chk_coupons_times_used CHECK (times_used >= 0),
        INDEX idx_coupons_is_active (is_active)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    -- 5. COUPON_REDEMPTIONS: transaction-safe per-user & per-order redemption tracking
    CREATE TABLE IF NOT EXISTS coupon_redemptions (
        id BIGINT NOT NULL AUTO_INCREMENT,
        coupon_id BIGINT NOT NULL,
        user_id BIGINT NOT NULL,
        order_id BIGINT NOT NULL,
        discount_applied DECIMAL(10,2) NOT NULL,
        redeemed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_coupon_redemptions PRIMARY KEY (id),
        CONSTRAINT uk_coupon_redemptions_order_id UNIQUE (order_id),
        CONSTRAINT uk_coupon_redemptions_coupon_user UNIQUE (coupon_id, user_id),
        CONSTRAINT chk_coupon_redemptions_discount CHECK (discount_applied >= 0.00),
        CONSTRAINT fk_coupon_redemptions_coupon FOREIGN KEY (coupon_id) REFERENCES coupons (id) ON DELETE RESTRICT,
        CONSTRAINT fk_coupon_redemptions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
        CONSTRAINT fk_coupon_redemptions_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT,
        INDEX idx_coupon_redemptions_user_id (user_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
END$$

DELIMITER ;

CALL quickbite_v3_migrate();

DROP PROCEDURE IF EXISTS quickbite_v3_migrate;
