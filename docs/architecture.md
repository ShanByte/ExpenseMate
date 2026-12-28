# SDLC Model & System Architecture Document
## ExpenseMate – Personal Finance, Expense Sharing and Management System

---

## 1. Software Development Life Cycle (SDLC): Incremental Model

ExpenseMate follows the **Incremental Software Development Model**. Rather than building every feature in one monolithic pass before testing, the application was designed, implemented, and verified in **5 working increments**, where each increment produces a usable, testable desktop build:

| Increment | Scope Delivered | Key Files / Tables |
|---|---|---|
| **Increment 1** | Core MySQL database setup, JDBC connection manager, models, and basic expense insertion/viewing | `expense_tracker.sql` (`categories`, `expenses`), `DBConnection`, `BaseEntity`, `Category`, `Expense`, `CategoryDAO`, `ExpenseDAO`, `AddExpense` |
| **Increment 2** | Multi-criteria search/filtering, expense modification, safe confirmation delete, and strict input validation | `ViewExpenses`, `UpdateExpense`, `Validation`, `DatePickerDialog` |
| **Increment 3** | Live Dashboard KPIs, recent transactions, monthly/yearly SQL aggregate analytics, and custom `Graphics2D` bar charts | `Dashboard`, `ExpenseSummary`, `ExpenseSummaryData`, `CategoryBarChartPanel`, `UITheme` |
| **Increment 4** | Expense sharing (equal & custom split), receivables (`Pending`/`Partial`/`Received`), linked expense FK, and per-person history ledger | `receivables`, `receivable_payments`, `Receivable`, `ReceivablePayment`, `ReceivableSummaryData`, `ReceivableDAO`, `ReceivablesPanel`, `SplitExpenseDialog` |
| **Increment 5** | Repayment transaction hardening (`FOR UPDATE`), exact paisa split rounding, true per-person custom split table, `InvalidInputException`, `CrudDAO<T>`, overdue UI highlight, safe migration SQL, automated testing, and SEM/Java docs | `InvalidInputException`, `CrudDAO`, `migrate_v1_to_v2.sql`, `RecordPaymentDialog`, `docs/*` |

### Why Incremental Fits ExpenseMate Better Than Alternatives

| SDLC Model | Why Not Selected for ExpenseMate |
|---|---|
| **Waterfall** | Too rigid; Expense Sharing and Receivables emerged naturally after core Expense CRUD and Dashboard worked cleanly. Late integration would delay testing. |
| **Spiral** | Designed for large, high-budget, risk-heavy enterprise systems requiring repeated formal risk-analysis prototypes — excessive overhead for a single-student mini-project. |
| **V-Model** | Assumes all requirements are frozen upfront before coding; less flexible when adding new modules like `ReceivablesPanel` incrementally. |
| **Agile / Scrum** | Relies on cross-functional teams, sprint ceremonies, Product Owner/Scrum Master roles, and customer feedback loops that do not apply to an individual academic project. |
| **RAD** | Emphasizes rapid GUI-builder code generation and heavy reusable component frameworks, whereas ExpenseMate prioritizes clean hand-written Swing/JDBC code understandable for viva exams. |

---

## 2. System Architecture (5-Layer Desktop Architecture + DAO)

ExpenseMate uses a **5-layer desktop architecture with the Data Access Object (DAO) pattern**.

> **Important Architectural Note:** ExpenseMate does **not** use strict MVC (there is no separate Controller layer routing between Views and Services). GUI panels directly invoke `Validation` and `DAO` classes. This avoids over-engineering while keeping responsibilities cleanly separated for a second-year project.

```text
+----------------------------------------------------------------------+
|  1. PRESENTATION LAYER  (src/gui/)                                   |
|     MainFrame (Sidebar + CardLayout)                                 |
|     Dashboard | AddExpense | ViewExpenses | UpdateExpense            |
|     ExpenseSummary | ReceivablesPanel | CategoryBarChartPanel        |
|     DatePickerDialog | RecordPaymentDialog | SplitExpenseDialog      |
+---------------------------------+------------------------------------+
                                  |  Events & validated data
                                  v
+----------------------------------------------------------------------+
|  2. APPLICATION LOGIC & VALIDATION LAYER  (src/utility/)             |
|     Validation (parsing, ranges, exact split rounding, LIKE escape)  |
|     InvalidInputException (custom field-aware exception)             |
|     UITheme (colors, fonts, currency format, HTML escaping)          |
+---------------------------------+------------------------------------+
                                  |  Clean model objects & commands
                                  v
+----------------------------------------------------------------------+
|  3. DATA ACCESS LAYER  (src/dao/)                                    |
|     CrudDAO<T> (generic interface)                                   |
|     CategoryDAO | ExpenseDAO | ReceivableDAO                         |
|     (PreparedStatement, try-with-resources, JDBC transactions)       |
+---------------------------------+------------------------------------+
                                  |  Populates / reads entities
                                  v
+----------------------------------------------------------------------+
|  4. MODEL LAYER  (src/model/)                                        |
|     BaseEntity (abstract) -> Category, Expense, Receivable,          |
|                              ReceivablePayment                       |
|     Summary DTOs -> ExpenseSummaryData, ReceivableSummaryData        |
+---------------------------------+------------------------------------+
                                  |  Uses connections
                                  v
+----------------------------------------------------------------------+
|  5. DATABASE LAYER  (src/database/ + MySQL Server)                   |
|     DBConnection (DriverManager, env/file config, SHOW TABLES check) |
|     DatabaseConfigDialog (live non-mutating test & save)             |
|     MySQL: expense_tracker (categories, expenses, receivables,       |
|                             receivable_payments)                     |
+----------------------------------------------------------------------+
```

### Layer Responsibilities & Data Flow
1. **User Action → Presentation Layer:** User submits a form, clicks a filter, splits an expense, or records a payment via Swing listeners (`ActionListener`, `ListSelectionListener`, `MouseAdapter`, `DocumentListener`).
2. **Validation Layer:** Raw strings (`JTextField`/`JTextArea`) are strictly parsed into typed Java objects (`BigDecimal`, `LocalDate`, `Integer`) via `Validation`. Any invalid value raises `InvalidInputException`, `NumberFormatException`, or `DateTimeParseException`, caught by the GUI panel to show a plain-English `JOptionPane` without touching MySQL.
3. **DAO Layer:** Accepts validated `model` objects, borrows a JDBC `Connection` from `DBConnection`, executes parameterized SQL (`PreparedStatement`, plus `Statement` only for static `SHOW TABLES`), manages multi-step transactions (`setAutoCommit(false)`, `FOR UPDATE`, `commit`/`rollback`), and maps `ResultSet` rows back into `ArrayList<...>` model collections.
4. **Refresh Propagation:** After any mutating operation (add, update, delete, split, payment, undo), the panel calls `mainFrame.refreshAllViews()` so Dashboard KPIs, tables, charts, and Person History stay synchronized from the actual MySQL state.

### Architectural Styles Assessment (SEM CO 405.3)

| Architectural Style | Implemented in ExpenseMate? | Honest Evidence |
|---|---|---|
| **Data-Centred (Repository)** | **Yes** | All three DAOs (`CategoryDAO`, `ExpenseDAO`, `ReceivableDAO`) operate on one central shared MySQL repository (`expense_tracker`). |
| **Call-and-Return (Layered)** | **Yes** | Control flows via direct method calls down the stack (`Main → MainFrame/GUI → Validation → DAO → DBConnection → MySQL`) and returns model objects / lists. |
| **Data-Flow (Pipe-and-Filter)** | **No** | ExpenseMate does **not** implement independent filter stages connected by data pipes/streams. Logical request/response movement is documented above, not built as a pipe-and-filter runtime architecture. |

### Key Architectural Trade-offs
- **No Connection Pool:** `DBConnection.getConnection()` opens a new TCP connection per query and closes it immediately via `try-with-resources`. Ideal simplicity for a single-user local database, though slower over high-latency remote networks.
- **Synchronous EDT Queries:** Simple and avoids Swing threading bugs; acceptable on `localhost`, though large remote queries would benefit from `SwingWorker`.
- **Denormalized `person_name`:** Stored directly in `receivables` (grouped via `LOWER(TRIM(person_name))`) rather than a separate `people` table — eliminates extra lookup forms for new contacts, with the trade-off that spelling typos (`"Rahul"` vs `"Raahul"`) won't merge automatically.
