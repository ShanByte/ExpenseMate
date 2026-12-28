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
    category_name VARCHAR(50) NOT NULL UNIQUE,
    CONSTRAINT chk_categories_name_not_blank CHECK (CHAR_LENGTH(TRIM(category_name)) > 0)
) ENGINE=InnoDB;

-- 4. Create Table 2: expenses
CREATE TABLE IF NOT EXISTS expenses (
    expense_id   INT PRIMARY KEY AUTO_INCREMENT,
    title        VARCHAR(100) NOT NULL,
    amount       DECIMAL(10,2) NOT NULL,
    category_id  INT NOT NULL,
    expense_date DATE NOT NULL,
    description  VARCHAR(255) DEFAULT '',
    CONSTRAINT chk_expenses_title_not_blank CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT chk_expenses_amount_positive CHECK (amount > 0),
    CONSTRAINT fk_expenses_category
        FOREIGN KEY (category_id) REFERENCES categories(category_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    -- Helpful indexes for faster search, filtering, and reporting
    INDEX idx_expenses_date (expense_date),
    INDEX idx_expenses_category (category_id)
) ENGINE=InnoDB;

-- 4b. Create Table 3: receivables (money lent to / to be received from others)
CREATE TABLE IF NOT EXISTS receivables (
    receivable_id   INT PRIMARY KEY AUTO_INCREMENT,
    person_name     VARCHAR(100) NOT NULL,
    amount          DECIMAL(10,2) NOT NULL,
    received_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    lent_date       DATE NOT NULL,
    due_date        DATE NULL,
    status          ENUM('Pending', 'Partial', 'Received') NOT NULL DEFAULT 'Pending',
    description     VARCHAR(255) DEFAULT '',
    expense_id      INT NULL,
    CONSTRAINT chk_receivables_person_not_blank CHECK (CHAR_LENGTH(TRIM(person_name)) > 0),
    CONSTRAINT chk_receivables_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_receivables_received_valid CHECK (received_amount >= 0 AND received_amount <= amount),
    CONSTRAINT chk_receivables_due_date_valid CHECK (due_date IS NULL OR due_date >= lent_date),
    CONSTRAINT fk_receivables_expense
        FOREIGN KEY (expense_id) REFERENCES expenses(expense_id)
        ON UPDATE CASCADE
        ON DELETE SET NULL,
    INDEX idx_receivables_person (person_name),
    INDEX idx_receivables_status (status),
    INDEX idx_receivables_lent_date (lent_date),
    INDEX idx_receivables_due_date (due_date)
) ENGINE=InnoDB;

-- 4c. Create Table 4: receivable_payments (individual partial/full repayments)
CREATE TABLE IF NOT EXISTS receivable_payments (
    payment_id     INT PRIMARY KEY AUTO_INCREMENT,
    receivable_id  INT NOT NULL,
    payment_amount DECIMAL(10,2) NOT NULL,
    payment_date   DATE NOT NULL,
    note           VARCHAR(255) DEFAULT '',
    CONSTRAINT chk_payment_amount_positive CHECK (payment_amount > 0),
    CONSTRAINT fk_payments_receivable
        FOREIGN KEY (receivable_id) REFERENCES receivables(receivable_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    INDEX idx_payments_receivable (receivable_id),
    INDEX idx_payments_date (payment_date)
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

