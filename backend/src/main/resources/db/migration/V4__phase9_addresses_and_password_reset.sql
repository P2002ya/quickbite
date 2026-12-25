-- ============================================================================
-- QuickBite — Non-Destructive MySQL 8.0 Migration Script (V4)
-- Target Databases: quickbite_db / quickbite_test_db (or isolated verification DB)
-- Purpose: Phase 9A schema expansion (14 -> 16 tables):
--   1. Add users.password_updated_at for session invalidation on password change/reset
--   2. Create table 15: customer_addresses (multi-address + generated single-default guard)
--   3. Create table 16: password_reset_tokens (SHA-256 single-use recovery tokens)
--   4. Safely backfill non-blank legacy customer addresses without fabricating PIN codes
--
-- IMPORTANT NOTES:
-- - MySQL DDL statements (ALTER TABLE / CREATE TABLE) cause implicit commits and
--   cannot be rolled back transactionally.
-- - Always take and verify a mysqldump backup BEFORE executing V4.
-- - On partial failure, stop and restore from backup; do not blindly rerun V4.
-- ============================================================================

DELIMITER $$

DROP PROCEDURE IF EXISTS quickbite_v4_migrate$$

CREATE PROCEDURE quickbite_v4_migrate()
BEGIN
    DECLARE v_baseline_tables INT DEFAULT 0;
    DECLARE v_v4_tables INT DEFAULT 0;
    DECLARE v_col_exists INT DEFAULT 0;
    DECLARE v_missing_contact INT DEFAULT 0;
    DECLARE v_eligible_addrs INT DEFAULT 0;
    DECLARE v_migrated_addrs INT DEFAULT 0;

    IF DATABASE() IS NULL OR DATABASE() NOT IN ('quickbite_db', 'quickbite_test_db', 'quickbite_v4_verify') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 precondition failed: unexpected target database';
    END IF;

    SELECT COUNT(*) INTO v_baseline_tables
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME IN (
          'users', 'restaurants', 'categories', 'food_items',
          'cart', 'cart_items', 'orders', 'order_items',
          'restaurant_service_areas', 'order_status_history',
          'favorites', 'reviews', 'coupons', 'coupon_redemptions'
      );

    IF v_baseline_tables <> 14 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 precondition failed: expected all 14 V3 baseline tables';
    END IF;

    SELECT COUNT(*) INTO v_v4_tables
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME IN ('customer_addresses', 'password_reset_tokens');

    SELECT COUNT(*) INTO v_col_exists
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'users'
      AND COLUMN_NAME = 'password_updated_at';

    IF v_v4_tables > 0 OR v_col_exists > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 stopped: V4 objects already exist or partial migration detected';
    END IF;

    SELECT COUNT(*) INTO v_missing_contact
    FROM users
    WHERE role = 'CUSTOMER'
      AND address IS NOT NULL
      AND TRIM(address) <> ''
      AND (full_name IS NULL OR TRIM(full_name) = '' OR phone IS NULL OR TRIM(phone) = '');

    IF v_missing_contact > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 precondition failed: legacy customer with address is missing recipient name or phone';
    END IF;

    SELECT COUNT(*) INTO v_eligible_addrs
    FROM users
    WHERE role = 'CUSTOMER'
      AND address IS NOT NULL
      AND TRIM(address) <> '';

    -- 1. Support credential-timestamp session invalidation on password change/reset
    ALTER TABLE users
        ADD COLUMN password_updated_at DATETIME(6) NULL AFTER updated_at;

    -- 2. Table 15: Saved customer delivery addresses (DB-enforced single default via generated marker)
    CREATE TABLE customer_addresses (
        id BIGINT NOT NULL AUTO_INCREMENT,
        user_id BIGINT NOT NULL,
        label VARCHAR(20) NOT NULL DEFAULT 'HOME',
        recipient_name VARCHAR(100) NOT NULL,
        phone VARCHAR(20) NOT NULL,
        address_line VARCHAR(500) NOT NULL,
        landmark VARCHAR(150) NULL,
        city VARCHAR(100) NULL,
        pin_code VARCHAR(10) NULL,
        is_default BOOLEAN NOT NULL DEFAULT FALSE,
        default_marker TINYINT GENERATED ALWAYS AS (CASE WHEN is_default = TRUE THEN 1 ELSE NULL END) STORED,
        is_delivery_complete BOOLEAN NOT NULL DEFAULT TRUE,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_customer_addresses PRIMARY KEY (id),
        CONSTRAINT fk_customer_addresses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
        CONSTRAINT uk_customer_addresses_user_default UNIQUE (user_id, default_marker),
        CONSTRAINT chk_customer_addresses_label CHECK (label IN ('HOME', 'WORK', 'OTHER')),
        CONSTRAINT chk_customer_addresses_pin CHECK (pin_code IS NULL OR pin_code REGEXP '^[1-9][0-9]{5}$'),
        CONSTRAINT chk_customer_addresses_complete_pin CHECK (
            is_delivery_complete = FALSE OR (pin_code IS NOT NULL AND pin_code REGEXP '^[1-9][0-9]{5}$')
        ),
        INDEX idx_customer_addresses_user_id (user_id),
        INDEX idx_customer_addresses_pin_code (pin_code)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    -- 3. Table 16: Single-use password reset tokens (hashed SHA-256 storage only)
    CREATE TABLE password_reset_tokens (
        id BIGINT NOT NULL AUTO_INCREMENT,
        user_id BIGINT NOT NULL,
        token_hash VARCHAR(64) NOT NULL,
        expires_at DATETIME(6) NOT NULL,
        used_at DATETIME(6) NULL,
        invalidated_at DATETIME(6) NULL,
        version BIGINT NOT NULL DEFAULT 0,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_password_reset_tokens PRIMARY KEY (id),
        CONSTRAINT uk_password_reset_tokens_hash UNIQUE (token_hash),
        CONSTRAINT chk_password_reset_tokens_hash_len CHECK (CHAR_LENGTH(token_hash) = 64),
        CONSTRAINT fk_password_reset_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
        INDEX idx_password_reset_tokens_user_created (user_id, created_at),
        INDEX idx_password_reset_tokens_expires_at (expires_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    -- 4. Backfill existing non-blank customer addresses without fabricating missing PIN codes
    INSERT INTO customer_addresses (
        user_id,
        label,
        recipient_name,
        phone,
        address_line,
        landmark,
        city,
        pin_code,
        is_default,
        is_delivery_complete
    )
    SELECT
        u.id,
        'HOME',
        TRIM(u.full_name),
        TRIM(u.phone),
        TRIM(u.address),
        NULL,
        NULL,
        CASE WHEN u.pin_code IS NOT NULL AND TRIM(u.pin_code) <> '' THEN TRIM(u.pin_code) ELSE NULL END,
        TRUE,
        CASE WHEN u.pin_code REGEXP '^[1-9][0-9]{5}$' THEN TRUE ELSE FALSE END
    FROM users u
    WHERE u.role = 'CUSTOMER'
      AND u.address IS NOT NULL
      AND TRIM(u.address) <> '';

    SELECT COUNT(*) INTO v_migrated_addrs FROM customer_addresses;

    IF v_migrated_addrs <> v_eligible_addrs THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V4 verification failed: migrated address count does not match eligible customer count';
    END IF;
END$$

CALL quickbite_v4_migrate()$$
DROP PROCEDURE IF EXISTS quickbite_v4_migrate$$

DELIMITER ;
