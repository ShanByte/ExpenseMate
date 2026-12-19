-- ExpenseMate – Personal Expense Tracking and Management System
-- Database Initialization Script (MySQL 8.0+ recommended; 5.7+ compatible)
-- File: database/expense_tracker.sql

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

