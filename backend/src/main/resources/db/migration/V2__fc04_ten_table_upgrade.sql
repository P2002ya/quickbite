-- ============================================================================
-- QuickBite — Non-Destructive MySQL 8.0 Migration Script (FC-04)
-- Target Database: quickbite_db
-- Purpose: Upgrade 8-table schema to approved 10-table, 3-role architecture
--          while preserving all 5 existing users and 4 legacy restaurants.
--
-- IMPORTANT NOTES:
-- 1. MySQL DDL statements (ALTER TABLE / CREATE TABLE) trigger implicit commits
--    and CANNOT be rolled back via a SQL transaction.
-- 2. Take and verify a mysqldump backup BEFORE executing this script.
-- 3. Preconditions below verify exact database and baseline table count.
-- 4. Recovery procedure on partial failure:
--    Restore from the pre-FC-04 mysqldump backup into quickbite_db:
--      mysql -u <user> -p quickbite_db < quickbite_db_pre_fc04_<timestamp>.sql
-- ============================================================================

DELIMITER $$

DROP PROCEDURE IF EXISTS quickbite_fc04_migrate$$

CREATE PROCEDURE quickbite_fc04_migrate()
BEGIN
    DECLARE v_table_count INT DEFAULT 0;

    -- Precondition 1: Must execute against quickbite_db
    IF DATABASE() <> 'quickbite_db' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'FC-04 precondition failed: active database must be quickbite_db';
    END IF;

    -- Precondition 2: All 8 baseline tables must exist
    SELECT COUNT(*) INTO v_table_count
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = 'quickbite_db'
      AND TABLE_NAME IN ('users', 'restaurants', 'categories', 'food_items', 'cart', 'cart_items', 'orders', 'order_items');

    IF v_table_count <> 8 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'FC-04 precondition failed: expected 8 baseline tables in quickbite_db';
    END IF;

    -- 1. USERS: add nullable pin_code with 6-digit Indian PIN validation
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'pin_code'
    ) THEN
        ALTER TABLE users
            ADD COLUMN pin_code VARCHAR(10) NULL AFTER address,
            ADD CONSTRAINT chk_users_pin_code CHECK (pin_code IS NULL OR pin_code REGEXP '^[1-9][0-9]{5}$');
    END IF;

    -- 2. RESTAURANTS: ownership, approval workflow, suspension, delivery fee, pin_code
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'restaurants' AND COLUMN_NAME = 'owner_id'
    ) THEN
        ALTER TABLE restaurants
            ADD COLUMN owner_id BIGINT NULL AFTER id,
            ADD COLUMN approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' AFTER phone,
            ADD COLUMN rejection_reason VARCHAR(500) NULL AFTER approval_status,
            ADD COLUMN reviewed_by BIGINT NULL AFTER rejection_reason,
            ADD COLUMN reviewed_at DATETIME(6) NULL AFTER reviewed_by,
            ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE AFTER is_open,
            ADD COLUMN suspended_reason VARCHAR(500) NULL AFTER is_active,
            ADD COLUMN delivery_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER rating,
            ADD COLUMN pin_code VARCHAR(10) NULL AFTER city,
            ADD CONSTRAINT uk_restaurants_owner_id UNIQUE (owner_id),
            ADD CONSTRAINT fk_restaurants_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE RESTRICT,
            ADD CONSTRAINT fk_restaurants_reviewed_by FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL,
            ADD CONSTRAINT chk_restaurants_delivery_fee CHECK (delivery_fee >= 0.00),
            ADD CONSTRAINT chk_restaurants_pin_code CHECK (pin_code IS NULL OR pin_code REGEXP '^[1-9][0-9]{5}$'),
            ADD INDEX idx_restaurants_approval_status (approval_status),
            ADD INDEX idx_restaurants_is_active (is_active);
    END IF;

    -- Targeted backfill for the 4 verified Phase 6 legacy restaurants ONLY (IDs 118, 119, 120, 121)
    UPDATE restaurants
    SET approval_status = 'APPROVED'
    WHERE id IN (118, 119, 120, 121)
      AND approval_status = 'PENDING';

    -- 3. FOOD_ITEMS: non-negative price constraint
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'food_items' AND CONSTRAINT_NAME = 'chk_food_items_price'
    ) THEN
        ALTER TABLE food_items
            ADD CONSTRAINT chk_food_items_price CHECK (price >= 0.00);
    END IF;

    -- 4. CART & CART_ITEMS: optimistic locking version columns
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'cart' AND COLUMN_NAME = 'version'
    ) THEN
        ALTER TABLE cart
            ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER restaurant_id;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'cart_items' AND COLUMN_NAME = 'version'
    ) THEN
        ALTER TABLE cart_items
            ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER quantity;
    END IF;

    -- 5. ORDERS: checkout idempotency, fee/subtotal/pin snapshots, receipt confirmation, optimistic locking
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'checkout_request_id'
    ) THEN
        ALTER TABLE orders
            ADD COLUMN checkout_request_id VARCHAR(64) NOT NULL AFTER restaurant_id,
            ADD COLUMN subtotal_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER status,
            ADD COLUMN delivery_fee_snapshot DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER subtotal_amount,
            ADD COLUMN delivery_pin_code VARCHAR(10) NOT NULL AFTER delivery_address,
            ADD COLUMN delivery_confirmed BOOLEAN NOT NULL DEFAULT FALSE AFTER delivery_pin_code,
            ADD COLUMN delivery_confirmed_at DATETIME(6) NULL AFTER delivery_confirmed,
            ADD COLUMN version BIGINT NOT NULL DEFAULT 0 AFTER delivery_confirmed_at,
            ADD CONSTRAINT uk_orders_user_checkout_req UNIQUE (user_id, checkout_request_id),
            ADD CONSTRAINT chk_orders_subtotal_amount CHECK (subtotal_amount >= 0.00),
            ADD CONSTRAINT chk_orders_delivery_fee_snapshot CHECK (delivery_fee_snapshot >= 0.00),
            ADD CONSTRAINT chk_orders_total_amount CHECK (total_amount >= 0.00),
            ADD CONSTRAINT chk_orders_delivery_pin_code CHECK (delivery_pin_code REGEXP '^[1-9][0-9]{5}$');
    END IF;

    -- 6. ORDER_ITEMS: non-negative monetary constraints
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
        WHERE TABLE_SCHEMA = 'quickbite_db' AND TABLE_NAME = 'order_items' AND CONSTRAINT_NAME = 'chk_order_items_unit_price'
    ) THEN
        ALTER TABLE order_items
            ADD CONSTRAINT chk_order_items_unit_price CHECK (unit_price_snapshot >= 0.00),
            ADD CONSTRAINT chk_order_items_line_total CHECK (line_total >= 0.00);
    END IF;

    -- 7. TABLE 9: restaurant_service_areas
    CREATE TABLE IF NOT EXISTS restaurant_service_areas (
        id BIGINT NOT NULL AUTO_INCREMENT,
        restaurant_id BIGINT NOT NULL,
        pin_code VARCHAR(10) NOT NULL,
        area_name VARCHAR(100) NULL,
        is_active BOOLEAN NOT NULL DEFAULT TRUE,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_restaurant_service_areas PRIMARY KEY (id),
        CONSTRAINT uk_restaurant_service_area UNIQUE (restaurant_id, pin_code),
        CONSTRAINT chk_service_areas_pin_code CHECK (pin_code REGEXP '^[1-9][0-9]{5}$'),
        CONSTRAINT fk_service_areas_restaurant FOREIGN KEY (restaurant_id) REFERENCES restaurants (id) ON DELETE CASCADE,
        INDEX idx_service_areas_pin_code (pin_code),
        INDEX idx_service_areas_is_active (is_active)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    -- 8. TABLE 10: order_status_history
    CREATE TABLE IF NOT EXISTS order_status_history (
        id BIGINT NOT NULL AUTO_INCREMENT,
        order_id BIGINT NOT NULL,
        from_status VARCHAR(30) NULL,
        to_status VARCHAR(30) NOT NULL,
        changed_by_user_id BIGINT NULL,
        note VARCHAR(500) NULL,
        created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
        CONSTRAINT pk_order_status_history PRIMARY KEY (id),
        CONSTRAINT fk_order_status_history_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE RESTRICT,
        CONSTRAINT fk_order_status_history_user FOREIGN KEY (changed_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
        INDEX idx_order_status_history_order_id (order_id),
        INDEX idx_order_status_history_created_at (created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
END$$

DELIMITER ;

CALL quickbite_fc04_migrate();
DROP PROCEDURE IF EXISTS quickbite_fc04_migrate;
