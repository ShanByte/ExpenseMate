# Software Metrics & Estimation
## ExpenseMate – Personal Finance, Expense Sharing and Management System

> **Transparency Principle:** Every figure below is explicitly labeled as **Measured** (counted directly from actual repository files), **Estimated** (derived via standard SEM formulas), or **Assumed** (input weights/factors required by estimation formulas). No development hours, productivity figures, or cost numbers are fabricated.

---

## 1. Exact Measured Size Metrics (Lines of Code)

Measured directly across `ExpenseMate/src/**/*.java` and `ExpenseMate/database/*.sql`:

| Package / Area | Files | Raw Lines | Code Lines (SLOC) | Comment Lines | Blank Lines |
|---|---:|---:|---:|---:|---:|
| Entry (`src/Main.java`) | 1 | 45 | 32 | 8 | 5 |
| `src/dao/` (`CrudDAO`, `CategoryDAO`, `ExpenseDAO`, `ReceivableDAO`) | 4 | 1,298 | 1,010 | 156 | 132 |
| `src/database/` (`DBConnection`, `DatabaseConfigDialog`) | 2 | 520 | 406 | 52 | 62 |
| `src/gui/` (11 Swing panels, dialogs, chart) | 11 | 4,476 | 3,757 | 210 | 509 |
| `src/model/` (7 entities & summary DTOs) | 7 | 783 | 568 | 62 | 153 |
| `src/utility/` (`InvalidInputException`, `UITheme`, `Validation`) | 3 | 754 | 547 | 129 | 78 |
| **Total Java Source** | **28** | **7,876** | **6,320** | **617** | **939** |
| `database/expense_tracker.sql` | 1 | 90 | — | — | — |
| `database/migrate_v1_to_v2.sql` | 1 | 62 | — | — | — |

- **KLOC (Code lines only, SLOC):** **6.320 KLOC** (*Measured*)
- **KLOC (Raw Java lines):** **7.876 KLOC** (*Measured*)
- **GUI share of Java code lines:** `3,757 / 6,320` = **59.4%** (*Measured* — typical for Swing desktop apps using explicit `GridBagLayout` code rather than drag-and-drop designers).
- **Largest file:** `ReceivablesPanel.java` — **1,157 raw lines** (`1,003` code lines).

---

## 2. Function Point Analysis (FPA)

### Step A: Unadjusted Function Points (UFP)

Counts mapped directly to actual implemented ExpenseMate features (*weights are standard IFPUG average/low academic textbook weights — Assumed*):

| Component Type | Count | Items Mapped to Actual System | Weight | Contribution |
|---|---:|---|---:|---:|
| **EI** (External Inputs) | 9 | Add Expense, Update Expense, Delete Expense, Add/Edit Receivable, Delete Receivable, Record Payment, Undo Payment, Split Expense, Save DB Config | 4 (Avg) | **36** |
| **EO** (External Outputs) | 5 | Dashboard KPI Summary, Monthly/Yearly Summary, `Graphics2D` Bar Chart, Person History Ledger, Confirmation/Validation Dialog Reports | 5 (Avg) | **25** |
| **EQ** (External Inquiries) | 6 | View All Expenses, Multi-filter Expense Search, View/Filter Receivables, Search People List, Test DB Connection, Check Existing Splits | 4 (Avg) | **24** |
| **ILF** (Internal Logical Files) | 4 | MySQL tables: `categories`, `expenses`, `receivables`, `receivable_payments` | 7 (Low) | **28** |
| **EIF** (External Interface Files) | 1 | Local config file: `config/db.properties` | 5 (Low) | **5** |
| **Total UFP** | | | | **118** |

### Step B: Value Adjustment Factor (CAF / VAF)

Using the 14 General System Characteristics ($F_i$, each scored `0–5` — *Assumed for a single-user local desktop app*):

- Data communications: `2`, Distributed processing: `0`, Performance: `2`, Heavily used config: `1`, Transaction rate: `2`, Online data entry: `4`, End-user efficiency: `3`, Online update: `3`, Complex processing: `2`, Reusability: `2`, Installation ease: `1`, Operational ease: `2`, Multiple sites: `0`, Facilitate change: `0`.
- $\sum F_i = 24$
- $\text{CAF} = 0.65 + (0.01 \times 24) = \mathbf{0.89}$

### Step C: Adjusted Function Points

$$\text{FP} = \text{UFP} \times \text{CAF} = 118 \times 0.89 = \mathbf{105.02\text{ FP}}\quad\text{(Estimated)}$$

---

## 3. Size-Oriented Metrics

| Metric | Formula | Value | Label |
|---|---|---:|---|
| Comment Density | `617 / 7,876 × 100%` | **7.83%** | Measured |
| Average Code Lines per Class | `6,320 / 28` | **225.71 LOC/file** | Measured |
| Java SLOC per Function Point | `6,320 / 105.02` | **60.18 SLOC/FP** | Estimated (consistent with typical textbook Java ranges of ~50–65 LOC/FP) |
| Defects Fixed During Audit | Phase 1→2 fixes (rounding, lock order, Test Connection overwrite, LIKE escape, HTML escape, stale header) | **6 key fixes** | Measured from Git/audit |

---

## 4. Effort & Schedule Estimation — Basic COCOMO (Organic Mode)

**Why Organic Mode?** ExpenseMate is a small (< 50 KLOC), familiar-technology desktop project developed in a well-understood environment (`Java + Swing + JDBC + MySQL`).

Standard Basic COCOMO Organic formulas:
- Effort: $E = a \times (\text{KLOC})^b = 2.4 \times (\text{KLOC})^{1.05}$ person-months
- Duration: $D = c \times E^d = 2.5 \times E^{0.38}$ months
- Average Team Size: $P = E / D$ persons

| Basis | KLOC | Effort ($E$) | Duration ($D$) | Avg Staff ($P$) | Label |
|---|---:|---:|---:|---:|---|
| **Code lines only (SLOC)** | 6.320 | **16.63 PM** | **7.28 months** | **2.29** | Estimated (theoretical) |
| Raw Java lines | 7.876 | 20.96 PM | 7.94 months | 2.64 | Estimated (theoretical) |

### Why Academic COCOMO Overestimates This Project (Important Viva Insight!)
Basic COCOMO was calibrated in **1981** on industrial team projects that included formal requirements boards, QA departments, documentation sign-offs, and lower-level languages without modern IDEs, JDK standard libraries, or AI-assisted workflows. For a modern student mini-project, `16.63 PM` reflects the **model's historical baseline overhead**, not actual student coding hours. (Cost estimation in currency is intentionally **not invented** because no salary/billing rate applies to unpaid academic coursework.)

---

## 5. Putnam Resource Allocation Model (Applicability Note)

Putnam's Rayleigh-curve model uses:

$$L = C_k \cdot K^{1/3} \cdot t_d^{4/3}$$

where $L$ is delivered source lines, $K$ is total lifecycle effort (person-years), $t_d$ is development time (years), and $C_k$ is the technology factor.

- **Applicability:** Putnam is designed for **large multi-team, multi-year software projects** (typically > 70 KLOC) to analyze schedule compression trade-offs. At **6.32 KLOC** for a solo academic mini-project, Putnam is **not reliable for numeric prediction**, so no artificial $C_k$ or $K$ estimate is fabricated here.
