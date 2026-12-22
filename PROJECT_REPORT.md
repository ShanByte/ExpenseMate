# COLLEGE MINI-PROJECT REPORT

## 1. Project Title

**ExpenseMate – Personal Expense Tracking and Management System**

*A Standalone Java Desktop Application Developed Using Java, Java Swing, JDBC, MySQL, and SQL*

---

## 2. Abstract

Managing personal finances manually using notebooks or scattered spreadsheets makes it difficult to monitor daily spending, categorize expenses accurately, and analyze monthly financial trends. **ExpenseMate** is a standalone desktop application developed using **Java 17**, **Java Swing**, **JDBC**, and **MySQL** to solve this problem in a simple, reliable, and offline-friendly way.

The application provides an organized graphical interface with sidebar navigation, enabling users to add daily expenses with strict input validation, browse all stored transactions, update existing records, delete unwanted entries with confirmation prompts, perform multi-criteria parameterized searches, and generate monthly and category-wise summaries using SQL aggregate functions (`SUM()`, `COUNT()`, `AVG()`, `GROUP BY`, `ORDER BY`). Category spending distributions are visualized directly with Java's built-in `Graphics2D` API without relying on any third-party charting libraries.

---

## 3. Introduction

Personal expense tracking is an essential habit for students and working individuals alike. With frequent small payments across categories such as food, transport, education, entertainment, shopping, healthcare, and utility bills, it is easy to lose track of how much money is spent in a day or a month.

ExpenseMate demonstrates how core computer engineering subjects—**Object-Oriented Programming (Java)**, **Graphical User Interface Design (Swing)**, and **Database Management Systems (MySQL & SQL via JDBC)**—combine to create a practical, maintainable desktop software solution.

---

## 4. Problem Statement

Traditional manual expense tracking suffers from several limitations:

- High risk of calculation errors when summing daily or monthly expenses manually.
- Difficulty locating specific past transactions without search and filter tools.
- Lack of structured categorization to identify major spending areas.
- Poor data durability and inability to update or delete records cleanly.
- No instant visual overview of daily, monthly, and category-wise expenditure.

There is a need for a lightweight, offline desktop system that stores records persistently in a relational database and provides real-time summaries and strict validation.

---

## 5. Objectives

1. Design a normalized relational MySQL database (`expense_tracker`) with primary key, foreign key, uniqueness, and check constraints.
2. Implement complete **CRUD** operations (Create, Read, Update, Delete) via JDBC using `PreparedStatement`.
3. Provide a clean, responsive Java Swing desktop GUI with sidebar navigation and `CardLayout`.
4. Implement multi-criteria search and filtering (title, ID, category, exact date, date range, amount range).
5. Compute real-time dashboard statistics and monthly expenditure summaries using SQL aggregate functions.
6. Render category-wise spending bar charts using pure Java `Graphics2D`.
7. Enforce strict input validation and meaningful exception handling so invalid inputs or offline database states never crash the application.
8. Demonstrate clear Java OOP concepts in beginner-friendly, readable code.

---

## 6. Scope

**In Scope:**

- Single-user standalone desktop application connected to a local MySQL database.
- Default 8 expense categories (`Food`, `Transport`, `Education`, `Entertainment`, `Shopping`, `Healthcare`, `Bills`, `Other`).
- Full lifecycle management of expense entries (add, view, search/filter, update, delete).
- Live dashboard KPIs, recent transactions, monthly/yearly analysis, and `Graphics2D` bar chart.
- In-app MySQL connection configuration dialog (`DatabaseConfigDialog`).

**Out of Scope:**

- Multi-user authentication, cloud synchronization, web/mobile frontends, REST APIs, or external frameworks/charting libraries.

---

## 7. Hardware Requirements

| Component | Minimum Specification |
|---|---|
| Processor | Dual-core 2.0 GHz or higher |
| RAM | 4 GB (8 GB recommended) |
| Storage | 500 MB free disk space (for JDK, MySQL, and project) |
| Display | 1024 × 680 minimum resolution (1280 × 800+ recommended) |
| Input Devices | Keyboard and Mouse / Trackpad |

---

## 8. Software Requirements

| Software | Version / Details |
|---|---|
| Operating System | Windows 10/11, macOS, or Linux |
| Java Development Kit | JDK 17 or newer |
| Database Server | MySQL Server 8.0+ (5.7+ compatible) |
| JDBC Driver | Official MySQL Connector/J (`mysql-connector-j-*.jar`) |
| Optional SQL Tool | MySQL Workbench or `mysql` CLI |
| IDE / Editor | Any Java IDE (IntelliJ IDEA, Eclipse, VS Code, NetBeans) or Terminal |

---

## 9. Technology Stack

- **Programming Language:** Java (Standard Edition, Java 17+)
- **GUI Framework:** Java Swing (`javax.swing.*`, `java.awt.*`)
- **Charting:** Built-in `java.awt.Graphics2D`
- **Database Connectivity:** JDBC (`java.sql.*`)
- **Database Management System:** MySQL
- **Query Language:** SQL (DDL, DML, Joins, Aggregate Functions)
- **External Library:** Official MySQL Connector/J JDBC driver only

---

## 10. System Architecture

ExpenseMate follows a clean, layered desktop architecture separating presentation, business/validation logic, data access, models, and database connectivity:

```mermaid
flowchart TD
    User["User (Desktop Interaction)"] --> GUI["GUI Layer (Java Swing)\nMainFrame, Dashboard, AddExpense,\nViewExpenses, UpdateExpense, ExpenseSummary"]
    GUI --> Utility["Utility Layer\nValidation, UITheme"]
    GUI --> DAO["DAO Layer (JDBC)\nExpenseDAO, CategoryDAO"]
    DAO --> Model["Model Layer (OOP)\nBaseEntity, Expense, Category,\nExpenseSummaryData"]
    DAO --> DBConn["Database Layer\nDBConnection, DatabaseConfigDialog"]
    DBConn --> MySQL[("MySQL Database\nexpense_tracker\n(categories, expenses)")]
```

**Package Responsibilities:**

- `Main.java` — Launches the GUI on the Swing Event Dispatch Thread (EDT) and checks initial MySQL connectivity.
- `model/` — Encapsulated entity and summary classes (`BaseEntity`, `Category`, `Expense`, `ExpenseSummaryData`).
- `database/` — Centralized JDBC connection management and in-app configuration dialog.
- `dao/` — Parameterized SQL operations using `PreparedStatement` and `try-with-resources`.
- `utility/` — Strict input validation (`Validation`) and consistent Swing styling/formatting (`UITheme`).
- `gui/` — Modular Swing `JPanel` views hosted inside `MainFrame`'s `CardLayout`, plus `CategoryBarChartPanel` and `DatePickerDialog`.

---

## 11. Module Description

### 11.1 Main Dashboard (`Dashboard.java`)
Displays live MySQL statistics: Total Expenses (all-time), Today's Expenses, Current Month's Expenses, Total Transactions, and Highest Spending Category. Shows the 8 most recent transactions (double-click to edit) and a tabbed category breakdown (`Bar Chart` via `Graphics2D` and `Table View`). Includes an offline warning banner with a button to open Database Settings when MySQL is unavailable.

### 11.2 Add Expense (`AddExpense.java`)
Provides a structured entry form with an auto-generated Expense ID preview, Title `JTextField`, Amount `JTextField`, Category `JComboBox<Category>`, Date `JTextField` (`YYYY-MM-DD`) paired with **Today** and modal **Pick Date** controls, and a Description `JTextArea` with a live character counter (`0 / 255`). Validates all fields before inserting via `ExpenseDAO.addExpense()` and displays the MySQL-generated ID upon success.

### 11.3 View All Expenses & Delete (`ViewExpenses.java`)
Displays all database records in a styled `JTable` with columns `Expense ID`, `Title`, `Amount`, `Category`, `Date`, and `Description`. Supports row selection, double-click to edit, manual refresh, and safe deletion guarded by a confirmation dialog displaying the ID, title, amount, and date of the selected record.

### 11.4 Update Expense (`UpdateExpense.java`)
Allows users to select any existing record from an embedded searchable `JTable` or open directly from Dashboard / View Expenses. Auto-populates all fields, keeps Expense ID read-only, validates modified input, updates MySQL via `PreparedStatement`, and triggers a full UI refresh. Also includes **Reset Form** and **Delete Expense** buttons.

### 11.5 Search and Filter (`ViewExpenses.java` + `ExpenseDAO.searchExpenses()`)
Integrated directly above the expense table so filtered results are immediately actionable. Supports searching/filtering by Title (partial `LIKE`), Expense ID (exact numeric match), Category, Exact Date, Date Range (`From`–`To`), and Amount Range (`Min`–`Max`). Includes a **Clear Filters** button and live result count/sum indicator.

### 11.6 Expense Summary (`ExpenseSummary.java`)
Provides Month (`All Months` or January–December) and Year (`All Years` or available DB years) filters. Displays All-Time Expenditure, Monthly/Period Expenditure, Average Daily Expenditure, Highest Spending Category, and Transaction Count. Below the cards, a category breakdown `JTable` (using SQL `SUM()`, `COUNT()`, `AVG()`, `GROUP BY`, `ORDER BY`) sits alongside a `Graphics2D` horizontal bar chart (`CategoryBarChartPanel`).

### 11.7 Money to Receive & Person History (`ReceivablesPanel.java`, `RecordPaymentDialog.java`, `SplitExpenseDialog.java`)
Tracks money lent to or expected back from others separately from personal spending so expense totals remain accurate. Supports **Pending**, **Partial**, and **Received** statuses, overdue detection, transactional partial/full repayment tracking (`receivable_payments`), splitting existing expenses with one or more friends (equal or custom shares), and a dedicated **Person History** ledger showing total lent, total received, remaining balance, every entry given, and every repayment received for any selected person.

### 11.8 Database Configuration (`DatabaseConfigDialog.java`)
Accessible from the sidebar **DB Settings** button or the startup connection prompt. Allows configuring MySQL host, port, database name, username, and password, testing the connection live, and optionally saving settings to `config/db.properties`.

---

## 12. Database Design

**Database Name:** `expense_tracker`

### Table 1: `categories`

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `category_id` | `INT` | `PRIMARY KEY AUTO_INCREMENT` | Unique category identifier |
| `category_name` | `VARCHAR(50)` | `NOT NULL UNIQUE` | Name of the expense category |

Default categories inserted via `INSERT IGNORE`: `Food`, `Transport`, `Education`, `Entertainment`, `Shopping`, `Healthcare`, `Bills`, `Other`.

### Table 2: `expenses`

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `expense_id` | `INT` | `PRIMARY KEY AUTO_INCREMENT` | Unique expense identifier |
| `title` | `VARCHAR(100)` | `NOT NULL` | Short title of the expense |
| `amount` | `DECIMAL(10,2)` | `NOT NULL`, `CHECK (amount > 0)` | Monetary expense value |
| `category_id` | `INT` | `NOT NULL`, `FOREIGN KEY → categories(category_id)` | Linked category (`ON UPDATE CASCADE`, `ON DELETE RESTRICT`) |
| `expense_date` | `DATE` | `NOT NULL` | Date of the expense |
| `description` | `VARCHAR(255)` | `DEFAULT ''` | Optional notes about the expense |

**Indexes:** `idx_expenses_date` on `expenses(expense_date)` and `idx_expenses_category` on `expenses(category_id)`.

### Table 3: `receivables`

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `receivable_id` | `INT` | `PRIMARY KEY AUTO_INCREMENT` | Unique receivable identifier |
| `person_name` | `VARCHAR(100)` | `NOT NULL` | Name of the person who owes money |
| `amount` | `DECIMAL(10,2)` | `NOT NULL`, `CHECK (amount > 0)` | Total amount to receive |
| `received_amount` | `DECIMAL(10,2)` | `NOT NULL DEFAULT 0.00`, `CHECK (0 <= received_amount <= amount)` | Sum of payments received so far |
| `lent_date` | `DATE` | `NOT NULL` | Date money was given / expense split |
| `due_date` | `DATE` | `NULL` | Optional expected repayment date |
| `status` | `ENUM('Pending','Partial','Received')` | `NOT NULL DEFAULT 'Pending'` | Automatically updated from payments |
| `description` | `VARCHAR(255)` | `DEFAULT ''` | Reason or notes |
| `expense_id` | `INT` | `NULL`, `FOREIGN KEY → expenses(expense_id)` (`ON DELETE SET NULL`) | Optional link to a split expense |

### Table 4: `receivable_payments`

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `payment_id` | `INT` | `PRIMARY KEY AUTO_INCREMENT` | Unique repayment identifier |
| `receivable_id` | `INT` | `NOT NULL`, `FOREIGN KEY → receivables(receivable_id)` (`ON DELETE CASCADE`) | Parent receivable entry |
| `payment_amount` | `DECIMAL(10,2)` | `NOT NULL`, `CHECK (payment_amount > 0)` | Amount paid in this installment |
| `payment_date` | `DATE` | `NOT NULL` | Date payment was received |
| `note` | `VARCHAR(255)` | `DEFAULT ''` | Optional payment mode/note |

---

## 13. ER Diagram

```mermaid
erDiagram
    CATEGORIES ||--o{ EXPENSES : categorizes
    EXPENSES ||--o{ RECEIVABLES : "optionally splits into"
    RECEIVABLES ||--o{ RECEIVABLE_PAYMENTS : "settled by"
    CATEGORIES {
        int category_id PK "AUTO_INCREMENT"
        varchar category_name UK "NOT NULL (50)"
    }
    EXPENSES {
        int expense_id PK "AUTO_INCREMENT"
        varchar title "NOT NULL (100)"
        decimal amount "NOT NULL, CHECK > 0 (10,2)"
        int category_id FK "NOT NULL"
        date expense_date "NOT NULL"
        varchar description "DEFAULT '' (255)"
    }
    RECEIVABLES {
        int receivable_id PK "AUTO_INCREMENT"
        varchar person_name "NOT NULL (100)"
        decimal amount "NOT NULL, CHECK > 0 (10,2)"
        decimal received_amount "DEFAULT 0.00 (10,2)"
        date lent_date "NOT NULL"
        date due_date "NULL"
        enum status "Pending | Partial | Received"
        varchar description "DEFAULT '' (255)"
        int expense_id FK "NULL"
    }
    RECEIVABLE_PAYMENTS {
        int payment_id PK "AUTO_INCREMENT"
        int receivable_id FK "NOT NULL"
        decimal payment_amount "NOT NULL, CHECK > 0 (10,2)"
        date payment_date "NOT NULL"
        varchar note "DEFAULT '' (255)"
    }
```

---

## 14. UML Use Case Diagram

```mermaid
flowchart LR
    User(("User"))
    subgraph System["ExpenseMate Desktop Application"]
        UC1["View Dashboard Statistics"]
        UC2["Add New Expense"]
        UC3["View All Expenses"]
        UC4["Search & Filter Expenses"]
        UC5["Update Existing Expense"]
        UC6["Delete Expense"]
        UC7["View Monthly & Category Summary"]
        UC8["Configure MySQL Connection"]
    end
    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC4
    User --> UC5
    User --> UC6
    User --> UC7
    User --> UC8
```

---

## 15. UML Class Diagram

```mermaid
classDiagram
    class BaseEntity {
        <<abstract>>
        -int id
        +getId() int
        +setId(int) void
        +getDisplayLabel()* String
    }
    class Category {
        -String categoryName
        +getCategoryId() int
        +getCategoryName() String
        +toString() String
        +equals(Object) boolean
    }
    class Expense {
        -String title
        -BigDecimal amount
        -int categoryId
        -String categoryName
        -LocalDate expenseDate
        -String description
        +getExpenseId() int
        +getAmount() BigDecimal
        +getExpenseDate() LocalDate
    }
    class ExpenseSummaryData {
        -BigDecimal totalExpenses
        -BigDecimal todayExpenses
        -BigDecimal periodExpenses
        -BigDecimal averageDailyExpense
        -int transactionCount
        -String highestCategory
        -List~CategoryTotal~ categoryTotals
    }
    class DBConnection {
        +getConnection() Connection
        +testConnection() String
        +saveConfiguration(...) void
        +formatSqlError(SQLException) String
    }
    class CategoryDAO {
        +getAllCategories() List~Category~
        +getCategoryById(int) Category
        +ensureDefaultCategories() void
    }
    class ExpenseDAO {
        +addExpense(Expense) int
        +getAllExpenses() List~Expense~
        +getRecentExpenses(int) List~Expense~
        +updateExpense(Expense) boolean
        +deleteExpense(int) boolean
        +searchExpenses(String) List~Expense~
        +searchExpenses(...) List~Expense~
        +getDashboardSummary() ExpenseSummaryData
        +getExpenseSummary(Integer, Integer) ExpenseSummaryData
    }
    class Validation {
        +validateTitle(String) String
        +validateAmount(String) BigDecimal
        +validateAmount(BigDecimal) BigDecimal
        +validateDate(String) LocalDate
        +validateExpense(...) Expense
    }
    BaseEntity <|-- Category
    BaseEntity <|-- Expense
    ExpenseDAO --> DBConnection
    CategoryDAO --> DBConnection
    ExpenseDAO --> Expense
    ExpenseDAO --> ExpenseSummaryData
    CategoryDAO --> Category
```

---

## 16. UML Activity Diagram (Add Expense Workflow)

```mermaid
flowchart TD
    Start(["Open Add Expense"]) --> Input["Enter Title, Amount, Category, Date, Description"]
    Input --> Submit["Click Add Expense"]
    Submit --> Validate{"Validation.validateExpense()"}
    Validate -- "Invalid (Exception)" --> ShowErr["Show Warning JOptionPane\n(Preserve Form Input)"]
    ShowErr --> Input
    Validate -- "Valid Expense Object" --> Insert["ExpenseDAO.addExpense()\nvia PreparedStatement"]
    Insert --> DbCheck{"MySQL Insert Success?"}
    DbCheck -- "SQLException" --> DbErr["Show Credential-Safe Error JOptionPane"]
    DbErr --> Input
    DbCheck -- "Generated ID Returned" --> Success["Show Success JOptionPane with Expense ID"]
    Success --> Refresh["Clear Form & Refresh All Views"]
    Refresh --> End(["Done"])
```

---

## 17. UML Sequence Diagram (Update Expense Flow)

```mermaid
sequenceDiagram
    actor User
    participant View as ViewExpenses
    participant Frame as MainFrame
    participant Update as UpdateExpense
    participant Val as Validation
    participant DAO as ExpenseDAO
    participant DB as MySQL

    User->>View: Double-click expense row
    View->>Frame: openUpdateExpense(selectedExpense)
    Frame->>Update: loadExpenseForEditing(selectedExpense)
    Update-->>User: Form auto-populated with expense fields
    User->>Update: Modify fields & click Save Changes
    Update->>Val: validateExpense(id, title, amount, category, date, desc)
    Val-->>Update: Valid Expense object
    Update->>DAO: updateExpense(updatedExpense)
    DAO->>DB: UPDATE expenses SET ... WHERE expense_id = ?
    DB-->>DAO: Rows affected (1)
    DAO-->>Update: true
    Update->>Frame: refreshAllViews()
    Frame-->>User: Confirmation JOptionPane & refreshed tables/dashboard
```

---

## 18. Implementation Details

- **OOP Concepts Applied:**
  - *Classes & Objects:* Every domain concept, DAO, dialog, and panel is modeled as its own class.
  - *Constructors:* Default, partial, and full parameterized constructors in `Category` and `Expense`.
  - *Encapsulation:* All instance fields are `private` with controlled getter/setter access.
  - *Inheritance:* `BaseEntity` → `Category`, `Expense`; `JPanel` → GUI modules; `JFrame` → `MainFrame`; `JDialog` → `DatabaseConfigDialog`, `DatePickerDialog`.
  - *Method Overloading:* `Validation.validateAmount(String)` / `validateAmount(BigDecimal)`, `Validation.validateExpense(...)`, and `ExpenseDAO.searchExpenses(String)` / full 8-parameter `searchExpenses(...)`.
  - *Collections:* `ArrayList` for query results and `LinkedHashMap` for sidebar navigation buttons.
  - *Event Handling:* `ActionListener`, `ListSelectionListener`, `MouseAdapter` (hover effects & double-click), and `DocumentListener` (description character counter).
- **JDBC Best Practices:**
  - Centralized `DBConnection.getConnection()`.
  - `PreparedStatement` for every parameterized query (prevents SQL injection).
  - `try-with-resources` ensures `Connection`, `PreparedStatement`, and `ResultSet` are closed reliably.
  - `Statement.RETURN_GENERATED_KEYS` retrieves auto-incremented `expense_id` values.
  - Exact monetary storage using `BigDecimal` mapped to MySQL `DECIMAL(10,2)`.
- **Swing Layout Management:**
  - Built strictly with `BorderLayout`, `GridLayout`, `GridBagLayout`, `FlowLayout`, `BoxLayout`, and `CardLayout`. No absolute `setBounds()` layout is used.
  - Launches on the Swing Event Dispatch Thread via `SwingUtilities.invokeLater(...)`.
- **SQL Aggregate Queries:**
  - `SUM(amount)`, `COUNT(*)`, `AVG(amount)`, `COALESCE(...)`, `MIN(expense_date)`, `MAX(expense_date)`, `GROUP BY c.category_id, c.category_name`, `ORDER BY total_spent DESC`.
- **Average Daily Expenditure Formula:**
  - Specific past/future month: `period_total / days_in_month`.
  - Current month: `period_total / days_elapsed_so_far`.
  - All months in a year: `period_total / days_in_year` (or elapsed days if current year).
  - All time: `period_total / days_between_earliest_and_latest_date`.

---

## 19. Exception Handling

| Exception Type | Trigger Scenario | Handling Strategy |
|---|---|---|
| `NumberFormatException` | Non-numeric amount (e.g., `"abc"`) or Expense ID | Caught in form/filter panels; displays clear warning via `JOptionPane` and focuses the field |
| `DateTimeParseException` | Malformed date (`20/12/2026`) or impossible date (`2026-02-30`) | Strict `ResolverStyle.STRICT` parsing; displays format hint in `JOptionPane` |
| `IllegalArgumentException` | Empty title, zero/negative amount, >2 decimals, overflow, length exceeded, inverted range | Caught and explained directly to the user without clearing valid fields |
| `SQLException` | Missing JDBC driver, invalid credentials, missing database, stopped MySQL server | Translated by `DBConnection.formatSqlError()` into user-friendly messages without exposing passwords |
| `Exception` | Unexpected runtime issue | Top-level catch displays an informative error dialog and keeps the application running |

---

## 20. Testing and Results

### 20.1 Compilation & Automated Verification (Executed in Development Environment)

- Full compilation with `javac --release 17 -Xlint:all` succeeded with **0 errors**.
- An automated verification suite tested 35 cases covering:
  - OOP inheritance & model behavior (`BaseEntity`, `Category`, `Expense`, `ExpenseSummaryData`).
  - Input validation & exact exception types (empty title, title > 100 chars, `"abc"` amount, negative/zero amounts, >2 decimal places, overflow amount, `2026-02-30`, malformed date, invalid/negative ID, inverted date/amount ranges, null category, description > 255 chars).
  - Blank optional filter handling returning `null`.
  - Currency & plain amount formatting.
  - Graceful `DBConnection` failure when MySQL driver / server is unavailable (verifying no crash and no credential exposure).
  - Headless `Graphics2D` rendering of `CategoryBarChartPanel` in both empty and populated states.
- **Result:** `35 passed, 0 failed.`

### 20.2 End-to-End Functional Test Checklist (To Run Locally with MySQL)

| # | Test Scenario | Expected Outcome | Status |
|---|---|---|---|
| 1 | Add a valid expense | Row inserted in MySQL; generated ID shown; Dashboard refreshed | Code Ready / Verify with Local MySQL |
| 2 | Add expense with empty title | Warning dialog (`IllegalArgumentException`); not inserted | Verified via Unit Check |
| 3 | Enter alphabets (`abc`) as amount | Warning dialog (`NumberFormatException`); app does not crash | Verified via Unit Check |
| 4 | Enter negative amount (`-50`) | Warning dialog (`Amount must be greater than zero.`) | Verified via Unit Check |
| 5 | Enter zero amount (`0` / `0.00`) | Warning dialog (`Amount must be greater than zero.`) | Verified via Unit Check |
| 6 | View all saved expenses | `JTable` displays actual MySQL records ordered by latest date | Code Ready / Verify with Local MySQL |
| 7 | Update an existing expense | Form auto-populates; updates saved; confirmation shown | Code Ready / Verify with Local MySQL |
| 8 | Delete an expense | Confirmation dialog shown; row removed; tables refreshed | Code Ready / Verify with Local MySQL |
| 9 | Search for existing expense | Matching records returned via `PreparedStatement` `LIKE` | Code Ready / Verify with Local MySQL |
| 10 | Search for nonexistent expense | Table clears; info dialog reports no results found | Code Ready / Verify with Local MySQL |
| 11 | Filter expenses by category | Only records for selected `category_id` shown | Code Ready / Verify with Local MySQL |
| 12 | Filter expenses by date / range | Matching records shown; inverted ranges rejected | Range check verified; DB query ready |
| 13 | View monthly expenditure | Summary cards, table, and `Graphics2D` chart reflect SQL aggregates | Code Ready / Verify with Local MySQL |
| 14 | Start app when MySQL is unavailable | App starts cleanly, shows notice & DB Settings option, offline banner visible | Verified via `DBConnection` offline check |

*(Note: During development, the sandbox environment did not have a reachable MySQL server or the MySQL Connector/J JAR, so live MySQL queries should be executed once locally after importing `database/expense_tracker.sql` and placing `mysql-connector-j-*.jar` in `lib/`.)*

---

## 21. Limitations

- Designed for single-user desktop use without login/password accounts or role-based access.
- Requires a locally running MySQL Server and the official MySQL Connector/J JAR on the runtime classpath.
- Does not include CSV/PDF export, recurring expense automation, or budget alert notifications yet.
- Uses one fixed currency symbol constant (`UITheme.CURRENCY_SYMBOL`, defaulting to `₹`).

---

## 22. Future Scope

- Export expense reports and summaries to CSV or printable PDF documents.
- Add monthly budget limits with visual warning indicators when spending nears the cap.
- Support custom category management (add/rename/remove categories from the GUI).
- Add user login authentication for multi-user household usage.
- Implement recurring expense reminders (e.g., rent, internet bill, subscriptions).

---

## 23. Conclusion

**ExpenseMate** fulfills all objectives of a Second-Year B.Tech Computer Engineering Java mini-project. Built strictly with **Java, Java Swing, JDBC, MySQL, and SQL**, it demonstrates clean object-oriented design, responsive Swing layout management, parameterized JDBC database operations, SQL aggregate analytics, pure `Graphics2D` visualization, strict validation, and resilient exception handling. The application is modular, easy to explain during viva evaluation, and ready for local execution and submission after MySQL database initialization.

---

## 24. References

1. Oracle Java SE 17 Documentation — `javax.swing`, `java.awt.Graphics2D`, `java.sql`, `java.time`: https://docs.oracle.com/en/java/javase/17/docs/api/
2. Oracle JDBC Basics Tutorial: https://docs.oracle.com/javase/tutorial/jdbc/basics/
3. Oracle Java Swing Tutorial: https://docs.oracle.com/javase/tutorial/uiswing/
4. MySQL 8.0 Reference Manual: https://dev.mysql.com/doc/refman/8.0/en/
5. MySQL Connector/J Developer Guide & Downloads: https://dev.mysql.com/downloads/connector/j/
6. Herbert Schildt, *Java: The Complete Reference*, McGraw-Hill Education.
