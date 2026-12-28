# ExpenseMate – Software Testing & Quality Assurance Document

## 1. Testing Strategy Overview

ExpenseMate follows a multi-level testing strategy covering both **Verification** (*"Are we building the product right?"* — code reviews, compiler checks, SQL schema inspection, static analysis) and **Validation** (*"Are we building the right product?"* — functional checks against SRS requirements and user workflows).

| Testing Type | Purpose in ExpenseMate | Execution Status |
|---|---|---|
| **Static / Compiler Check** | Verify Java 17 syntax, imports, package declarations, and types via `javac --release 17` | **PASS** (0 errors) |
| **Unit Testing** | Test `Validation`, `UITheme`, `BaseEntity`/`Category`/`Expense`/`Receivable`/`ReceivablePayment`, `PersonBalance`, `InvalidInputException`, `CrudDAO`, and `DBConnection` error formatting | **PASS** (73/73 automated checks) |
| **Black-Box Testing** | Equivalence partitioning & boundary value analysis on titles, amounts, dates, IDs, splits, and payment amounts | Pure-Java rules **PASS**; GUI+DB end-to-end **NOT EXECUTED** |
| **White-Box Testing** | Branch/path inspection of `calculateEqualSplitShares`, `computeStatus`, `resolveSetting`, `recordPayment` lock order, and `searchExpenses` dynamic SQL building | Core logic verified; live DB rollback paths **NOT EXECUTED** |
| **Integration Testing** | DAO ↔ JDBC ↔ MySQL (`PreparedStatement`, transactions, foreign keys, `CHECK` constraints) | **NOT EXECUTED** (no reachable MySQL in sandbox) |
| **System & GUI Testing** | End-to-end Swing user flows, table selection, double-click editing, `SplitExpenseDialog`, `RecordPaymentDialog`, overdue highlighting | **NOT EXECUTED** (no display/MySQL in sandbox) |
| **Database & Persistence Testing** | `expense_tracker.sql` fresh creation, `migrate_v1_to_v2.sql` safe upgrade, restart persistence, FK `ON DELETE RESTRICT/SET NULL/CASCADE` | **NOT EXECUTED** (requires local MySQL) |
| **Exception & Offline Testing** | Missing driver/offline DB handling, credential-safe messages, `InvalidInputException`, `NumberFormatException`, `DateTimeParseException` | Automated checks **PASS** |

> **Honesty Note:** Only tests actually executed in the development environment are marked **PASS**. All tests requiring a live local MySQL Server or interactive Swing desktop display are explicitly marked **NOT EXECUTED** with exact local verification steps below.

---

## 2. Verification vs. Validation

- **Verification:** `javac --release 17` compilation (0 errors), code audits fixing lock ordering (`FOR UPDATE` before payment summation), non-mutating `testConnection()`, HTML escaping, SQL `LIKE` wildcard escaping, and checking that diagrams/docs match actual class names and SQL schema.
- **Validation:** Confirming that implemented workflows match functional requirements (`FR-01`–`FR-22`) — e.g., `₹100.00 ÷ 3` produces exact shares totaling `₹100.00`, overpayment is blocked, and receivables never inflate personal expense totals.

---

## 3. Automated Unit Test Suites Executed

Three standalone Java console test runners were executed with `java -Djava.awt.headless=true` against `ExpenseMate/out/`:

| Suite | Checks | Passed | Failed | Focus Areas |
|---|---:|---:|---:|---|
| `VerifyExpenseMate` | 35 | 35 | 0 | `BaseEntity`/`Category`/`Expense`, `Validation` boundary checks, `UITheme` formatting, offline `DBConnection`, headless `Graphics2D` chart rendering, `ExpenseSummaryData` null safety |
| `VerifyReceivables` | 21 | 21 | 0 | `Receivable`/`ReceivablePayment`/`PersonBalance`, `Pending`/`Partial`/`Received` transitions, overdue logic, payment/overpayment/due-date validation, Error `1146` message |
| `VerifyPhase2` | 17 | 17 | 0 | Equal-split exact paisa distribution (`100/3`, `200/3`, `100/2+self`, `100/4`), duplicate name rejection, `InvalidInputException`, `CrudDAO<T>`, SQL `LIKE` escaping, HTML escaping, non-mutating `testConnection`, Error `3819`/`1146` |
| **Total** | **73** | **73** | **0** | **100% of executed pure-Java checks passed** |

---

## 4. Detailed Test Case Matrix

| Test ID | Module | Test Scenario | Input | Expected Result | Actual Result | Status |
|---|---|---|---|---|---|---|
| TC-01 | Build | Compile entire project targeting Java 17 | `javac --release 17 ...` | Exit code 0, 0 compile errors | Exit code 0, 0 errors | **PASS** |
| TC-02 | Validation | Reject blank expense title | `"   "` | Throws `InvalidInputException` (`fieldName="Title"`) | Threw `InvalidInputException: Expense title cannot be empty.` | **PASS** |
| TC-03 | Validation | Reject title exceeding 100 chars | `"A".repeat(101)` | Throws `InvalidInputException` | Threw `InvalidInputException` | **PASS** |
| TC-04 | Validation | Reject alphabetic amount | `"abc"` | Throws `NumberFormatException` | Threw `NumberFormatException` | **PASS** |
| TC-05 | Validation | Reject negative amount | `"-50"` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-06 | Validation | Reject zero amount | `"0"`, `"0.00"` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-07 | Validation | Reject >2 decimal places | `"12.345"` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-08 | Validation | Reject amount above `DECIMAL(10,2)` limit | `"100000000.00"` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-09 | Validation | Reject impossible calendar date | `"2026-02-30"` | Throws `DateTimeParseException` | Threw `DateTimeParseException` | **PASS** |
| TC-10 | Validation | Reject malformed date format | `"20/12/2026"` | Throws `DateTimeParseException` | Threw `DateTimeParseException` | **PASS** |
| TC-11 | Validation | Reject invalid / negative Expense ID filter | `"xyz"`, `"-3"` | Throws `NumberFormatException` / `IllegalArgumentException` | Both threw expected exceptions | **PASS** |
| TC-12 | Validation | Reject inverted date range | From `2026-12-20`, To `2026-12-10` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-13 | Validation | Reject inverted amount range | Min `500`, Max `100` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-14 | Validation | Reject description >255 chars | `"X".repeat(256)` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-15 | Split | Exact equal split remainder (exclude self) | `100.00`, 3 friends, `false` | `[33.34, 33.33, 33.33]`, sum=`100.00` | Exact match | **PASS** |
| TC-16 | Split | Exact equal split remainder (200 / 3) | `200.00`, 3 friends, `false` | `[66.67, 66.67, 66.66]`, sum=`200.00` | Exact match | **PASS** |
| TC-17 | Split | Exact equal split (include self) | `100.00`, 2 friends, `true` | `[33.33, 33.33]` (payer absorbs `33.34`) | Exact match | **PASS** |
| TC-18 | Split | Duplicate friend names (case/space insensitive) | `["Amit Sharma", "  amit  sharma "]` | Throws `InvalidInputException` | Threw `InvalidInputException` | **PASS** |
| TC-19 | Receivables | Status computation & overdue detection | `received=0 / 200 / 500`, past due date | `Pending`, `Partial`, `Received`; overdue false once settled | Exact match | **PASS** |
| TC-20 | Receivables | Reject overpayment | Pay `700` when `650` remaining | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-21 | Receivables | Reject due date earlier than lent date | Lent `2026-12-20`, Due `2026-12-10` | Throws `IllegalArgumentException` | Threw `IllegalArgumentException` | **PASS** |
| TC-22 | Security | SQL `LIKE` wildcard escaping | `"100%_a\\b"` | `"100\\%\\_a\\\\b"` | Exact match | **PASS** |
| TC-23 | Security | Swing HTML escaping | `"<b>A & B</b> \"x\" 'y'"` | `"&lt;b&gt;A &amp; B&lt;/b&gt; &quot;x&quot; &#39;y&#39;"` | Exact match | **PASS** |
| TC-24 | DB Config | Non-mutating `testConnection(...)` | Fake host/port/user/secret | Returns error hiding secret; active config unchanged | Exact match | **PASS** |
| TC-25 | DB Error | Friendly formatting for `1146` & `3819` | `SQLException` codes `1146`, `3819` | Mentions `migrate_v1_to_v2.sql` & validation rule | Exact match | **PASS** |
| TC-26 | Chart | Headless `Graphics2D` chart rendering | Empty list & 2-category list | Renders onto `BufferedImage` with no exception | Rendered cleanly | **PASS** |
| TC-27 | Offline | Start when MySQL driver/server unavailable | `DBConnection.testConnection()` | Returns friendly message without crash or password leak | Exact match | **PASS** |
| TC-28 | Expenses DB | Add valid expense via GUI & MySQL | Title `"Lunch"`, Amount `140.00`, Food, today | Inserted with generated ID; Dashboard updated | Not executed in sandbox | **NOT EXECUTED** |
| TC-29 | Expenses DB | Update existing expense | Select row → edit amount to `180.00` | Row updated; Dashboard & Summary refreshed | Not executed in sandbox | **NOT EXECUTED** |
| TC-30 | Expenses DB | Delete expense with confirmation | Select row → click Delete → Yes | Row removed; FK sets linked `receivables.expense_id = NULL` | Not executed in sandbox | **NOT EXECUTED** |
| TC-31 | Search DB | Multi-filter search & nonexistent keyword | Title `"zzz_none"`, category, date range, amount range | Empty result with info dialog; Clear Filters restores all | Not executed in sandbox | **NOT EXECUTED** |
| TC-32 | Summary DB | Monthly & yearly SQL aggregates | Switch Month/Year dropdown | `SUM`, `COUNT`, `AVG`, avg daily, chart match MySQL data | Not executed in sandbox | **NOT EXECUTED** |
| TC-33 | Split DB | Custom per-person split (`250` + `450` on `700`) | Two rows in `SplitExpenseDialog` | Two linked receivables created atomically | Not executed in sandbox | **NOT EXECUTED** |
| TC-34 | Split DB | Already-split warning & over-split rejection | Split same `700` expense again | Amber banner shown; total > `700` blocked | Not executed in sandbox | **NOT EXECUTED** |
| TC-35 | Payment DB | Record partial then full repayment | `300` then `400` on `700` entry | Status transitions `Pending` → `Partial` → `Received` | Not executed in sandbox | **NOT EXECUTED** |
| TC-36 | Payment DB | Undo payment & rollback verification | Undo `400` payment | Status reverts `Received` → `Partial`, balance `400.00` | Not executed in sandbox | **NOT EXECUTED** |
| TC-37 | Person DB | Person History ledger & delete last entry | Select person → delete only entry | Header resets cleanly (no stale name) | Not executed in sandbox | **NOT EXECUTED** |
| TC-38 | DB Schema | Fresh install & `v1 -> v2` migration | `expense_tracker.sql`, `migrate_v1_to_v2.sql` | All 4 tables created; existing data preserved | Not executed in sandbox | **NOT EXECUTED** |
| TC-39 | Persistence | Restart application after adding records | Close app → relaunch `java -cp "out:lib/*" Main` | All expenses, splits, and payments persist | Not executed in sandbox | **NOT EXECUTED** |
| TC-40 | GUI | Overdue row highlight | Unpaid receivable with past `due_date` | Due date cell highlighted bold red with `(!)` | Not executed in sandbox | **NOT EXECUTED** |

---

## 5. How to Execute Remaining Live MySQL Tests Locally

1. Start MySQL:
   - macOS: `brew services start mysql`
   - Windows: `net start MySQL80`
   - Linux: `sudo systemctl start mysql`
2. Initialize or upgrade the schema:
   - Fresh DB: `mysql -u root < database/expense_tracker.sql`
   - Existing v1 DB: `mysql -u root < database/migrate_v1_to_v2.sql`
3. Launch ExpenseMate from `ExpenseMate/`:
   - macOS / Linux: `java -cp "out:lib/*" Main`
   - Windows: `java -cp "out;lib/*" Main`
4. Walk through **TC-28 through TC-40** in order and record `PASS` / `FAIL` with screenshots for your final college submission binder.

---

## 6. Software Quality Attributes Evaluated

| Quality Attribute | How ExpenseMate Addresses It |
|---|---|
| **Reliability** | Offline startup handling, `try-with-resources` (71 blocks), transactional `commit`/`rollback` on multi-step writes, `FOR UPDATE` row locking |
| **Correctness** | Exact `BigDecimal` money math, integer paise remainder split distribution, `ResolverStyle.STRICT` calendar parsing, DB `CHECK` constraints |
| **Usability** | Sidebar + `CardLayout`, color-coded status badges, overdue `(!)` alerts, modal calendar picker, live character counters, plain-English error dialogs |
| **Maintainability** | 5-layer separation (`model`, `dao`, `database`, `utility`, `gui`), generic `CrudDAO<T>`, centralized `UITheme` and `Validation` |
| **Security** | 44 `PreparedStatement` usages, wildcard escaping, HTML escaping, `.gitignore` excluding `config/db.properties`, credential-safe error messages |
| **Performance** | Indexed MySQL columns (`expense_date`, `category_id`, `person_name`, `status`, `due_date`); sufficient for single-user desktop datasets |
