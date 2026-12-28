# Software Requirements Specification (SRS)
## ExpenseMate – Personal Finance, Expense Sharing and Management System

*Structured after IEEE Std 830 / ISO/IEC/IEEE 29148 conventions, scoped appropriately for a Second-Year B.Tech Computer Engineering project.*

---

## 1. Introduction

### 1.1 Purpose
This document specifies the functional, non-functional, interface, hardware, software, and database requirements for **ExpenseMate**. It serves as the baseline reference for implementation, testing, viva defense, and academic evaluation in both **Java Programming** and **Software Engineering and Modeling (SEM)**.

### 1.2 Document Conventions
- **`FR-xx`**: Functional Requirement
- **`NFR-xx`**: Non-Functional Requirement
- **`AC-xx`**: Acceptance Criterion
- All monetary values use exact decimal precision (`DECIMAL(10,2)` / `java.math.BigDecimal`), defaulting to Indian Rupee (`₹`, defined once in `UITheme.CURRENCY_SYMBOL`).

---

## 2. Project Scope & Intended Users

**Scope:** ExpenseMate is a single-user, offline-first Java desktop application connected to a local MySQL database (`expense_tracker`). It manages daily personal expenses, categorisation, multi-criteria search, SQL-based monthly/yearly spending analysis, shared-expense splitting (equal with exact rounding and per-person custom amounts), receivables tracking (`Pending` / `Partial` / `Received`), repayment histories, overdue tracking, and person-wise ledgers.

**Out of Scope:** Multi-user authentication, cloud sync, web/mobile clients, REST APIs, AI/ML predictions, bank/payment-gateway integration.

**Intended Users:** College students, hostel residents, and individuals who want a simple, private desktop tool to record daily spending and track money owed to them by friends.

---

## 3. Overall Description

- **Product Perspective:** Standalone desktop application built strictly with Java 17, Java Swing/AWT (`Graphics2D`), JDBC, and MySQL via MySQL Connector/J.
- **Operating Environment:** Windows 10/11, macOS, or Linux desktop with JRE 17+ and local MySQL Server 8.0+ (5.7+ compatible).
- **Design Constraints:** No external frameworks (Spring, Hibernate, JavaFX) and no third-party charting libraries; pure Swing layouts (no `setBounds()`).

---

## 4. Functional Requirements

| ID | Module | Requirement | Priority | Acceptance Criterion |
|---|---|---|---|---|
| **FR-01** | Dashboard | Display live all-time total, today's total, current month total, total transaction count, highest spending category, and pending money-to-receive summary from MySQL. | High | Values match SQL queries on `expenses` and `receivables`; show `--` with offline banner if MySQL is unreachable. |
| **FR-02** | Dashboard | Display top 8 most recent expenses (newest date, then highest ID) and a category spending breakdown (`Bar Chart` via `Graphics2D` and `Table View`). | High | Double-clicking a recent row opens `UpdateExpense` pre-populated; clicking `Money to Receive` card navigates to `To Receive`. |
| **FR-03** | Expenses | Allow adding an expense with title, positive amount (`≤ 99,999,999.99`, max 2 decimals), category (`categories` table), valid `YYYY-MM-DD` date, and optional description (`≤ 255` chars). | High | Auto-generated `expense_id` is returned via `RETURN_GENERATED_KEYS` and displayed; invalid inputs are rejected with clear messages. |
| **FR-04** | Expenses | Display all expenses in a readable `JTable` ordered by `expense_date DESC, expense_id DESC`, with live record count and total sum. | High | Table refreshes immediately after add/update/delete. |
| **FR-05** | Expenses | Allow updating an existing expense by selecting a row from `ViewExpenses` or `UpdateExpense`'s embedded table. | High | `expense_id` stays read-only; validated edits persist in MySQL and refresh all views. |
| **FR-06** | Expenses | Allow deleting an expense only after explicit user confirmation (`Yes/No` dialog displaying ID, title, amount, date). | High | Row is removed; linked `receivables.expense_id` becomes `NULL` (`ON DELETE SET NULL`) without deleting receivables. |
| **FR-07** | Search | Support filtering expenses by title (literal partial match escaping `%`/`_`/`\`), exact Expense ID, category, exact date, date range (`From`–`To`), and amount range (`Min`–`Max`). | High | Uses parameterized `PreparedStatement`; inverted ranges rejected; empty result displays notice; **Clear Filters** restores all rows. |
| **FR-08** | Analysis | Provide monthly/yearly/all-time expense summaries using SQL `SUM()`, `COUNT()`, `AVG()`, `GROUP BY`, `ORDER BY`. | High | Displays all-time total, period total, average daily spend, highest category, transaction count, breakdown table, and `Graphics2D` chart. |
| **FR-09** | Sharing | Split an existing expense equally across comma-separated friends, optionally including the payer (`friends + 1`), with exact paisa/cent remainder distribution. | High | E.g., `₹100.00 ÷ 3` (exclude self) yields `[33.34, 33.33, 33.33]` summing exactly to `₹100.00`. |
| **FR-10** | Sharing | Split an existing expense using **true per-person custom amounts** via an editable table. | High | Each person can have a distinct positive amount; duplicate names (case/space-insensitive) are rejected. |
| **FR-11** | Sharing | Warn users when an expense already has linked receivables and reject new splits that push combined receivables past `expense.amount`. | High | Amber banner shows already-split and remaining unsplit totals; over-splitting throws `InvalidInputException`. |
| **FR-12** | Sharing | Insert all receivables created by one split atomically inside a JDBC transaction. | High | If any row fails, `conn.rollback()` leaves zero partial rows inserted. |
| **FR-13** | Receivables | Add, view, edit, and delete standalone receivable entries with person name, amount, lent date, optional due date (`≥ lent_date`), and notes. | High | `amount` cannot be updated below `received_amount`; deleting a receivable cascades its payments (`ON DELETE CASCADE`). |
| **FR-14** | Receivables | Automatically maintain receivable status as `Pending` (`received = 0`), `Partial` (`0 < received < amount`), or `Received` (`received = amount`). | High | Color-coded badges render correctly in tables; status recalculates after every payment or undo. |
| **FR-15** | Repayments | Record partial or full repayments against an unsettled receivable with amount, date, and optional note inside a locked JDBC transaction (`FOR UPDATE` before summation). | High | Rejects zero, negative, non-numeric, or overpayment amounts (`> remaining`); inserts row in `receivable_payments` and updates parent balance/status atomically. |
| **FR-16** | Repayments | Support one-click **Mark Received** for the remaining balance and **Undo Selected Payment** (deleting a payment row inside a transaction and recalculating parent status). | Medium | Undoing a payment reverts `Received` → `Partial` or `Pending` accurately. |
| **FR-17** | Receivables | Filter receivables by person name, status (`All`/`Pending`/`Partial`/`Received`), and lent-date range, and visually flag overdue unsettled entries. | Medium | Past `due_date` with `status ≠ Received` displays bold red with `(!)` and increments overdue KPI count. |
| **FR-18** | Person History | Provide a searchable **People Summary** ledger grouped by `LOWER(TRIM(person_name))`, displaying `Total Lent`, `Received`, `Remaining`, and `Overall Status`. | High | Selecting a person displays their complete money-given history (with `[Exp #ID]` links) and repayment history. |
| **FR-19** | Person History | Clear the selected person history pane cleanly if that person's last remaining entry is deleted. | Low | Header resets to `"Select a person to view full history"` with zeroed cards. |
| **FR-20** | DB Config | Read MySQL settings in order: `config/db.properties` → environment variables (`EXPENSEMATE_DB_*`) → localhost defaults, without leaking passwords. | High | Non-empty env var is not masked by an empty `db.password=` line in properties file. |
| **FR-21** | DB Config | Provide an in-app **DB Settings** dialog with non-mutating **Test Connection**, **Save & Connect**, and **"Keep existing configured password"** toggle. | High | Clicking **Test Connection** or **Cancel** never alters active runtime credentials. |
| **FR-22** | DB Health | Detect missing required tables via static parameter-free `Statement` (`SHOW TABLES`) and format common SQL errors (`1045`, `1049`, `1146`, `3819`, `08S01`) safely. | Medium | Passwords never appear in UI messages or logs; Error `1146` references `migrate_v1_to_v2.sql`. |

---

## 5. Non-Functional Requirements

| ID | Category | Requirement |
|---|---|---|
| **NFR-01** | Security | All parameterized SQL queries must use `PreparedStatement` with bound values and `ESCAPE '\\'` for `LIKE` inputs. |
| **NFR-02** | Security | Database passwords must never be hardcoded in committed code, logged, or displayed in error dialogs. `config/db.properties` must be gitignored. |
| **NFR-03** | Reliability | Application must launch cleanly even when MySQL is stopped or MySQL Connector/J is missing, without unhandled crashes. |
| **NFR-04** | Data Integrity | Multi-step payment/split updates must execute inside JDBC transactions (`setAutoCommit(false)`, `commit()`, `rollback()`). |
| **NFR-05** | Data Integrity | Database schema must enforce PKs, FKs, `UNIQUE`, `CHECK` constraints (enforced on MySQL 8.0.16+), and `DECIMAL(10,2)` monetary storage. |
| **NFR-06** | Usability | UI must use Swing layout managers (`BorderLayout`, `GridBagLayout`, `CardLayout`, `GridLayout`, etc.), remain usable down to `1000 × 680`, and escape HTML characters inside Swing HTML labels. |
| **NFR-07** | Maintainability | Source code must separate `model`, `dao`, `database`, `utility`, and `gui` packages, stay Java 17 compatible, and remain readable for a 2nd-year engineering viva. |
| **NFR-08** | Portability | Compiled bytecode (`javac --release 17`) must run on Windows, macOS, and Linux with JDK 17+ and MySQL Connector/J. |
| **NFR-09** | Performance | Single-user local queries on typical personal datasets (hundreds to low thousands of rows) should leverage indexes on `expense_date`, `category_id`, `person_name`, `status`, and `due_date`. |
| **NFR-10** | Resource Hygiene | Every JDBC `Connection`, `PreparedStatement`/`Statement`, and `ResultSet` must be closed via `try-with-resources`. |

---

## 6. External Interface Requirements

- **User Interface:** Single desktop `JFrame` (`1240 × 780`, min `1000 × 680`) with fixed 235px sidebar navigation and `CardLayout` center canvas; modal `JDialog` popups for Date Picker, DB Settings, Record Payment, and Split Expense.
- **Software Interface:** JDBC 4.x API (`java.sql.*`) over `mysql-connector-j-8.4.0.jar` connecting to `jdbc:mysql://<host>:<port>/<dbName>`.
- **File Interface:** Optional `config/db.properties` read/written via `java.util.Properties`.

---

## 7. Hardware & Software Requirements

- **Hardware:** Dual-core 2.0 GHz+ CPU, 4 GB RAM minimum (8 GB recommended), 500 MB free disk, 1024 × 680+ display.
- **Software:** JDK 17+, MySQL Server 8.0+ (5.7+ compatible), `mysql-connector-j-8.4.0.jar`, optional MySQL Workbench / CLI, Git.

---

## 8. System Constraints, Assumptions & Dependencies

- **Constraints:** Strictly Java 17, Swing/AWT, JDBC, MySQL, and SQL (no web/ORM/chart libraries).
- **Assumptions:** Single-user trusted desktop environment; local MySQL service runs on `localhost:3306` by default; `useSSL=false&allowPublicKeyRetrieval=true` is used **only** for local development connections.
- **Dependencies:** Requires official MySQL Connector/J JAR on the runtime classpath (`-cp "out:lib/*"` on macOS/Linux or `-cp "out;lib/*"` on Windows).

---

## 9. Requirement Traceability Matrix (RTM)

| Req ID | Implementing Class(es) / SQL | Verification Reference |
|---|---|---|
| FR-01, FR-02 | `Dashboard`, `CategoryBarChartPanel`, `ExpenseDAO`, `ReceivableDAO` | TC-26, TC-28, TC-32 |
| FR-03 | `AddExpense`, `Validation`, `InvalidInputException`, `ExpenseDAO` | TC-02–TC-10, TC-14, TC-28 |
| FR-04 | `ViewExpenses`, `ExpenseDAO` | TC-28, TC-39 |
| FR-05 | `UpdateExpense`, `Validation`, `ExpenseDAO` | TC-29 |
| FR-06 | `ViewExpenses`, `UpdateExpense`, `ExpenseDAO`, FK `ON DELETE SET NULL` | TC-30 |
| FR-07 | `ViewExpenses`, `Validation.escapeSqlLikePattern`, `ExpenseDAO.searchExpenses` | TC-11–TC-13, TC-22, TC-31 |
| FR-08 | `ExpenseSummary`, `CategoryBarChartPanel`, `ExpenseDAO` | TC-26, TC-32 |
| FR-09–FR-12 | `SplitExpenseDialog`, `Validation.calculateEqualSplitShares`, `ReceivableDAO.addReceivablesBatch` | TC-15–TC-18, TC-33, TC-34 |
| FR-13, FR-14 | `ReceivablesPanel`, `Receivable`, `ReceivableDAO` | TC-19, TC-21, TC-38 |
| FR-15, FR-16 | `RecordPaymentDialog`, `ReceivableDAO.recordPayment`, `deletePayment`, `markFullyReceived` | TC-20, TC-35, TC-36 |
| FR-17–FR-19 | `ReceivablesPanel`, `ReceivableDAO.getPersonBalances`, `DueDateCellRenderer` | TC-37, TC-40 |
| FR-20–FR-22 | `DBConnection`, `DatabaseConfigDialog` | TC-24, TC-25, TC-27, TC-38 |
| NFR-01–NFR-10 | Entire codebase (`src/*`, `database/*.sql`, `.gitignore`) | TC-01, TC-22–TC-27, code audit |
