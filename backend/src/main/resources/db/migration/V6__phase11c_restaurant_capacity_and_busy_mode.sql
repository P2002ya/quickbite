-- QuickBite V6 — Phase 11C restaurant capacity and busy mode
-- Adds active_order_capacity INT NOT NULL DEFAULT 10 and busy_mode BOOLEAN NOT NULL DEFAULT FALSE.
-- Existing restaurants receive capacity 10 and busy false.

DELIMITER $$

DROP PROCEDURE IF EXISTS quickbite_v6_migrate$$

CREATE PROCEDURE quickbite_v6_migrate()
BEGIN
    DECLARE v_table_count INT DEFAULT 0;
    DECLARE v_existing_cols INT DEFAULT 0;
    DECLARE v_added_cols INT DEFAULT 0;

    IF DATABASE() IS NULL
       OR (DATABASE() NOT IN ('quickbite_db', 'quickbite_test_db', 'quickbite_v6_verify')
           AND DATABASE() NOT LIKE 'quickbite_v6_verify_%') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V6 precondition failed: unexpected target database';
    END IF;

    SELECT COUNT(*) INTO v_table_count
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME IN (
          'users', 'restaurants', 'categories', 'food_items',
          'cart', 'cart_items', 'orders', 'order_items',
          'restaurant_service_areas', 'order_status_history',
          'favorites', 'reviews', 'coupons', 'coupon_redemptions',
          'customer_addresses', 'password_reset_tokens'
      );

    IF v_table_count <> 16 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V6 precondition failed: expected all 16 V4 tables';
    END IF;

    SELECT COUNT(*) INTO v_existing_cols
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'restaurants'
      AND COLUMN_NAME IN ('active_order_capacity', 'busy_mode');

    IF v_existing_cols > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V6 stopped: target restaurants columns already exist or partial migration detected';
    END IF;

    ALTER TABLE restaurants
        ADD COLUMN active_order_capacity INT NOT NULL DEFAULT 10 AFTER delivery_fee,
        ADD COLUMN busy_mode BOOLEAN NOT NULL DEFAULT FALSE AFTER active_order_capacity,
        ADD CONSTRAINT chk_restaurants_active_order_capacity CHECK (active_order_capacity >= 1);

    SELECT COUNT(*) INTO v_added_cols
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'restaurants'
      AND COLUMN_NAME IN ('active_order_capacity', 'busy_mode');

    IF v_added_cols <> 2 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V6 verification failed: expected both Phase 11C columns';
    END IF;
END$$

CALL quickbite_v6_migrate()$$
DROP PROCEDURE IF EXISTS quickbite_v6_migrate$$

DELIMITER ;
