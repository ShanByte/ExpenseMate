# Java Concepts Mapping & Viva Preparation Guide
## ExpenseMate – Personal Finance, Expense Sharing and Management System

This guide maps core **Java Programming** syllabus topics directly to actual files, classes, and methods inside ExpenseMate so you can explain every line confidently during practical exams and viva.

---

## 1. Object-Oriented Programming (OOP) Mapping

| Java / OOP Concept | Exact File & Class / Method | How It Is Used | How to Explain in Viva |
|---|---|---|---|
| **Classes & Objects** | All 28 files under `src/` (e.g., `Expense`, `Receivable`, `ExpenseDAO`) | Real-world concepts (expense, category, repayment) and UI panels are modeled as distinct classes instantiated at runtime. | *"Each domain entity and screen has its own class so data and behavior stay organized instead of dumping everything in `Main.java`."* |
| **Encapsulation** | [Expense.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/model/Expense.java), [Receivable.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/model/Receivable.java) | All instance fields are `private`; access goes through getters/setters and helper methods like `getRemainingAmount()`. | *"Private fields prevent external classes from corrupting values directly; we can control reading and writing safely."* |
| **Abstraction** | [BaseEntity.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/model/BaseEntity.java) (`abstract class`, `abstract getDisplayLabel()`) | Captures shared primary-key `id` and forces every entity subclass to define a readable summary label. | *"You cannot create a generic `BaseEntity` object directly—only concrete entities like `Expense` or `Category`."* |
| **Inheritance** | `Category`, `Expense`, `Receivable`, `ReceivablePayment` `extends BaseEntity`; panels `extends JPanel`; `MainFrame extends JFrame`; dialogs `extends JDialog` | Shares `id` getter/setter across models and inherits Swing window/panel capabilities. | *"Inheritance avoids repeating the `id` field in four model classes and lets us build custom panels and dialogs on top of Swing."* |
| **Polymorphism (Overriding)** | `Category.toString()`, `Category.equals()`, `CategoryBarChartPanel.paintComponent(Graphics)`, `StatusBadgeRenderer`, `DueDateCellRenderer` | Customizes how objects display inside `JComboBox` and `JTable`, and draws charts using `Graphics2D`. | *"Swing calls `toString()` on `Category` items and `paintComponent()` on our chart panel; overriding gives custom behavior dynamically."* |
| **Method Overloading** | `Validation.validateAmount(String)` & `(BigDecimal)`; `Validation.validateExpense(...)` (5 vs 6 args); `ExpenseDAO.searchExpenses(String)` vs 8-arg; `DBConnection.testConnection()` vs 5-arg | Provides simple and detailed versions of the same operation with different parameter lists. | *"Overloading gives clean reusable signatures—like calling `testConnection()` for saved settings or passing 5 arguments to test unsaved edits."* |
| **Interfaces & Generics** | [CrudDAO.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/dao/CrudDAO.java) (`interface CrudDAO<T>`), implemented by `ExpenseDAO` and `ReceivableDAO` | Defines a consistent CRUD contract (`insert`, `findById`, `findAll`, `update`, `delete`) parameterized by entity type `T`. | *"Using a generic interface ensures both DAOs follow the same contract while staying strongly typed for `Expense` or `Receivable`."* |
| **Constructors** | Default, partial, and full constructors in `Category`, `Expense`, `Receivable`, `ReceivablePayment`, `InvalidInputException` | Supports constructing empty objects before DB insert or fully populated objects from a JDBC `ResultSet`. | *"Constructor overloading lets us build an object whether or not its database ID already exists."* |

---

## 2. Core Java, Collections, Dates, Exceptions & File Handling

| Concept | Exact File & Method | Purpose |
|---|---|---|
| **Collections (`ArrayList`, `List`, `Set`, `LinkedHashMap`)** | `ExpenseDAO`, `ReceivableDAO` (`ArrayList`), `MainFrame` (`LinkedHashMap<String, JButton>`), `Validation.validateUniquePersonNames` (`HashSet`), `DBConnection.getMissingTables` (`HashSet`) | Stores query rows, preserves sidebar button order, and detects duplicate names / missing tables in $O(1)$ lookup time. |
| **Exact Monetary Math (`BigDecimal`)** | `Expense`, `Receivable`, `Validation.calculateEqualSplitShares` | Avoids `double`/`float` binary rounding errors (uses `long` paise math for exact `₹100 ÷ 3 = 33.34, 33.33, 33.33`). |
| **Strict Date Handling (`LocalDate`, `YearMonth`)** | `Validation.DATE_FORMATTER` (`uuuu-MM-dd`, `ResolverStyle.STRICT`), `DatePickerDialog`, `ExpenseDAO.calculateDaysInPeriod` | Rejects impossible dates like `2026-02-30` and computes leap-year / month lengths accurately. |
| **User-Defined Exception** | [InvalidInputException.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/utility/InvalidInputException.java) (`extends IllegalArgumentException`) | Carries the exact `fieldName` that failed validation while staying compatible with existing `IllegalArgumentException` catches. |
| **Built-in Exception Handling** | `AddExpense`, `UpdateExpense`, `ViewExpenses`, `SplitExpenseDialog`, `RecordPaymentDialog`, `ReceivablesPanel` | Handles `NumberFormatException`, `DateTimeParseException`, `IllegalArgumentException`, `SQLException`, and fallback `Exception` cleanly via `JOptionPane`. |
| **File Handling (`java.nio.file`, `Properties`)** | [DBConnection.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/database/DBConnection.java) (`loadConfiguration`, `saveConfiguration`) | Reads/writes optional `config/db.properties` using `InputStream` / `OutputStream` inside `try-with-resources`. |
| **String Handling & Security Escaping** | `Validation.escapeSqlLikePattern`, `UITheme.escapeHtml`, `split(",")`, `replaceAll("\\s+", " ")` | Normalizes names, splits comma-separated friends, prevents `%`/`_` wildcard surprises, and escapes Swing HTML tags. |

---

## 3. JDBC & MySQL Concepts Mapping

| JDBC Concept | Exact Location | Purpose |
|---|---|---|
| **Driver Loading & `DriverManager`** | `DBConnection.getConnection()` | Loads `com.mysql.cj.jdbc.Driver` with friendly error if JAR is missing; sets 5-second login timeout. |
| **`PreparedStatement`** | 44 usages across `CategoryDAO`, `ExpenseDAO`, `ReceivableDAO` | Parameterized `?` placeholders prevent SQL injection. |
| **`Statement`** | `DBConnection.getMissingTables()` | Safely executes static, parameter-free `SHOW TABLES` SQL to inspect schema completeness. |
| **`ResultSet` & `RETURN_GENERATED_KEYS`** | `ExpenseDAO.addExpense`, `ReceivableDAO.addReceivable`, `recordPayment` | Reads auto-increment primary keys right after `INSERT`. |
| **`try-with-resources`** | 71 blocks across DAOs & `DBConnection` | Guarantees `Connection`, `PreparedStatement`/`Statement`, and `ResultSet` close automatically even when exceptions occur. |
| **Transactions (`commit` / `rollback`)** | `ReceivableDAO.addReceivablesBatch`, `updateReceivable`, `recordPayment`, `deletePayment` | Ensures multi-table changes succeed completely or revert cleanly with zero partial corruption. |
| **Row Locking (`FOR UPDATE`)** | `ReceivableDAO.recordPayment`, `deletePayment` | Locks parent receivable row *before* summing payments so balance checks are atomic. |

---

## 4. Java Swing & AWT (`Graphics2D`) Mapping

- **Containers & Navigation:** `JFrame` (`MainFrame`), `JTabbedPane` (`Dashboard`, `ReceivablesPanel`), `JSplitPane` (`ReceivablesPanel` Person History), `JDialog` (`DatePickerDialog`, `DatabaseConfigDialog`, `RecordPaymentDialog`, `SplitExpenseDialog`), `CardLayout`.
- **Layout Managers (zero `setBounds()`):** `BorderLayout`, `GridBagLayout`, `GridLayout`, `FlowLayout`, `BoxLayout`, `CardLayout`.
- **Input & Display Controls:** `JTextField`, `JPasswordField`, `JTextArea`, `JComboBox` (editable for person autocomplete), `JCheckBox`, `JRadioButton`, `JButton`, `JTable`, `JScrollPane`, `JOptionPane`.
- **Event Handling:** `ActionListener`, `ListSelectionListener`, `MouseAdapter` (double-click to edit/history, hover styles), `DocumentListener` (live 255-char counters & live split previews), `TableModelListener`.
- **Custom 2D Graphics:** [CategoryBarChartPanel.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/gui/CategoryBarChartPanel.java) overrides `paintComponent(Graphics g)`, casts to `Graphics2D`, enables antialiasing, and draws proportional rounded bars without external libraries.
- **Event Dispatch Thread (EDT):** [Main.java](file:///Users/shantanukakad/Documents/ExpenseTracker/ExpenseMate/src/Main.java) launches the GUI via `SwingUtilities.invokeLater(...)`.

---

## 5. Likely Java Viva & Practical Questions (With Model Answers)

1. **Q: Why did you use `BigDecimal` instead of `double` for money?**
   *A:* `double` uses binary floating-point, where values like `0.1 + 0.2` equal `0.30000000000000004`. `BigDecimal` stores exact base-10 decimals matching MySQL `DECIMAL(10,2)`.
2. **Q: How do you handle `₹100` split equally among 3 friends without losing `₹0.01`?**
   *A:* In `Validation.calculateEqualSplitShares()`, we convert the total to integer paise (`10000`), divide (`3333`), take the remainder (`1`), and assign `+1` paisa to the first friend when excluding self (`[33.34, 33.33, 33.33]`), or let the payer absorb it when including self (`[33.33, 33.33]` + `33.34`).
3. **Q: What is the difference between `Statement` and `PreparedStatement`?**
   *A:* `PreparedStatement` precompiles SQL with `?` placeholders so user input is always treated as data (preventing SQL injection). We use `PreparedStatement` for all 44 parameterized queries and plain `Statement` only once for static, parameter-free `SHOW TABLES`.
4. **Q: Why use `try-with-resources` in DAOs?**
   *A:* It automatically closes `Connection`, `PreparedStatement`, and `ResultSet` at the end of the `try` block—even if a `SQLException` happens—preventing resource/connection leaks.
5. **Q: Why is `recordPayment()` wrapped in `setAutoCommit(false)` / `commit()` / `rollback()`?**
   *A:* Recording a payment touches two tables (`INSERT INTO receivable_payments` and `UPDATE receivables`). If the second fails, `rollback()` undoes the first so the database never shows inconsistent totals.
6. **Q: Why does `Validation` use `uuuu-MM-dd` with `ResolverStyle.STRICT` instead of `yyyy-MM-dd`?**
   *A:* Java's default `SMART` resolver silently converts `2026-02-30` to `2026-02-28`. `STRICT` rejects impossible dates and requires `u` (proleptic year) rather than `y`.
7. **Q: Why launch Swing inside `SwingUtilities.invokeLater()`?**
   *A:* Swing components are not thread-safe; creating and updating them on the Event Dispatch Thread (EDT) prevents race conditions and rendering glitches.
8. **Q: What makes your `InvalidInputException` useful?**
   *A:* It is a user-defined exception that stores the offending `fieldName` while extending `IllegalArgumentException`, so UI handlers can display which exact field failed validation without breaking existing catch blocks.

---

## 6. Likely SEM Viva Questions (With Model Answers)

1. **Q: Why did you choose the Incremental SDLC model instead of Waterfall or Agile?**
   *A:* Requirements grew naturally across 5 testable increments (CRUD → Search/Edit → Analytics → Split/Receivables → Hardening/Docs). Waterfall is too rigid; Agile/Scrum assumes a multi-role team.
2. **Q: Is ExpenseMate MVC?**
   *A:* No—it is a **5-layer architecture using the DAO pattern** (`gui`, `utility`, `dao`, `model`, `database`). There is no separate Controller layer.
3. **Q: Why does your Basic COCOMO estimate say 16.63 person-months for a student project?**
   *A:* Basic COCOMO was calibrated on 1981 industrial team projects with full bureaucratic overhead. It measures a theoretical baseline, not actual solo coding hours with modern IDEs and JDK APIs.
4. **Q: How do you handle `ON DELETE` rules differently across your foreign keys?**
   *A:* `RESTRICT` on `expenses → categories` prevents deleting a category still in use; `SET NULL` on `receivables → expenses` keeps friends' debt even if the expense row is deleted; `CASCADE` on `receivable_payments → receivables` removes orphaned payments when a receivable is deleted.
5. **Q: Which tests are `PASS` vs `NOT EXECUTED` and why?**
   *A:* All 73 pure-Java unit/logic checks and compilation passed inside the development sandbox. End-to-end GUI + MySQL tests (`TC-28`–`TC-40`) are honestly marked `NOT EXECUTED` here because MySQL Server wasn't running inside the sandbox; exact local commands are provided in `docs/testing.md`.
