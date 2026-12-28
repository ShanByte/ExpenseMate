# ExpenseMate – Personal Finance, Expense Sharing and Management System

*Dual-Subject Academic Project Report — Java Programming & Software Engineering and Modeling (SEM)*  
*Second-Year B.Tech Computer Engineering*

> **Companion Documentation Folder (`docs/`):**
> - [SRS.md](docs/SRS.md) — Formal IEEE-style Software Requirements Specification & RTM
> - [architecture.md](docs/architecture.md) — Incremental SDLC & 5-Layer Architecture
> - [metrics.md](docs/metrics.md) — Exact Measured LOC, FPA, COCOMO & Putnam Notes
> - [testing.md](docs/testing.md) — Complete QA Strategy & `PASS` / `NOT EXECUTED` Test Matrix
> - [java-concepts.md](docs/java-concepts.md) — Java Concept Mapping & Viva Q&A
> - `docs/diagrams/` — 10 editable PlantUML (`.puml`) UML & ER diagram sources

---

## 1. Project Title
**ExpenseMate – Personal Finance, Expense Sharing and Management System**  
Standalone Java 17 desktop application built strictly with **Java Swing/AWT (`Graphics2D`), JDBC, MySQL, and SQL**.

## 2. Abstract
Managing personal expenses and shared bills manually through notebooks or scattered spreadsheets leads to calculation errors, lost records, and confusion over who still owes money. **ExpenseMate** provides an offline, centralized desktop application using **Java 17**, **Java Swing**, **JDBC**, and **MySQL** (`expense_tracker`). Users can record daily expenses with strict input validation, search and filter transactions across multiple criteria, analyze monthly/yearly and category-wise spending via SQL aggregate functions (`SUM`, `COUNT`, `AVG`, `GROUP BY`, `ORDER BY`) and pure `Graphics2D` charts, split shared expenses equally (with exact paisa/cent remainder distribution) or via true per-person custom amounts, and track `Pending`, `Partial`, and `Received` repayments with full per-person ledgers backed by JDBC transactions.

## 3. Introduction
Students and individuals frequently manage dozens of small daily transactions across food, transport, education, bills, and shared group outings. ExpenseMate combines three core Second-Year Computer Engineering domains—**Object-Oriented Programming (Java)**, **GUI Design (Swing/AWT)**, and **Relational Databases & Software Engineering (MySQL/JDBC + SEM)**—into a single maintainable desktop application.

## 4. Problem Statement
Manual tracking creates five practical issues:
1. Arithmetic mistakes in daily, monthly, and category totals.
2. Slow lookup of older transactions without structured filters.
3. No clean visibility into highest-spending categories.
4. Rounding mismatches and forgotten balances when splitting group bills.
5. No persistent audit trail of partial repayments or per-person dues.

## 5. Objectives
1. Build a normalized relational MySQL schema (`categories`, `expenses`, `receivables`, `receivable_payments`) with strict PK, FK, `UNIQUE`, and `CHECK` constraints.
2. Deliver full CRUD, multi-criteria parameterized search, and SQL aggregate analytics.
3. Implement accurate expense splitting (equal remainder distribution + per-person custom amounts) and atomic repayment tracking using JDBC transactions (`FOR UPDATE`, `commit`, `rollback`).
4. Apply core Java OOP principles (`BaseEntity`, `CrudDAO<T>`, `InvalidInputException`, `BigDecimal`, `LocalDate`, `try-with-resources`) in readable student-level code.
5. Produce complete, consistent SEM documentation, editable PlantUML diagrams, honest software metrics, and transparent test results.

## 6. Project Scope
- **In Scope:** Single-user desktop app with local MySQL; 8 default categories; expense CRUD; search/filter; dashboard & monthly/yearly `Graphics2D` analytics; equal & custom expense splitting; `Pending`/`Partial`/`Received` receivables; partial/full repayments & undo; overdue highlighting; per-person ledger; in-app DB configuration & migration script (`migrate_v1_to_v2.sql`).
- **Out of Scope:** Multi-user login, cloud sync, web/mobile clients, REST APIs, external frameworks/ORMs, AI/ML, bank/payment-gateway integration.

## 7. Existing System Study
Commercial tools demonstrate strong personal finance and bill-splitting features:

| Application | Key Capabilities | Platform / Model |
|---|---|---|
| **Splitwise** | Group bill splitting, equal/unequal splits, balances, repayment recording | Web / Mobile (cloud) |
| **Money Manager (Realbyte)** | Daily expense tracking, categories, budgets, visual stats | Mobile (primarily) |
| **Wallet by BudgetBakers** | Expense categorization, bank sync, multi-currency reports | Web / Mobile (cloud) |
| **Monefy** | Fast daily entry, category pie chart, recurring items | Mobile |

**ExpenseMate's Academic Differentiation:** None of these features are globally unique. ExpenseMate's value is **combining personal expense tracking, SQL aggregate analytics, equal/custom expense splitting, partial repayment tracking, and per-person history** inside one **offline, standalone Java 17 + Swing + JDBC + MySQL** desktop codebase without third-party frameworks or cloud dependencies.

## 8. Proposed System
A layered Java desktop application (`MainFrame` sidebar + `CardLayout`) backed by a 4-table InnoDB MySQL database (`expense_tracker`). Personal spending (`expenses`) and money owed back (`receivables` / `receivable_payments`) are separated cleanly so repayments never distort spending reports, while an optional nullable FK (`expense_id`) links split shares back to their source expense.

## 9. Functional Requirements (Summary)
Detailed IDs (`FR-01`–`FR-22`), acceptance criteria, and Requirement Traceability Matrix (RTM) are maintained in [docs/SRS.md](docs/SRS.md):
- Dashboard KPIs & charts (`FR-01`–`FR-02`)
- Expense CRUD (`FR-03`–`FR-06`)
- Multi-criteria parameterized search (`FR-07`)
- Monthly/yearly/category SQL analysis (`FR-08`)
- Equal & custom expense splitting with remainder & duplicate/over-split checks (`FR-09`–`FR-12`)
- Receivables CRUD, statuses, partial/full payments, undo, overdue flags (`FR-13`–`FR-17`)
- Person-wise history ledger (`FR-18`–`FR-19`)
- DB config, non-mutating test connection, table check (`FR-20`–`FR-22`)

## 10. Non-Functional Requirements (Summary)
Full specifications (`NFR-01`–`NFR-10`) are in [docs/SRS.md](docs/SRS.md): security (`PreparedStatement`, wildcard/HTML escaping, gitignored credentials), reliability (offline startup, `try-with-resources`, transactional `commit`/`rollback`), correctness (`BigDecimal`, `ResolverStyle.STRICT`), usability (Swing layout managers, zero `setBounds()`), maintainability (5-layer separation), portability (JDK 17+), and indexed local performance.

## 11. Software Requirements Specification (SRS)
Complete formal IEEE-style SRS with hardware, software, external interfaces, constraints, assumptions, and RTM: see [docs/SRS.md](docs/SRS.md).

## 12. Technology Stack
Java 17 | Java Swing | AWT / `Graphics2D` | JDBC | MySQL Connector/J (`mysql-connector-j-8.4.0.jar`) | MySQL 8.0+ (5.7+ compatible) | SQL | VS Code / Eclipse / IntelliJ | MySQL Workbench / CLI | Git & GitHub | PlantUML / Draw.io.

## 13. SDLC Model and Justification
**Incremental Software Development Model** across **5 increments** (CRUD → Search/Validation → Dashboard/Analytics → Sharing/Receivables → Hardening/Docs). Chosen over Waterfall, Spiral, V-Model, Agile/Scrum, and RAD because features grew sequentially into working, testable builds for a solo student project. Full comparison table: [docs/architecture.md](docs/architecture.md).

## 14. System Architecture
**5-Layer Desktop Architecture + DAO Pattern** (Presentation `gui/`, Validation & Theme `utility/`, Data Access `dao/`, Model `model/`, Database `database/` + MySQL). Deliberately documented as **Layered + DAO** rather than strict MVC (no separate Controller layer). Details & trade-offs: [docs/architecture.md](docs/architecture.md).

## 15. Module Description
1. **Dashboard (`Dashboard.java`):** All-time, today, current month, transaction count, highest category, clickable `Money to Receive` card, top-8 recent transactions (double-click to edit), tabbed `Graphics2D` bar chart & category table, offline warning banner.
2. **Add Expense (`AddExpense.java`):** Auto ID preview, validated fields, modal Swing `DatePickerDialog`, live 255-char counter.
3. **View & Search (`ViewExpenses.java`):** Full `JTable`, multi-criteria `PreparedStatement` search (title, ID, category, exact/range date, amount range), wildcard escaping, **Split Expense**, **Edit**, **Delete** with confirmation.
4. **Update Expense (`UpdateExpense.java`):** Searchable selector table, auto-populated form, validation, reset, and delete.
5. **Expense Summary (`ExpenseSummary.java`):** Month/Year selector, SQL `SUM`/`COUNT`/`AVG`/`GROUP BY`/`ORDER BY` table, average daily spend, and `CategoryBarChartPanel` (`Graphics2D`).
6. **Money to Receive & Person History (`ReceivablesPanel.java`, `RecordPaymentDialog.java`, `SplitExpenseDialog.java`):** 3 tabs (`All Receivables`, `Person History`, `Add / Edit Entry`), `Pending`/`Partial`/`Received` badges, overdue `(!)` highlights, exact equal split & true per-person custom split table, already-split warning, transactional partial/full repayment & undo.
7. **Database Configuration (`DatabaseConfigDialog.java`, `DBConnection.java`):** File/env/defaults precedence, non-mutating **Test Connection**, keep-password toggle, static `SHOW TABLES` check, friendly SQL error formatting (`1045`, `1049`, `1146`, `3819`, `08S01`).

## 16. Database Design
Database: `expense_tracker` (`InnoDB`, `utf8mb4`). Scripts: [database/expense_tracker.sql](database/expense_tracker.sql) (fresh setup, 90 lines) and [database/migrate_v1_to_v2.sql](database/migrate_v1_to_v2.sql) (safe v1→v2 migration, 62 lines).

| Table | Key Columns & Constraints |
|---|---|
| `categories` | `category_id` PK AI, `category_name` UNIQUE NOT NULL (`CHECK` non-blank) |
| `expenses` | `expense_id` PK AI, `title` NOT NULL (`CHECK` non-blank), `amount` `DECIMAL(10,2)` (`CHECK > 0`), `category_id` FK (`ON DELETE RESTRICT`), `expense_date` (indexed), `description` |
| `receivables` | `receivable_id` PK AI, `person_name` NOT NULL (indexed, `CHECK` non-blank), `amount` (`CHECK > 0`), `received_amount` (`CHECK 0..amount`), `lent_date` (indexed), `due_date` (indexed, `CHECK >= lent_date`), `status` `ENUM('Pending','Partial','Received')`, `description`, `expense_id` nullable FK (`ON DELETE SET NULL`) |
| `receivable_payments` | `payment_id` PK AI, `receivable_id` FK (`ON DELETE CASCADE`), `payment_amount` (`CHECK > 0`), `payment_date` (indexed), `note` |

## 17. ER Diagram
Editable PlantUML source: [docs/diagrams/er_diagram.puml](docs/diagrams/er_diagram.puml).

```mermaid
erDiagram
    CATEGORIES ||--o{ EXPENSES : categorizes
    EXPENSES |o--o{ RECEIVABLES : "optionally splits into"
    RECEIVABLES ||--o{ RECEIVABLE_PAYMENTS : "settled by"
    CATEGORIES {
        int category_id PK "AUTO_INCREMENT"
        varchar category_name UK "NOT NULL"
    }
    EXPENSES {
        int expense_id PK "AUTO_INCREMENT"
        varchar title "NOT NULL"
        decimal amount "CHECK > 0"
        int category_id FK "NOT NULL"
        date expense_date "NOT NULL"
        varchar description "DEFAULT ''"
    }
    RECEIVABLES {
        int receivable_id PK "AUTO_INCREMENT"
        varchar person_name "NOT NULL"
        decimal amount "CHECK > 0"
        decimal received_amount "DEFAULT 0.00"
        date lent_date "NOT NULL"
        date due_date "NULL"
        enum status "Pending | Partial | Received"
        int expense_id FK "NULL"
    }
    RECEIVABLE_PAYMENTS {
        int payment_id PK "AUTO_INCREMENT"
        int receivable_id FK "NOT NULL"
        decimal payment_amount "CHECK > 0"
        date payment_date "NOT NULL"
        varchar note "DEFAULT ''"
    }
```

## 18. UML Diagrams (All Editable PlantUML Sources)
All 9 required UML diagrams plus the ER diagram match the actual Phase 2 classes and SQL schema under `docs/diagrams/`:

| Category | Diagram | PlantUML Source |
|---|---|---|
| Structural | Class Diagram | [class_diagram.puml](docs/diagrams/class_diagram.puml) |
| Structural | Object Diagram | [object_diagram.puml](docs/diagrams/object_diagram.puml) |
| Structural | Component Diagram | [component_diagram.puml](docs/diagrams/component_diagram.puml) |
| Structural | Deployment Diagram | [deployment_diagram.puml](docs/diagrams/deployment_diagram.puml) |
| Behavioural | Use Case Diagram | [use_case_diagram.puml](docs/diagrams/use_case_diagram.puml) |
| Behavioural | Activity Diagram (Split Expense) | [activity_diagram.puml](docs/diagrams/activity_diagram.puml) |
| Behavioural | Sequence Diagram (Partial Payment) | [sequence_diagram.puml](docs/diagrams/sequence_diagram.puml) |
| Behavioural | Communication Diagram (Add Expense) | [communication_diagram.puml](docs/diagrams/communication_diagram.puml) |
| Behavioural | State Chart Diagram (Receivable Lifecycle) | [state_chart_diagram.puml](docs/diagrams/state_chart_diagram.puml) |
| Database | Entity Relationship Diagram | [er_diagram.puml](docs/diagrams/er_diagram.puml) |

*(Open any `.puml` file in VS Code PlantUML preview or https://www.plantuml.com/plantuml/ — or recreate in Draw.io directly from these exact definitions.)*

## 19. Testing Strategy
Verification & Validation strategy covering unit, black-box, white-box, integration, system, database, GUI, exception, and offline testing is documented in [docs/testing.md](docs/testing.md).

## 20. Test Cases and Results
- **Compilation:** `javac --release 17` → **PASS** (0 errors; 51 non-blocking `-Xlint:all` warnings: `39 [serial]` + `12 [this-escape]`).
- **Automated Pure-Java Unit Checks (`tests/*.java`):** **73 / 73 PASS** (`VerifyExpenseMate`: 35, `VerifyReceivables`: 21, `VerifyPhase2`: 17) covering models, validation, custom `InvalidInputException`, exact split rounding, duplicate names, `CrudDAO<T>`, SQL `LIKE` escaping, HTML escaping, non-mutating `testConnection()`, error formatting (`1146`/`3819`), and headless `Graphics2D` chart rendering.
- **Live MySQL / Interactive GUI Cases (`TC-28`–`TC-40`):** Honestly marked **NOT EXECUTED** in this sandbox (MySQL Server is not running here). Full reproducible commands and SQL verification script: [docs/testing.md](docs/testing.md).

## 21. Software Metrics and Estimation
Full derivation separating **Measured**, **Estimated**, and **Assumed** figures is in [docs/metrics.md](docs/metrics.md):
- **Measured Java Source:** **28 files**, **7,876 raw lines**, **6,320 code lines (SLOC)**, **617 comment lines**, **939 blank lines** (`6.320 KLOC`).
- **Measured SQL:** `expense_tracker.sql` (90 lines), `migrate_v1_to_v2.sql` (62 lines).
- **Estimated Function Points:** `UFP = 118`, `CAF = 0.89`, **`FP = 105.02`** (`60.18 SLOC/FP`).
- **Theoretical Basic COCOMO (Organic):** `E = 16.63 PM`, `D = 7.28 months`, `P = 2.29` (with discussion explaining why 1981 team-calibrated COCOMO overestimates modern student solo builds).
- **Putnam Model:** Noted as unsuitable for small solo projects (< 70 KLOC); no fabricated numbers.

## 22. SDG Mapping (Honest Evaluation)
- **SDG 12 – Responsible Consumption and Production (Moderate / Indirect):** Helps individuals visualize category-wise spending habits and identify high-expenditure areas so they can make more informed personal consumption choices. It does **not** solve environmental waste or production sustainability directly.
- **SDG 8 – Decent Work and Economic Growth (Minor / Indirect):** Encourages personal financial literacy, accurate calculation of shared expenses, and reliable tracking of owed repayments. It does **not** directly address employment or macroeconomic growth.
- **Measurable Academic Evaluation (No User Surveys Required):** Calculation accuracy (`₹100 ÷ 3` exact sum), search correctness, repayment balance consistency across partial/undo operations, DB integrity via FK/`CHECK` tests, and local response smoothness.

## 23. PO, PSO and SEM Course Outcome Mapping

### 23.1 SEM Course Outcome Mapping (Official Course Outcomes Supplied)

| CO | Official Statement | Status | Evidence in ExpenseMate |
|---|---|---|---|
| **405.1** | Compare software process models and identify applicability. | **Achieved** | [docs/architecture.md](docs/architecture.md) justifies the **Incremental Model** (5 concrete increments) and explicitly compares it against Waterfall, Spiral, V-Model, Agile/Scrum, and RAD with trade-offs. |
| **405.2** | Prepare SRS. | **Achieved** | [docs/SRS.md](docs/SRS.md) provides an IEEE-style SRS with `FR-01`–`FR-22`, `NFR-01`–`NFR-10`, external interfaces, constraints, assumptions, acceptance criteria, and a Requirement Traceability Matrix (RTM). |
| **405.3** | Design data-centred, data-flow and call-and-return architectures. | **Partially Achieved** | Implements **data-centred** (shared MySQL `expense_tracker` DB accessed by all DAOs) and **call-and-return / layered** (`Main → GUI → Validation → DAO → DBConnection`). Does **not** implement a pure pipe-and-filter / data-flow software architecture (data movement is documented logically in `docs/architecture.md`, not built as a standalone DFD/pipe-and-filter system). |
| **405.4** | Design systems using UML. | **Achieved** | 10 editable PlantUML diagrams under `docs/diagrams/`: Class, Object, Component, Deployment, Use Case, Activity, Sequence, Communication, State Chart, and ER — verified against all 27 non-`Main` Java classes and 4 SQL tables. |
| **405.5** | Analyze software metrics and apply estimation models. | **Achieved** *(analytical)* | [docs/metrics.md](docs/metrics.md) reports exact measured LOC (`7,876` raw / `6,320` SLOC), FPA (`UFP=118`, `CAF=0.89`, `FP=105.02`), `60.18 SLOC/FP`, Basic COCOMO Organic (`16.63 PM`, `7.28 months` with honest calibration critique), and Putnam applicability analysis. No invented real-time hours/cost figures are claimed. |

### 23.2 PO1–PO11 and PSO1–PSO3 Mapping

| PO / PSO | Outcome Focus *(Standard NBA Category)* | Demonstrated | Specific Evidence in ExpenseMate | Short Justification |
|---|---|---|---|---|
| **PO1** | Engineering Knowledge | **Yes** | `model/`, `dao/`, `database/expense_tracker.sql`, `Validation.java` | Applies core Java 17 OOP, collections (`ArrayList`, `HashSet`, `LinkedHashMap`), DBMS normalization, SQL aggregates, and JDBC. |
| **PO2** | Problem Analysis | **Yes** | `docs/SRS.md`, `Validation.calculateEqualSplitShares`, `ReceivableDAO.recordPayment` | Analyzes manual tracking errors, equal-split rounding (`₹100 ÷ 3`), `FOR UPDATE` lock ordering, Test Connection overwrite, and `LIKE` wildcard edge cases. |
| **PO3** | Design / Development of Solutions | **Yes** | `docs/architecture.md`, `docs/diagrams/*.puml`, 4-table InnoDB schema, Swing GUI | Designs a 5-layer Data-Centred + Call-and-Return solution with zero `setBounds()` layouts and exact `BigDecimal` handling. |
| **PO4** | Investigation | **Partial** | `tests/*.java` (73/73 PASS), Section 7 study, `docs/testing.md` | Compares 4 existing tools and verifies 73 unit checks; live MySQL cases (`TC-28`–`TC-40`) remain unexecuted in the sandbox. |
| **PO5** | Engineering Tool Usage | **Yes** | JDK 17, Swing/`Graphics2D`, MySQL Connector/J `8.4.0`, Git/GitHub, PlantUML | Appropriately uses standard engineering tools without unnecessary external frameworks. |
| **PO6** | Engineer and Society | **Limited** | Section 22 (SDG 12 & SDG 8) | Indirectly supports personal financial awareness; no user study or societal trial was conducted. |
| **PO7** | Ethics | **Yes** | `.gitignore`, `DBConnection.java`, `UITheme.escapeHtml`, `docs/testing.md` | Protects DB credentials, escapes SQL `LIKE` & Swing HTML strings, avoids fabricated metrics, and reports unexecuted tests honestly. |
| **PO8** | Individual and Teamwork | **Partial (Individual)** | Entire repository, Git history (`shanbyte/ExpenseMate`) | Demonstrates self-directed individual engineering; collaborative teamwork is **not** applicable to a solo project. |
| **PO9** | Communication | **Yes** | `README.md`, `docs/SRS.md`, `docs/java-concepts.md`, `PROJECT_REPORT.md` | Communicates design, requirements, metrics, testing status, and viva explanations clearly with 10 PlantUML diagrams. |
| **PO10** | Project Management | **Partial** | `docs/architecture.md` (5 increments), Git commits | Executed incrementally with version control; no formal Gantt/budget/team-resource tracking was required. |
| **PO11** | Lifelong Learning | **Yes** | `Validation.java` (`ResolverStyle.STRICT`), `ReceivableDAO.java` (`FOR UPDATE`) | Applies modern `java.time`, `BigDecimal` paise arithmetic, and InnoDB row-level transaction locking beyond basic CRUD. |
| **PSO1–PSO3** | Department-Specific Program Outcomes | **Not Verified** | — | Exact department-specific verbatim PSO1–PSO3 wording is not stored in this repository or conversation; align against the official handbook before marking achieved. |

## 24. Limitations
- Single-user desktop app with no login/role-based authentication.
- Requires locally running MySQL Server and `mysql-connector-j-8.4.0.jar` on the classpath.
- Synchronous EDT database queries and per-query TCP connections (suitable for localhost personal datasets, not multi-user/high-latency deployments).
- `person_name` is stored directly in `receivables` (case/space-insensitive grouping, but typos won't auto-merge).
- No CSV/PDF export, monthly budgets, or recurring expense automation yet.
- Default `useSSL=false&allowPublicKeyRetrieval=true` is for **local development only**.

## 25. Future Scope
- Monthly budget limits with utilization % and alert banners.
- CSV/PDF report export (`BufferedWriter`, `JFileChooser`).
- Custom category management screen in the GUI.
- Background `SwingWorker` queries for larger/remote databases.
- Optional user authentication and recurring expense reminders.

## 26. Conclusion
**ExpenseMate** delivers a single, cohesive, reliable desktop application suitable for evaluation in both **Java Programming** and **Software Engineering and Modeling (SEM)**. Built strictly with **Java 17, Swing/`Graphics2D`, JDBC, and MySQL**, it demonstrates clean OOP design, exact financial calculations, parameterized SQL, transactional repayment tracking, honest QA verification, and complete SEM documentation backed by editable PlantUML diagrams.

## 27. References
1. Oracle Java SE 17 API Specification — https://docs.oracle.com/en/java/javase/17/docs/api/
2. Oracle JDBC Basics Tutorial — https://docs.oracle.com/javase/tutorial/jdbc/basics/
3. Oracle Java Swing Tutorial — https://docs.oracle.com/javase/tutorial/uiswing/
4. MySQL 8.0 Reference Manual — https://dev.mysql.com/doc/refman/8.0/en/
5. MySQL Connector/J Documentation — https://dev.mysql.com/downloads/connector/j/
6. Roger S. Pressman & Bruce R. Maxim, *Software Engineering: A Practitioner's Approach*, McGraw-Hill.
7. Ian Sommerville, *Software Engineering*, Pearson Education.
8. IEEE Std 830 / ISO/IEC/IEEE 29148 — Software Requirements Specifications.
9. Splitwise — https://www.splitwise.com/ | Money Manager (Realbyte) — https://www.realbyteapps.com/ | Wallet (BudgetBakers) — https://budgetbakers.com/ | Monefy — https://www.monefy.me/
10. United Nations Sustainable Development Goals (SDG 8 & SDG 12) — https://sdgs.un.org/goals
