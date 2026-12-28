package dao;

import database.DBConnection;
import model.Expense;
import model.ExpenseSummaryData;
import model.ExpenseSummaryData.CategoryTotal;
import utility.Validation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for the 'expenses' table.
 * Implements full CRUD, parameterized search/filtering, and SQL aggregate analytics.
 */
public class ExpenseDAO implements CrudDAO<Expense> {

    @Override
    public int insert(Expense entity) throws SQLException {
        return addExpense(entity);
    }

    @Override
    public Expense findById(int id) throws SQLException {
        return getExpenseById(id);
    }

    @Override
    public List<Expense> findAll() throws SQLException {
        return getAllExpenses();
    }

    @Override
    public boolean update(Expense entity) throws SQLException {
        return updateExpense(entity);
    }

    @Override
    public boolean delete(int id) throws SQLException {
        return deleteExpense(id);
    }

    private static final String BASE_SELECT =
            "SELECT e.expense_id, e.title, e.amount, e.category_id, c.category_name, "
                    + "e.expense_date, e.description "
                    + "FROM expenses e "
                    + "INNER JOIN categories c ON e.category_id = c.category_id ";

    /**
     * Inserts a new expense record into MySQL and assigns its generated ID.
     *
     * @return the auto-generated expense_id from MySQL
     */
    public int addExpense(Expense expense) throws SQLException {
        String sql = "INSERT INTO expenses (title, amount, category_id, expense_date, description) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, expense.getTitle());
            ps.setBigDecimal(2, expense.getAmount());
            ps.setInt(3, expense.getCategoryId());
            ps.setDate(4, Date.valueOf(expense.getExpenseDate()));
            ps.setString(5, expense.getDescription());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Inserting expense failed; no rows were affected.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    expense.setExpenseId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    /**
     * Estimates the next Expense ID for display purposes only.
     * Actual primary key assignment is always handled by MySQL AUTO_INCREMENT.
     */
    public int getNextEstimatedExpenseId() throws SQLException {
        String sql = "SELECT COALESCE(MAX(expense_id), 0) + 1 AS next_id FROM expenses";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("next_id");
            }
        }
        return 1;
    }

    /**
     * Retrieves all expenses ordered by most recent date, then newest ID.
     */
    public List<Expense> getAllExpenses() throws SQLException {
        List<Expense> expenses = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY e.expense_date DESC, e.expense_id DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                expenses.add(mapRowToExpense(rs));
            }
        }
        return expenses;
    }

    /**
     * Retrieves the most recent N expenses for the Dashboard.
     */
    public List<Expense> getRecentExpenses(int limit) throws SQLException {
        List<Expense> expenses = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY e.expense_date DESC, e.expense_id DESC LIMIT ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    expenses.add(mapRowToExpense(rs));
                }
            }
        }
        return expenses;
    }

    /**
     * Retrieves a single expense by its primary key ID.
     */
    public Expense getExpenseById(int expenseId) throws SQLException {
        String sql = BASE_SELECT + "WHERE e.expense_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, expenseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToExpense(rs);
                }
            }
        }
        return null;
    }

    /**
     * Updates an existing expense record in MySQL.
     *
     * @return true if a matching row was updated
     */
    public boolean updateExpense(Expense expense) throws SQLException {
        String sql = "UPDATE expenses "
                + "SET title = ?, amount = ?, category_id = ?, expense_date = ?, description = ? "
                + "WHERE expense_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, expense.getTitle());
            ps.setBigDecimal(2, expense.getAmount());
            ps.setInt(3, expense.getCategoryId());
            ps.setDate(4, Date.valueOf(expense.getExpenseDate()));
            ps.setString(5, expense.getDescription());
            ps.setInt(6, expense.getExpenseId());

            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes an expense record from MySQL by ID.
     *
     * @return true if a row was deleted
     */
    public boolean deleteExpense(int expenseId) throws SQLException {
        String sql = "DELETE FROM expenses WHERE expense_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, expenseId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Overloaded simple search: searches expenses by title keyword.
     */
    public List<Expense> searchExpenses(String titleKeyword) throws SQLException {
        return searchExpenses(null, titleKeyword, null, null, null, null, null, null);
    }

    /**
     * Overloaded full search and filter using parameterized PreparedStatement.
     * Any null or blank criterion is skipped cleanly.
     */
    public List<Expense> searchExpenses(Integer expenseId, String titleKeyword, Integer categoryId,
                                        LocalDate exactDate, LocalDate fromDate, LocalDate toDate,
                                        BigDecimal minAmount, BigDecimal maxAmount) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (expenseId != null) {
            sql.append("AND e.expense_id = ? ");
            params.add(expenseId);
        }
        if (titleKeyword != null && !titleKeyword.trim().isEmpty()) {
            sql.append("AND e.title LIKE ? ESCAPE '\\\\' ");
            params.add("%" + Validation.escapeSqlLikePattern(titleKeyword.trim()) + "%");
        }
        if (categoryId != null && categoryId > 0) {
            sql.append("AND e.category_id = ? ");
            params.add(categoryId);
        }
        if (exactDate != null) {
            sql.append("AND e.expense_date = ? ");
            params.add(Date.valueOf(exactDate));
        }
        if (fromDate != null) {
            sql.append("AND e.expense_date >= ? ");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append("AND e.expense_date <= ? ");
            params.add(Date.valueOf(toDate));
        }
        if (minAmount != null) {
            sql.append("AND e.amount >= ? ");
            params.add(minAmount);
        }
        if (maxAmount != null) {
            sql.append("AND e.amount <= ? ");
            params.add(maxAmount);
        }

        sql.append("ORDER BY e.expense_date DESC, e.expense_id DESC");

        List<Expense> results = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRowToExpense(rs));
                }
            }
        }
        return results;
    }

    /**
     * Loads live summary statistics for the Main Dashboard directly from MySQL.
     */
    public ExpenseSummaryData getDashboardSummary() throws SQLException {
        ExpenseSummaryData data = new ExpenseSummaryData();
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);

        try (Connection conn = DBConnection.getConnection()) {
            // Overall total & transaction count
            String totalsSql = "SELECT COALESCE(SUM(amount), 0) AS total_spent, "
                    + "COUNT(*) AS txn_count FROM expenses";
            try (PreparedStatement ps = conn.prepareStatement(totalsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    data.setTotalExpenses(rs.getBigDecimal("total_spent"));
                    data.setTransactionCount(rs.getInt("txn_count"));
                }
            }

            // Today's spending
            String todaySql = "SELECT COALESCE(SUM(amount), 0) AS today_spent "
                    + "FROM expenses WHERE expense_date = ?";
            try (PreparedStatement ps = conn.prepareStatement(todaySql)) {
                ps.setDate(1, Date.valueOf(today));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        data.setTodayExpenses(rs.getBigDecimal("today_spent"));
                    }
                }
            }

            // Current month's spending
            String monthSql = "SELECT COALESCE(SUM(amount), 0) AS month_spent, COUNT(*) AS month_count "
                    + "FROM expenses WHERE YEAR(expense_date) = ? AND MONTH(expense_date) = ?";
            try (PreparedStatement ps = conn.prepareStatement(monthSql)) {
                ps.setInt(1, currentMonth.getYear());
                ps.setInt(2, currentMonth.getMonthValue());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        data.setPeriodExpenses(rs.getBigDecimal("month_spent"));
                        data.setPeriodTransactionCount(rs.getInt("month_count"));
                    }
                }
            }

            // Category-wise summary (all-time) using SUM, COUNT, AVG, GROUP BY, ORDER BY
            List<CategoryTotal> breakdown = queryCategoryBreakdown(conn, null, null, data.getTotalExpenses());
            data.setCategoryTotals(breakdown);

            if (!breakdown.isEmpty()) {
                CategoryTotal top = breakdown.get(0);
                data.setHighestCategory(top.getCategoryName());
                data.setHighestCategoryAmount(top.getTotalAmount());
            }
        }
        return data;
    }

    /**
     * Loads filtered monthly/yearly expenditure analytics using SQL aggregate functions.
     *
     * @param month 1..12 for a specific month, or null for all months in the selected year
     * @param year  four-digit year, or null for all years
     */
    public ExpenseSummaryData getExpenseSummary(Integer month, Integer year) throws SQLException {
        ExpenseSummaryData data = new ExpenseSummaryData();

        try (Connection conn = DBConnection.getConnection()) {
            // All-time total spending and count
            String allSql = "SELECT COALESCE(SUM(amount), 0) AS total_spent, COUNT(*) AS txn_count FROM expenses";
            try (PreparedStatement ps = conn.prepareStatement(allSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    data.setTotalExpenses(rs.getBigDecimal("total_spent"));
                    data.setTransactionCount(rs.getInt("txn_count"));
                }
            }

            // Period-specific spending & count
            StringBuilder periodSql = new StringBuilder(
                    "SELECT COALESCE(SUM(amount), 0) AS period_spent, COUNT(*) AS period_count "
                            + "FROM expenses WHERE 1=1 ");
            List<Integer> params = new ArrayList<>();
            if (year != null) {
                periodSql.append("AND YEAR(expense_date) = ? ");
                params.add(year);
            }
            if (month != null) {
                periodSql.append("AND MONTH(expense_date) = ? ");
                params.add(month);
            }

            try (PreparedStatement ps = conn.prepareStatement(periodSql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setInt(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        data.setPeriodExpenses(rs.getBigDecimal("period_spent"));
                        data.setPeriodTransactionCount(rs.getInt("period_count"));
                    }
                }
            }

            // Calculate average daily expenditure for the selected period
            int divisorDays = calculateDaysInPeriod(conn, month, year);
            if (divisorDays > 0 && data.getPeriodExpenses().compareTo(BigDecimal.ZERO) > 0) {
                data.setAverageDailyExpense(data.getPeriodExpenses()
                        .divide(BigDecimal.valueOf(divisorDays), 2, RoundingMode.HALF_UP));
            } else {
                data.setAverageDailyExpense(BigDecimal.ZERO);
            }

            // Category-wise breakdown for the selected period
            List<CategoryTotal> breakdown = queryCategoryBreakdown(conn, month, year, data.getPeriodExpenses());
            data.setCategoryTotals(breakdown);

            if (!breakdown.isEmpty()) {
                CategoryTotal top = breakdown.get(0);
                data.setHighestCategory(top.getCategoryName());
                data.setHighestCategoryAmount(top.getTotalAmount());
            }
        }
        return data;
    }

    /**
     * Queries category aggregates using SUM(), COUNT(), AVG(), GROUP BY, ORDER BY.
     */
    private List<CategoryTotal> queryCategoryBreakdown(Connection conn, Integer month, Integer year,
                                                       BigDecimal grandTotal) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT c.category_name, "
                        + "COUNT(e.expense_id) AS txn_count, "
                        + "COALESCE(SUM(e.amount), 0) AS total_spent, "
                        + "COALESCE(AVG(e.amount), 0) AS avg_spent "
                        + "FROM expenses e "
                        + "INNER JOIN categories c ON e.category_id = c.category_id "
                        + "WHERE 1=1 ");
        List<Integer> params = new ArrayList<>();

        if (year != null) {
            sql.append("AND YEAR(e.expense_date) = ? ");
            params.add(year);
        }
        if (month != null) {
            sql.append("AND MONTH(e.expense_date) = ? ");
            params.add(month);
        }

        sql.append("GROUP BY c.category_id, c.category_name ");
        sql.append("ORDER BY total_spent DESC, c.category_name ASC");

        List<CategoryTotal> list = new ArrayList<>();
        double denominator = (grandTotal == null) ? 0.0 : grandTotal.doubleValue();

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setInt(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total_spent");
                    BigDecimal avg = rs.getBigDecimal("avg_spent");
                    if (avg != null) {
                        avg = avg.setScale(2, RoundingMode.HALF_UP);
                    }
                    double pct = (denominator > 0.0 && total != null)
                            ? (total.doubleValue() / denominator) * 100.0 : 0.0;
                    list.add(new CategoryTotal(
                            rs.getString("category_name"),
                            rs.getInt("txn_count"),
                            total,
                            avg,
                            pct
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Determines the number of days for computing Average Daily Expenditure:
     * - Specific past/future month: total days in that month.
     * - Current month: days elapsed up to today.
     * - All months in a specific year: days in year (or elapsed days if current year).
     * - All time: days between earliest recorded expense and today (minimum 1).
     */
    private int calculateDaysInPeriod(Connection conn, Integer month, Integer year) throws SQLException {
        LocalDate today = LocalDate.now();
        if (year != null && month != null) {
            YearMonth ym = YearMonth.of(year, month);
            if (year == today.getYear() && month == today.getMonthValue()) {
                return Math.max(1, today.getDayOfMonth());
            }
            return ym.lengthOfMonth();
        }
        if (year != null) {
            if (year == today.getYear()) {
                return Math.max(1, today.getDayOfYear());
            }
            return LocalDate.of(year, 1, 1).lengthOfYear();
        }

        // All-time span
        String spanSql = "SELECT MIN(expense_date) AS min_date, MAX(expense_date) AS max_date FROM expenses";
        try (PreparedStatement ps = conn.prepareStatement(spanSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Date minSqlDate = rs.getDate("min_date");
                Date maxSqlDate = rs.getDate("max_date");
                if (minSqlDate != null && maxSqlDate != null) {
                    LocalDate start = minSqlDate.toLocalDate();
                    LocalDate end = maxSqlDate.toLocalDate().isAfter(today)
                            ? maxSqlDate.toLocalDate() : today;
                    long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
                    return (int) Math.max(1, days);
                }
            }
        }
        return 0;
    }

    /**
     * Returns all distinct years present in the expenses table (descending).
     */
    public List<Integer> getAvailableYears() throws SQLException {
        List<Integer> years = new ArrayList<>();
        String sql = "SELECT DISTINCT YEAR(expense_date) AS yr FROM expenses ORDER BY yr DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                years.add(rs.getInt("yr"));
            }
        }
        return years;
    }

    /**
     * Helper method mapping a JDBC ResultSet row to an Expense model object.
     */
    private Expense mapRowToExpense(ResultSet rs) throws SQLException {
        Date sqlDate = rs.getDate("expense_date");
        return new Expense(
                rs.getInt("expense_id"),
                rs.getString("title"),
                rs.getBigDecimal("amount"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                (sqlDate == null) ? LocalDate.now() : sqlDate.toLocalDate(),
                rs.getString("description")
        );
    }
}
