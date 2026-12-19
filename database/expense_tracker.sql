-- =============================================================================
-- ExpenseMate – Personal Expense Tracking and Management System
-- Database Initialization Script (MySQL 8.0+ recommended; 5.7+ compatible)
-- File: database/expense_tracker.sql
-- =============================================================================

-- 1. Create the database if it does not already exist
CREATE DATABASE IF NOT EXISTS expense_tracker
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- 2. Select the database
USE expense_tracker;

-- 3. Create Table 1: categories
CREATE TABLE IF NOT EXISTS categories (
    category_id   INT PRIMARY KEY AUTO_INCREMENT,
    category_name VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- 4. Create Table 2: expenses
CREATE TABLE IF NOT EXISTS expenses (
    expense_id   INT PRIMARY KEY AUTO_INCREMENT,
    title        VARCHAR(100) NOT NULL,
    amount       DECIMAL(10,2) NOT NULL,
    category_id  INT NOT NULL,
    expense_date DATE NOT NULL,
    description  VARCHAR(255) DEFAULT '',
    CONSTRAINT chk_expenses_amount_positive CHECK (amount > 0),
    CONSTRAINT fk_expenses_category
        FOREIGN KEY (category_id) REFERENCES categories(category_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    -- Helpful indexes for faster search, filtering, and reporting
    INDEX idx_expenses_date (expense_date),
    INDEX idx_expenses_category (category_id)
) ENGINE=InnoDB;

-- 5. Insert default categories (safe to re-run because of INSERT IGNORE)
INSERT IGNORE INTO categories (category_name) VALUES
    ('Food'),
    ('Transport'),
    ('Education'),
    ('Entertainment'),
    ('Shopping'),
    ('Healthcare'),
    ('Bills'),
    ('Other');

-- =============================================================================
-- 6. OPTIONAL SAMPLE RECORDS FOR TESTING (COMMENTED OUT BY DEFAULT)
--    ExpenseMate starts completely empty and does NOT depend on sample data.
--    Remove the /* and */ comment markers below only if you want starter demo rows.
-- =============================================================================

/*
INSERT INTO expenses (title, amount, category_id, expense_date, description)
VALUES
    ('College Canteen Lunch', 140.00,
     (SELECT category_id FROM categories WHERE category_name = 'Food'),
     CURDATE(), 'Thali meal and cold drink with classmates'),

    ('Metro Card Recharge', 300.00,
     (SELECT category_id FROM categories WHERE category_name = 'Transport'),
     CURDATE(), 'Daily commute metro pass top-up'),

    ('Java Programming Textbook', 650.00,
     (SELECT category_id FROM categories WHERE category_name = 'Education'),
     DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'Reference book for Semester 3 OOP lab'),

    ('Grocery & Snacks', 485.50,
     (SELECT category_id FROM categories WHERE category_name = 'Food'),
     DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'Fruits, milk, bread, and evening snacks'),

    ('Movie Night Ticket', 280.00,
     (SELECT category_id FROM categories WHERE category_name = 'Entertainment'),
     DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'Weekend movie screening'),

    ('Mobile Recharge Plan', 299.00,
     (SELECT category_id FROM categories WHERE category_name = 'Bills'),
     DATE_SUB(CURDATE(), INTERVAL 4 DAY), 'Monthly prepaid data and calling pack'),

    ('Pharmacy Medicines', 215.00,
     (SELECT category_id FROM categories WHERE category_name = 'Healthcare'),
     DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'Vitamin tablets and cough syrup'),

    ('Wireless Mouse', 799.00,
     (SELECT category_id FROM categories WHERE category_name = 'Shopping'),
     DATE_SUB(CURDATE(), INTERVAL 7 DAY), 'Ergonomic mouse for laptop projects'),

    ('Bus Pass Monthly', 450.00,
     (SELECT category_id FROM categories WHERE category_name = 'Transport'),
     DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'Student bus pass renewal'),

    ('Electricity Bill Share', 920.00,
     (SELECT category_id FROM categories WHERE category_name = 'Bills'),
     DATE_SUB(CURDATE(), INTERVAL 12 DAY), 'Hostel room electricity contribution'),

    ('Lab Manual Printing', 160.00,
     (SELECT category_id FROM categories WHERE category_name = 'Education'),
     DATE_SUB(CURDATE(), INTERVAL 15 DAY), 'Printed DBMS and Java lab journals'),

    ('Stationery & Notebooks', 240.00,
     (SELECT category_id FROM categories WHERE category_name = 'Other'),
     DATE_SUB(CURDATE(), INTERVAL 20 DAY), 'Spiral notebooks, pens, and sticky notes'),

    ('Dinner at Cafe', 540.00,
     (SELECT category_id FROM categories WHERE category_name = 'Food'),
     DATE_SUB(CURDATE(), INTERVAL 35 DAY), 'Group dinner after mini-project review'),

    ('Online Course Renewal', 1200.00,
     (SELECT category_id FROM categories WHERE category_name = 'Education'),
     DATE_SUB(CURDATE(), INTERVAL 40 DAY), 'SQL and JDBC practice workshop fee');
*/

-- Quick verification queries (optional)
-- SELECT * FROM categories ORDER BY category_id;
-- SELECT e.expense_id, e.title, e.amount, c.category_name, e.expense_date, e.description
-- FROM expenses e
-- JOIN categories c ON e.category_id = c.category_id
-- ORDER BY e.expense_date DESC, e.expense_id DESC;
