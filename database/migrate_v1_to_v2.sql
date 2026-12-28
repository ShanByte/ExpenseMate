-- =============================================================================
-- ExpenseMate – Safe Database Migration Script (v1 -> v2)
-- File: database/migrate_v1_to_v2.sql
--
-- Purpose:
--   Safely upgrades an existing ExpenseMate v1 database (which only has
--   'categories' and 'expenses') by adding the 'receivables' and
--   'receivable_payments' tables WITHOUT dropping or modifying existing data.
--
-- Usage:
--   mysql -u root < database/migrate_v1_to_v2.sql
--   (or execute inside MySQL Workbench)
--
-- Note:
--   CHECK constraints are enforced on MySQL 8.0.16+ and safely ignored on 5.7.
-- =============================================================================

USE expense_tracker;

-- Add receivables table if missing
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

-- Add receivable_payments table if missing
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

-- Verify tables exist (non-destructive)
SHOW TABLES;
