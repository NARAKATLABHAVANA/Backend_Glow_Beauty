-- ============================================================================
-- Upgrade Legacy `users` Table in MySQL 8.0 (Preserves Existing User Rows)
-- Run this ONCE in MySQL Workbench before running tidb_all_in_one.sql
-- if `glow_beauty_store.users` currently only has (id, email, full_name, password_hash, phone).
-- ============================================================================

USE glow_beauty_store;

ALTER TABLE users
    ADD COLUMN role VARCHAR(30) NOT NULL DEFAULT 'CUSTOMER',
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN verified_at DATETIME(6) NULL,
    ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);

UPDATE users
SET verified_at = NOW(6)
WHERE verified_at IS NULL;
