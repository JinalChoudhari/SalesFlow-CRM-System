-- SalesFlow | 01 - database creation
-- Run as a MySQL user with CREATE privileges (for example root).
CREATE DATABASE IF NOT EXISTS salesflow
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Least-privilege application account. CHANGE THE PASSWORD before running, or
-- skip this block and use an existing account (see README, section "Database").
-- CREATE USER IF NOT EXISTS 'salesflow_app'@'localhost' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';
-- GRANT SELECT, INSERT, UPDATE, DELETE, EXECUTE ON salesflow.* TO 'salesflow_app'@'localhost';
-- FLUSH PRIVILEGES;
