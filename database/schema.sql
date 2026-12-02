-- Expense Tracker database schema
-- The app creates this table automatically on first run (DBConnection.initializeDatabase()).
-- This file is here for reference / for the viva.

-- ===================== SQLite (used by default) =====================
CREATE TABLE IF NOT EXISTS expenses (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    expense_date    TEXT    NOT NULL,              -- 'YYYY-MM-DD'
    category        TEXT    NOT NULL,              -- FOOD, TRAVEL, SHOPPING, ...
    amount          REAL    NOT NULL CHECK (amount > 0),
    payment_method  TEXT    NOT NULL,              -- UPI, Cash, Debit Card, ...
    description     TEXT,
    recurring       INTEGER NOT NULL DEFAULT 0     -- 0 = no, 1 = yes
);

-- ===================== MySQL (optional) =====================
-- CREATE DATABASE IF NOT EXISTS expense_tracker;
-- USE expense_tracker;
-- CREATE TABLE IF NOT EXISTS expenses (
--     id              INT AUTO_INCREMENT PRIMARY KEY,
--     expense_date    DATE          NOT NULL,
--     category        VARCHAR(30)   NOT NULL,
--     amount          DECIMAL(10,2) NOT NULL CHECK (amount > 0),
--     payment_method  VARCHAR(30)   NOT NULL,
--     description     VARCHAR(200),
--     recurring       TINYINT(1)    NOT NULL DEFAULT 0
-- );

-- ===================== Useful queries used by the app =====================
-- Category-wise total for November 2026 (Reports tab, pie chart):
-- SELECT category, SUM(amount) AS total
-- FROM expenses
-- WHERE expense_date BETWEEN '2026-11-01' AND '2026-11-30'
-- GROUP BY category ORDER BY total DESC;

-- Month-wise total (Reports tab, bar chart):
-- SELECT substr(expense_date, 1, 7) AS month, SUM(amount) AS total
-- FROM expenses GROUP BY month ORDER BY month;
