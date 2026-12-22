# ExpenseMate – Personal Expense Tracking and Management System

ExpenseMate is a standalone Java desktop application built for a Second-Year B.Tech Computer Engineering mini-project. It helps individuals record, organize, search, update, delete, and analyze their daily personal expenses using **Java, Java Swing, JDBC, MySQL, and SQL**.

---

## Project Objectives

- Maintain personal expenses permanently in a relational MySQL database.
- Provide a clean, beginner-friendly Java Swing desktop interface with sidebar navigation.
- Implement full CRUD (Create, Read, Update, Delete) operations using JDBC `PreparedStatement`.
- Support multi-criteria search and filtering (title, ID, category, exact date, date range, amount range).
- Calculate live dashboard KPIs and monthly/category-wise expenditure summaries using SQL aggregate functions (`SUM()`, `COUNT()`, `AVG()`, `GROUP BY`, `ORDER BY`).
- Visualize category spending using pure Java `Graphics2D` (zero external charting libraries).
- Demonstrate core Java OOP concepts, input validation, and structured exception handling.

---

## Strict Technology Stack

| Layer | Technology |
|---|---|
| Language | Java (Java 17 or newer compatible) |
| Desktop GUI | Java Swing (`JFrame`, `JPanel`, `JTable`, `CardLayout`, `GridBagLayout`, etc.) |
| Charting | Built-in Java `Graphics` / `Graphics2D` |
| Database Connectivity | JDBC (`java.sql.*`, `DriverManager`, `PreparedStatement`) |
| Database | MySQL (`expense_tracker`) |
| External Dependency | Official **MySQL Connector/J** JDBC driver JAR only |

No web frameworks, ORMs, JavaFX, cloud databases, REST APIs, or external charting libraries are used.

---

## Project Structure

```text
ExpenseMate/
├── config/
│   └── db.properties.example        # Template for local MySQL credentials
├── database/
│   └── expense_tracker.sql          # Creates DB, tables, FK, default categories, optional sample data
├── lib/
│   └── README.txt                   # Instructions for placing mysql-connector-j-*.jar
├── src/
│   ├── Main.java                    # EDT entry point, Look & Feel, DB startup check
│   ├── database/
│   │   ├── DBConnection.java        # Centralized JDBC connection manager
│   │   └── DatabaseConfigDialog.java # In-app MySQL configuration & test dialog
│   ├── model/
│   │   ├── BaseEntity.java          # Abstract parent class demonstrating inheritance
│   │   ├── Category.java            # Category model extending BaseEntity
│   │   ├── Expense.java             # Expense model extending BaseEntity
│   │   ├── ExpenseSummaryData.java  # Aggregated summary & category breakdown model
│   │   ├── Receivable.java          # Money-to-receive model (Pending/Partial/Received)
│   │   ├── ReceivablePayment.java   # Individual partial/full repayment entry
│   │   └── ReceivableSummaryData.java # Receivables KPIs & per-person ledger balances
│   ├── dao/
│   │   ├── CategoryDAO.java         # JDBC operations for categories
│   │   ├── ExpenseDAO.java          # CRUD, parameterized search, SQL aggregate analytics
│   │   └── ReceivableDAO.java       # Transactional receivables & payment history DAO
│   ├── utility/
│   │   ├── Validation.java          # Input validation & strict exception handling
│   │   └── UITheme.java             # Colors, fonts, currency formatting, Swing helpers
│   └── gui/
│       ├── MainFrame.java           # Main JFrame with sidebar navigation & CardLayout
│       ├── Dashboard.java           # Module 1: Live KPIs, recent transactions, chart
│       ├── AddExpense.java          # Module 2: Add new expense form & validation
│       ├── ViewExpenses.java        # Modules 3, 5 & 6: View all, Delete, Search & Filter
│       ├── UpdateExpense.java       # Module 4: Select & edit existing expense
│       ├── ExpenseSummary.java      # Module 7: Monthly/yearly SQL summary & breakdown
│       ├── ReceivablesPanel.java    # Module 8: Money to Receive & Person History ledger
│       ├── RecordPaymentDialog.java # Partial/full repayment modal dialog
│       ├── SplitExpenseDialog.java  # Split existing expense with friends modal dialog
│       ├── CategoryBarChartPanel.java # Pure Graphics2D horizontal bar chart
│       └── DatePickerDialog.java    # Pure Swing modal calendar date picker
├── out/                             # Compiled .class files
├── README.md
└── PROJECT_REPORT.md
```

---

## Software Requirements

- **JDK 17 or newer** (`java` and `javac` on `PATH`)
- **MySQL Server 8.0+** (5.7+ compatible) running locally on port `3306`
- **MySQL Connector/J** JDBC driver (`mysql-connector-j-8.x.x.jar` or `9.x.x.jar`)
- Operating System: Windows, macOS, or Linux

---

## Installation & Setup Instructions

### Step 1: Download MySQL Connector/J

1. Visit the official MySQL Connector/J download page: https://dev.mysql.com/downloads/connector/j/
2. Select **Platform Independent** and download the ZIP or TAR archive.
3. Extract the archive and copy `mysql-connector-j-<version>.jar` into the `ExpenseMate/lib/` folder.

### Step 2: Initialize the MySQL Database

Start your local MySQL server, then run the SQL script:

```bash
mysql -u root -p < database/expense_tracker.sql
```

You can also open `database/expense_tracker.sql` inside **MySQL Workbench** and execute the full script.

This script:
1. Creates the `expense_tracker` database.
2. Creates the `categories` and `expenses` tables with foreign key and `CHECK (amount > 0)` constraints.
3. Inserts the 8 default categories: `Food`, `Transport`, `Education`, `Entertainment`, `Shopping`, `Healthcare`, `Bills`, `Other`.
4. Includes optional sample records commented out at the bottom (uncomment them only if you want starter demo rows — by default the database starts empty).

### Step 3: Configure Database Credentials

You have three options (in priority order):

1. **In-App Dialog (Easiest):** Launch ExpenseMate, click **DB Settings** in the sidebar footer, enter your MySQL host, port, database, username, and password, click **Test Connection**, and click **Save & Connect**.
2. **Properties File:** Copy `config/db.properties.example` to `config/db.properties` and update your credentials:
   ```properties
   db.host=localhost
   db.port=3306
   db.name=expense_tracker
   db.user=root
   db.password=your_mysql_password
   ```
3. **Environment Variables:** Set `EXPENSEMATE_DB_HOST`, `EXPENSEMATE_DB_PORT`, `EXPENSEMATE_DB_NAME`, `EXPENSEMATE_DB_USER`, `EXPENSEMATE_DB_PASSWORD`.

Defaults when unconfigured: `localhost:3306`, database `expense_tracker`, user `root`, empty password.

---

## Compile & Run

Open a terminal inside the `ExpenseMate/` directory.

### Compile (Windows / macOS / Linux)

```bash
javac --release 17 -d out src/Main.java src/database/*.java src/model/*.java src/dao/*.java src/utility/*.java src/gui/*.java
```

### Run on macOS / Linux

```bash
java -cp "out:lib/*" Main
```

### Run on Windows (Command Prompt / PowerShell)

```cmd
java -cp "out;lib/*" Main
```

> Note: ExpenseMate uses the `₹` (Indian Rupee) symbol by default. This constant is defined once in `src/utility/UITheme.java` (`CURRENCY_SYMBOL`) and can be changed easily if needed.

---

## Application Features

1. **Dashboard Overview**
   - Total expenses (all-time), Today's expenses, Current month's expenses, Total transactions, Highest spending category.
   - Top 8 recent transactions table (double-click to edit).
   - Category-wise breakdown with tabbed **Bar Chart (`Graphics2D`)** and **Table View**.
   - Offline warning banner with quick access to **DB Settings** if MySQL is unreachable.
2. **Add Expense**
   - Auto-generated Expense ID preview (actual ID assigned by MySQL `AUTO_INCREMENT`).
   - Fields: Title, Amount, Category dropdown, Date (`YYYY-MM-DD` with **Today** and modal Swing **Pick Date** calendar), Description with live character counter.
   - Strict validation rejecting blank titles, non-numeric amounts, zero/negative amounts, >2 decimal places, overflow values, and invalid calendar dates (e.g., `2026-02-30`).
3. **View & Search Expenses**
   - Full `JTable` listing all expenses from MySQL with total count and sum.
   - Parameterized search/filter by **Title**, **Expense ID**, **Category**, **Exact Date**, **Date Range (From–To)**, and **Amount Range (Min–Max)**, plus **Clear Filters**.
   - **Edit Selected** (or double-click row), **Split Expense** (creates linked receivable entries for one or more friends with equal or custom shares), and **Delete Selected** with confirmation dialog.
4. **Update Expense**
   - Embedded searchable table to select any record directly (or open pre-populated from Dashboard / View Expenses).
   - Auto-populates all fields, validates modifications, saves to MySQL, and supports deleting or resetting the form.
5. **Money to Receive (To Receive) & Person History**
   - Supports **Pending**, **Partial**, and **Received** statuses with color-coded badges and overdue tracking.
   - **All Receivables tab:** KPI cards (Total To Receive, Total Received, Partial Payments, Overdue), filters (person name, status, date range), **Record Payment** (partial or full), **Mark Received**, **Person History**, **Edit**, and **Delete**.
   - **Person History tab:** Searchable people ledger showing Total Lent, Received, Remaining Balance, and Overall Status; selecting any person displays every amount given (with linked Expense ID when split) and every partial/full repayment received with date & note (plus **Undo Selected Payment**).
   - **Add / Edit Entry tab:** Editable person dropdown with autocomplete suggestions for existing contacts, Amount, Lent Date, Optional Due Date, Linked Expense indicator, and Notes.
   - Uses JDBC transactions (`commit()` / `rollback()`) when recording or undoing payments so balances and statuses stay consistent.
6. **Expense Summary & Analysis**
   - Select any **Month** (`All Months` or January–December) and **Year** (`All Years` or specific year).
   - Displays All-Time Total, Monthly/Period Total, Average Daily Expenditure, Highest Spending Category, and Transaction Count.
   - Category breakdown table (`SUM()`, `COUNT()`, `AVG()`, `% Share`) paired with a `Graphics2D` horizontal bar chart.

---

## Exception Handling Highlights

- `NumberFormatException` — Non-numeric amounts or Expense IDs.
- `DateTimeParseException` — Malformed or impossible calendar dates (`ResolverStyle.STRICT`).
- `IllegalArgumentException` — Empty titles, zero/negative amounts, length limits, missing category, inverted date/amount ranges.
- `SQLException` — Missing JDBC driver, wrong credentials (Error 1045), unknown database (Error 1049), stopped MySQL server (`08S01`). Translated into clear, credential-safe messages.
- General `Exception` — Final safety net preventing crashes.

---

## Troubleshooting

| Issue | Solution |
|---|---|
| `MySQL Connector/J JDBC driver not found` | Place `mysql-connector-j-*.jar` in `lib/` and run with `-cp "out:lib/*"` (macOS/Linux) or `-cp "out;lib/*"` (Windows). |
| `Could not reach MySQL server at localhost:3306` | Start the MySQL service (e.g., `brew services start mysql` on macOS, `net start MySQL80` on Windows, or `sudo systemctl start mysql` on Linux). |
| `Database 'expense_tracker' does not exist` | Run `database/expense_tracker.sql` in MySQL CLI or MySQL Workbench. |
| `MySQL access denied for user 'root'` | Open **DB Settings** inside ExpenseMate and enter your correct MySQL username and password. |
| `UnsupportedClassVersionError` | Ensure your runtime `java -version` is Java 17 or newer, matching the compiled bytecode. |
