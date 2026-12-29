-- QuickBite V7 — Phase 11E simulated payment reversal reference
-- Adds payment_reversal_reference and payment_reversal_at on orders.

DELIMITER $$

DROP PROCEDURE IF EXISTS quickbite_v7_migrate$$

CREATE PROCEDURE quickbite_v7_migrate()
BEGIN
    DECLARE v_existing_cols INT DEFAULT 0;
    DECLARE v_added_cols INT DEFAULT 0;

    IF DATABASE() IS NULL
       OR (DATABASE() NOT IN ('quickbite_db', 'quickbite_test_db', 'quickbite_v7_verify')
           AND DATABASE() NOT LIKE 'quickbite_v7_verify_%') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V7 precondition failed: unexpected target database';
    END IF;

    SELECT COUNT(*) INTO v_existing_cols
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME IN ('payment_reversal_reference', 'payment_reversal_at');

    IF v_existing_cols > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V7 stopped: target orders columns already exist or partial migration detected';
    END IF;

    ALTER TABLE orders
        ADD COLUMN payment_reversal_reference VARCHAR(64) NULL AFTER payment_failure_reason,
        ADD COLUMN payment_reversal_at DATETIME(6) NULL AFTER payment_reversal_reference;

    SELECT COUNT(*) INTO v_added_cols
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME IN ('payment_reversal_reference', 'payment_reversal_at');

    IF v_added_cols <> 2 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'V7 verification failed: expected both reversal columns';
    END IF;
END$$

CALL quickbite_v7_migrate()$$
DROP PROCEDURE IF EXISTS quickbite_v7_migrate$$

DELIMITER ;
