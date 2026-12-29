-- ============================================================================
-- QuickBite — Non-Destructive MySQL 8.0 Migration Script (V5)
-- Target Databases: quickbite_db / quickbite_test_db (or isolated verification DB)
-- Purpose: Phase 10 Checkout Instructions & Simulated Payment Fields on orders:
--   1. Add cooking_instructions VARCHAR(300) NULL
--   2. Add delivery_instructions VARCHAR(300) NULL
--   3. Add payment_reference VARCHAR(64) NULL
--   4. Add payment_failure_reason VARCHAR(255) NULL
--
-- IMPORTANT NOTES:
-- - MySQL ALTER TABLE executes an implicit commit and cannot be rolled back transactionally.
-- - Always create and verify a mysqldump backup BEFORE executing V5.
-- - On partial failure, restore from the verified backup; do not blindly rerun V5.
-- ============================================================================

DELIMITER $$

DROP PROCEDURE IF EXISTS quickbite_v5_migrate$$

CREATE PROCEDURE quickbite_v5_migrate()
BEGIN
    DECLARE v_table_count INT DEFAULT 0;
    DECLARE v_existing_cols INT DEFAULT 0;
    DECLARE v_added_cols INT DEFAULT 0;

    IF DATABASE() IS NULL OR DATABASE() NOT IN ('quickbite_db', 'quickbite_test_db', 'quickbite_v5_verify') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V5 precondition failed: unexpected target database';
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
            SET MESSAGE_TEXT = 'V5 precondition failed: expected all 16 V4 tables';
    END IF;

    SELECT COUNT(*) INTO v_existing_cols
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME IN (
          'cooking_instructions',
          'delivery_instructions',
          'payment_reference',
          'payment_failure_reason'
      );

    IF v_existing_cols > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V5 stopped: target orders columns already exist or partial migration detected';
    END IF;

    ALTER TABLE orders
        ADD COLUMN cooking_instructions VARCHAR(300) NULL AFTER delivery_pin_code,
        ADD COLUMN delivery_instructions VARCHAR(300) NULL AFTER cooking_instructions,
        ADD COLUMN payment_reference VARCHAR(64) NULL AFTER payment_status,
        ADD COLUMN payment_failure_reason VARCHAR(255) NULL AFTER payment_reference;

    SELECT COUNT(*) INTO v_added_cols
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME IN (
          'cooking_instructions',
          'delivery_instructions',
          'payment_reference',
          'payment_failure_reason'
      );

    IF v_added_cols <> 4 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V5 verification failed: expected all 4 Phase 10 columns on orders';
    END IF;
END$$

CALL quickbite_v5_migrate()$$
DROP PROCEDURE IF EXISTS quickbite_v5_migrate$$

DELIMITER ;
