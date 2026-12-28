package dao;

import database.DBConnection;
import model.Receivable;
import model.ReceivablePayment;
import model.ReceivableSummaryData;
import model.ReceivableSummaryData.PersonBalance;
import utility.Validation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for 'receivables' and 'receivable_payments' tables.
 * Uses JDBC transactions (commit/rollback) when recording or removing payments
 * so totals and Pending/Partial/Received statuses always stay consistent.
 */
public class ReceivableDAO implements CrudDAO<Receivable> {

    @Override
    public int insert(Receivable entity) throws SQLException {
        return addReceivable(entity);
    }

    @Override
    public Receivable findById(int id) throws SQLException {
        return getReceivableById(id);
    }

    @Override
    public List<Receivable> findAll() throws SQLException {
        return searchReceivables(null, "All", null, null);
    }

    @Override
    public boolean update(Receivable entity) throws SQLException {
        return updateReceivable(entity);
    }

    @Override
    public boolean delete(int id) throws SQLException {
        return deleteReceivable(id);
    }

    private static final String BASE_SELECT =
            "SELECT r.receivable_id, r.person_name, r.amount, r.received_amount, "
                    + "r.lent_date, r.due_date, r.status, r.description, r.expense_id, "
                    + "e.title AS expense_title "
                    + "FROM receivables r "
                    + "LEFT JOIN expenses e ON r.expense_id = e.expense_id ";

    /**
     * Inserts a new receivable entry into MySQL.
     */
    public int addReceivable(Receivable r) throws SQLException {
        String sql = "INSERT INTO receivables "
                + "(person_name, amount, received_amount, lent_date, due_date, status, description, expense_id) "
                + "VALUES (?, ?, 0.00, ?, ?, 'Pending', ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, r.getPersonName());
            ps.setBigDecimal(2, r.getAmount());
            ps.setDate(3, Date.valueOf(r.getLentDate()));
            if (r.getDueDate() != null) {
                ps.setDate(4, Date.valueOf(r.getDueDate()));
            } else {
                ps.setNull(4, Types.DATE);
            }
            ps.setString(5, r.getDescription());
            if (r.getExpenseId() != null && r.getExpenseId() > 0) {
                ps.setInt(6, r.getExpenseId());
            } else {
                ps.setNull(6, Types.INTEGER);
            }

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Adding receivable failed; no rows were affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    r.setReceivableId(generatedId);
                    return generatedId;
                }
            }
        }
        return -1;
    }

    /**
     * Inserts multiple receivables in a single JDBC transaction (used for splitting an expense).
     */
    public List<Integer> addReceivablesBatch(List<Receivable> list) throws SQLException {
        List<Integer> generatedIds = new ArrayList<>();
        String sql = "INSERT INTO receivables "
                + "(person_name, amount, received_amount, lent_date, due_date, status, description, expense_id) "
                + "VALUES (?, ?, 0.00, ?, ?, 'Pending', ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                for (Receivable r : list) {
                    ps.setString(1, r.getPersonName());
                    ps.setBigDecimal(2, r.getAmount());
                    ps.setDate(3, Date.valueOf(r.getLentDate()));
                    if (r.getDueDate() != null) {
                        ps.setDate(4, Date.valueOf(r.getDueDate()));
                    } else {
                        ps.setNull(4, Types.DATE);
                    }
                    ps.setString(5, r.getDescription());
                    if (r.getExpenseId() != null && r.getExpenseId() > 0) {
                        ps.setInt(6, r.getExpenseId());
                    } else {
                        ps.setNull(6, Types.INTEGER);
                    }
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            int id = keys.getInt(1);
                            r.setReceivableId(id);
                            generatedIds.add(id);
                        }
                    }
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return generatedIds;
    }

    /**
     * Updates an existing receivable while ensuring total amount >= already received amount.
     */
    public boolean updateReceivable(Receivable r) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal currentReceived = getTotalPaymentsForReceivable(conn, r.getReceivableId());
                if (r.getAmount().compareTo(currentReceived) < 0) {
                    throw new IllegalArgumentException(
                            "Total amount cannot be less than already received amount ("
                                    + currentReceived + "). Delete a payment first if needed.");
                }
                String newStatus = Receivable.computeStatus(r.getAmount(), currentReceived);

                String sql = "UPDATE receivables "
                        + "SET person_name = ?, amount = ?, received_amount = ?, lent_date = ?, "
                        + "due_date = ?, status = ?, description = ?, expense_id = ? "
                        + "WHERE receivable_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, r.getPersonName());
                    ps.setBigDecimal(2, r.getAmount());
                    ps.setBigDecimal(3, currentReceived);
                    ps.setDate(4, Date.valueOf(r.getLentDate()));
                    if (r.getDueDate() != null) {
                        ps.setDate(5, Date.valueOf(r.getDueDate()));
                    } else {
                        ps.setNull(5, Types.DATE);
                    }
                    ps.setString(6, newStatus);
                    ps.setString(7, r.getDescription());
                    if (r.getExpenseId() != null && r.getExpenseId() > 0) {
                        ps.setInt(8, r.getExpenseId());
                    } else {
                        ps.setNull(8, Types.INTEGER);
                    }
                    ps.setInt(9, r.getReceivableId());

                    int updated = ps.executeUpdate();
                    conn.commit();
                    return updated > 0;
                }
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Deletes a receivable and cascades to its payment history rows.
     */
    public boolean deleteReceivable(int receivableId) throws SQLException {
        String sql = "DELETE FROM receivables WHERE receivable_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, receivableId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Records a partial or full payment atomically inside a JDBC transaction,
     * recalculating received_amount and updating status (Pending/Partial/Received).
     */
    public int recordPayment(int receivableId, BigDecimal paymentAmount,
                             LocalDate paymentDate, String note) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Lock parent receivable row FIRST before summing existing payments
                BigDecimal totalAmount;
                String checkSql = "SELECT amount FROM receivables WHERE receivable_id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setInt(1, receivableId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Receivable record #" + receivableId + " was not found.");
                        }
                        totalAmount = rs.getBigDecimal("amount");
                    }
                }
                BigDecimal alreadyReceived = getTotalPaymentsForReceivable(conn, receivableId);

                BigDecimal remaining = totalAmount.subtract(alreadyReceived);
                if (paymentAmount.compareTo(remaining) > 0) {
                    throw new IllegalArgumentException(
                            "Payment exceeds remaining balance of " + remaining + ".");
                }

                // Insert payment record
                int paymentId = -1;
                String insertSql = "INSERT INTO receivable_payments "
                        + "(receivable_id, payment_amount, payment_date, note) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, receivableId);
                    ps.setBigDecimal(2, paymentAmount);
                    ps.setDate(3, Date.valueOf(paymentDate));
                    ps.setString(4, (note == null) ? "" : note.trim());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            paymentId = keys.getInt(1);
                        }
                    }
                }

                // Recalculate & update receivable status
                recalculateReceivableStatus(conn, receivableId, totalAmount);

                conn.commit();
                return paymentId;
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Convenience helper that marks the entire remaining balance as received on the given date.
     */
    public void markFullyReceived(int receivableId, LocalDate receivedDate, String note) throws SQLException {
        Receivable r = getReceivableById(receivableId);
        if (r == null) {
            throw new SQLException("Receivable #" + receivableId + " was not found.");
        }
        BigDecimal remaining = r.getRemainingAmount();
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        recordPayment(receivableId, remaining, receivedDate,
                (note == null || note.isBlank()) ? "Full settlement" : note);
    }

    /**
     * Deletes a single payment entry and recalculates the parent receivable's balance & status.
     */
    public boolean deletePayment(int paymentId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int receivableId = -1;
                String findSql = "SELECT receivable_id FROM receivable_payments WHERE payment_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(findSql)) {
                    ps.setInt(1, paymentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            receivableId = rs.getInt("receivable_id");
                        }
                    }
                }
                if (receivableId <= 0) {
                    conn.rollback();
                    return false;
                }

                // Lock parent receivable row before deleting payment & recalculating
                BigDecimal totalAmount = BigDecimal.ZERO;
                String amtSql = "SELECT amount FROM receivables WHERE receivable_id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(amtSql)) {
                    ps.setInt(1, receivableId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            totalAmount = rs.getBigDecimal("amount");
                        }
                    }
                }

                String delSql = "DELETE FROM receivable_payments WHERE payment_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(delSql)) {
                    ps.setInt(1, paymentId);
                    ps.executeUpdate();
                }

                recalculateReceivableStatus(conn, receivableId, totalAmount);

                conn.commit();
                return true;
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private BigDecimal getTotalPaymentsForReceivable(Connection conn, int receivableId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(payment_amount), 0) AS paid FROM receivable_payments WHERE receivable_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, receivableId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("paid");
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private void recalculateReceivableStatus(Connection conn, int receivableId, BigDecimal totalAmount)
            throws SQLException {
        BigDecimal totalPaid = getTotalPaymentsForReceivable(conn, receivableId);
        String newStatus = Receivable.computeStatus(totalAmount, totalPaid);
        String updateSql = "UPDATE receivables SET received_amount = ?, status = ? WHERE receivable_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setBigDecimal(1, totalPaid);
            ps.setString(2, newStatus);
            ps.setInt(3, receivableId);
            ps.executeUpdate();
        }
    }

    /**
     * Retrieves a single receivable by ID.
     */
    public Receivable getReceivableById(int receivableId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.receivable_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, receivableId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapReceivable(rs);
                }
            }
        }
        return null;
    }

    /**
     * Retrieves all existing receivable entries linked to a specific expense ID.
     * Used by SplitExpenseDialog to warn about and prevent accidental over-splitting.
     */
    public List<Receivable> getReceivablesForExpense(int expenseId) throws SQLException {
        String sql = BASE_SELECT + "WHERE r.expense_id = ? ORDER BY r.receivable_id ASC";
        List<Receivable> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expenseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReceivable(rs));
                }
            }
        }
        return list;
    }

    /**
     * Searches receivables by person keyword, status, and optional lent-date range.
     */
    public List<Receivable> searchReceivables(String personKeyword, String statusFilter,
                                              LocalDate fromDate, LocalDate toDate) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (personKeyword != null && !personKeyword.trim().isEmpty()) {
            sql.append("AND r.person_name LIKE ? ESCAPE '\\\\' ");
            params.add("%" + Validation.escapeSqlLikePattern(personKeyword.trim()) + "%");
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"All".equalsIgnoreCase(statusFilter)) {
            sql.append("AND r.status = ? ");
            params.add(statusFilter);
        }
        if (fromDate != null) {
            sql.append("AND r.lent_date >= ? ");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append("AND r.lent_date <= ? ");
            params.add(Date.valueOf(toDate));
        }

        sql.append("ORDER BY FIELD(r.status, 'Pending', 'Partial', 'Received'), r.lent_date DESC, r.receivable_id DESC");

        List<Receivable> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReceivable(rs));
                }
            }
        }
        return list;
    }

    /**
     * Retrieves all receivables for a specific person (case-insensitive match).
     */
    public List<Receivable> getReceivablesByPerson(String personName) throws SQLException {
        String sql = BASE_SELECT + "WHERE LOWER(r.person_name) = LOWER(?) "
                + "ORDER BY r.lent_date DESC, r.receivable_id DESC";
        List<Receivable> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, personName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReceivable(rs));
                }
            }
        }
        return list;
    }

    /**
     * Retrieves the complete payment history received from a specific person.
     */
    public List<ReceivablePayment> getPaymentsByPerson(String personName) throws SQLException {
        String sql = "SELECT p.payment_id, p.receivable_id, p.payment_amount, p.payment_date, p.note, "
                + "r.person_name, r.description AS receivable_desc "
                + "FROM receivable_payments p "
                + "INNER JOIN receivables r ON p.receivable_id = r.receivable_id "
                + "WHERE LOWER(r.person_name) = LOWER(?) "
                + "ORDER BY p.payment_date DESC, p.payment_id DESC";
        List<ReceivablePayment> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, personName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPayment(rs));
                }
            }
        }
        return list;
    }

    /**
     * Retrieves payment history for a single receivable entry.
     */
    public List<ReceivablePayment> getPaymentsForReceivable(int receivableId) throws SQLException {
        String sql = "SELECT p.payment_id, p.receivable_id, p.payment_amount, p.payment_date, p.note, "
                + "r.person_name, r.description AS receivable_desc "
                + "FROM receivable_payments p "
                + "INNER JOIN receivables r ON p.receivable_id = r.receivable_id "
                + "WHERE p.receivable_id = ? "
                + "ORDER BY p.payment_date DESC, p.payment_id DESC";
        List<ReceivablePayment> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, receivableId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPayment(rs));
                }
            }
        }
        return list;
    }

    /**
     * Returns aggregated balances grouped by person name for the Person History ledger.
     */
    public List<PersonBalance> getPersonBalances(String searchKeyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT MAX(person_name) AS display_name, "
                        + "COUNT(*) AS entry_count, "
                        + "COALESCE(SUM(amount), 0) AS total_lent, "
                        + "COALESCE(SUM(received_amount), 0) AS total_received, "
                        + "MAX(lent_date) AS last_lent_date, "
                        + "SUM(CASE WHEN status <> 'Received' AND due_date IS NOT NULL "
                        + "AND due_date < CURDATE() THEN 1 ELSE 0 END) AS overdue_count "
                        + "FROM receivables ");
        boolean hasFilter = (searchKeyword != null && !searchKeyword.trim().isEmpty());
        if (hasFilter) {
            sql.append("WHERE person_name LIKE ? ESCAPE '\\\\' ");
        }
        sql.append("GROUP BY LOWER(TRIM(person_name)) ");
        sql.append("ORDER BY (SUM(amount) - SUM(received_amount)) DESC, display_name ASC");

        List<PersonBalance> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hasFilter) {
                ps.setString(1, "%" + Validation.escapeSqlLikePattern(searchKeyword.trim()) + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date lastDate = rs.getDate("last_lent_date");
                    list.add(new PersonBalance(
                            rs.getString("display_name"),
                            rs.getInt("entry_count"),
                            rs.getBigDecimal("total_lent"),
                            rs.getBigDecimal("total_received"),
                            (lastDate == null) ? null : lastDate.toLocalDate(),
                            rs.getInt("overdue_count")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Returns distinct person names for dropdown autocomplete suggestions.
     */
    public List<String> getAllPersonNames() throws SQLException {
        String sql = "SELECT MAX(person_name) AS display_name "
                + "FROM receivables "
                + "GROUP BY LOWER(TRIM(person_name)) "
                + "ORDER BY display_name ASC";
        List<String> names = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                names.add(rs.getString("display_name"));
            }
        }
        return names;
    }

    /**
     * Returns overall receivables summary metrics for Dashboard and Receivables KPI cards.
     */
    public ReceivableSummaryData getSummary() throws SQLException {
        ReceivableSummaryData data = new ReceivableSummaryData();
        String sql = "SELECT "
                + "COALESCE(SUM(amount), 0) AS total_lent, "
                + "COALESCE(SUM(received_amount), 0) AS total_received, "
                + "COALESCE(SUM(amount - received_amount), 0) AS total_pending, "
                + "SUM(CASE WHEN status = 'Pending' THEN 1 ELSE 0 END) AS pending_cnt, "
                + "SUM(CASE WHEN status = 'Partial' THEN 1 ELSE 0 END) AS partial_cnt, "
                + "SUM(CASE WHEN status = 'Received' THEN 1 ELSE 0 END) AS received_cnt, "
                + "SUM(CASE WHEN status <> 'Received' AND due_date IS NOT NULL "
                + "AND due_date < CURDATE() THEN 1 ELSE 0 END) AS overdue_cnt, "
                + "COUNT(DISTINCT CASE WHEN status <> 'Received' "
                + "THEN LOWER(TRIM(person_name)) END) AS active_people "
                + "FROM receivables";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                data.setTotalLentAmount(rs.getBigDecimal("total_lent"));
                data.setTotalReceivedAmount(rs.getBigDecimal("total_received"));
                data.setTotalPendingAmount(rs.getBigDecimal("total_pending"));
                data.setPendingCount(rs.getInt("pending_cnt"));
                data.setPartialCount(rs.getInt("partial_cnt"));
                data.setReceivedCount(rs.getInt("received_cnt"));
                data.setOverdueCount(rs.getInt("overdue_cnt"));
                data.setActivePeopleCount(rs.getInt("active_people"));
            }
        }
        return data;
    }

    private Receivable mapReceivable(ResultSet rs) throws SQLException {
        Date lent = rs.getDate("lent_date");
        Date due = rs.getDate("due_date");
        int expId = rs.getInt("expense_id");
        Integer expenseIdObj = rs.wasNull() ? null : expId;

        return new Receivable(
                rs.getInt("receivable_id"),
                rs.getString("person_name"),
                rs.getBigDecimal("amount"),
                rs.getBigDecimal("received_amount"),
                (lent == null) ? LocalDate.now() : lent.toLocalDate(),
                (due == null) ? null : due.toLocalDate(),
                rs.getString("status"),
                rs.getString("description"),
                expenseIdObj,
                rs.getString("expense_title")
        );
    }

    private ReceivablePayment mapPayment(ResultSet rs) throws SQLException {
        Date pDate = rs.getDate("payment_date");
        return new ReceivablePayment(
                rs.getInt("payment_id"),
                rs.getInt("receivable_id"),
                rs.getBigDecimal("payment_amount"),
                (pDate == null) ? LocalDate.now() : pDate.toLocalDate(),
                rs.getString("note"),
                rs.getString("person_name"),
                rs.getString("receivable_desc")
        );
    }
}
