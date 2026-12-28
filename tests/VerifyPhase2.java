import dao.CrudDAO;
import dao.ExpenseDAO;
import dao.ReceivableDAO;
import database.DBConnection;
import utility.InvalidInputException;
import utility.UITheme;
import utility.Validation;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class VerifyPhase2 {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    private static void expectThrows(String name, Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + name + " (no exception)");
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                passed++;
                System.out.println("PASS: " + name + " -> " + t.getClass().getSimpleName());
            } else {
                failed++;
                System.out.println("FAIL: " + name + " (got " + t.getClass().getSimpleName() + ")");
            }
        }
    }

    public static void main(String[] args) {
        // 1. Exact equal-split remainder distribution
        List<BigDecimal> s1 = Validation.calculateEqualSplitShares(new BigDecimal("100.00"), 3, false);
        check("100/3 exclude self = [33.34, 33.33, 33.33]",
                s1.equals(List.of(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"))));
        BigDecimal sum1 = s1.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        check("100/3 exclude self sums exactly to 100.00", sum1.compareTo(new BigDecimal("100.00")) == 0);

        List<BigDecimal> s2 = Validation.calculateEqualSplitShares(new BigDecimal("200.00"), 3, false);
        check("200/3 exclude self = [66.67, 66.67, 66.66]",
                s2.equals(List.of(new BigDecimal("66.67"), new BigDecimal("66.67"), new BigDecimal("66.66"))));

        List<BigDecimal> s3 = Validation.calculateEqualSplitShares(new BigDecimal("100.00"), 2, true);
        check("100/2 friends + self = [33.33, 33.33] (payer absorbs 33.34)",
                s3.equals(List.of(new BigDecimal("33.33"), new BigDecimal("33.33"))));

        List<BigDecimal> s4 = Validation.calculateEqualSplitShares(new BigDecimal("100.00"), 4, false);
        check("100/4 exact = [25.00, 25.00, 25.00, 25.00]",
                s4.stream().allMatch(v -> v.compareTo(new BigDecimal("25.00")) == 0));

        // 2. Duplicate person name validation
        expectThrows("Duplicate names (case/space insensitive) rejected", InvalidInputException.class,
                () -> Validation.validateUniquePersonNames(List.of("Amit Sharma", "  amit  sharma ")));
        Validation.validateUniquePersonNames(List.of("Amit", "Priya", "Rahul"));
        check("Distinct names accepted", true);

        // 3. User-defined InvalidInputException with fieldName
        try {
            Validation.validateTitle("  ");
            failed++;
            System.out.println("FAIL: expected InvalidInputException");
        } catch (InvalidInputException ex) {
            check("InvalidInputException carries fieldName='Title'", "Title".equals(ex.getFieldName()));
            check("InvalidInputException extends IllegalArgumentException", ex instanceof IllegalArgumentException);
        }

        // 4. Generic CrudDAO interface implemented
        check("ExpenseDAO implements CrudDAO", new ExpenseDAO() instanceof CrudDAO<?>);
        check("ReceivableDAO implements CrudDAO", new ReceivableDAO() instanceof CrudDAO<?>);

        // 5. SQL LIKE wildcard escaping & HTML escaping
        check("escapeSqlLikePattern escapes %, _, \\",
                "100\\%\\_a\\\\b".equals(Validation.escapeSqlLikePattern("100%_a\\b")));
        check("escapeHtml escapes <, >, &, quotes",
                "&lt;b&gt;A &amp; B&lt;/b&gt; &quot;x&quot; &#39;y&#39;"
                        .equals(UITheme.escapeHtml("<b>A & B</b> \"x\" 'y'")));

        // 6. DBConnection non-mutating testConnection overload
        String origHost = DBConnection.getHost();
        String origPort = DBConnection.getPort();
        String origDb = DBConnection.getDbName();
        String origUser = DBConnection.getUser();
        String err = DBConnection.testConnection("example-invalid-host", "9999", "fake_db", "fake_user", "secret123");
        check("testConnection overload returns error without crashing", err != null && !err.contains("secret123"));
        check("testConnection overload does NOT mutate active config",
                origHost.equals(DBConnection.getHost())
                        && origPort.equals(DBConnection.getPort())
                        && origDb.equals(DBConnection.getDbName())
                        && origUser.equals(DBConnection.getUser()));

        // 7. Error 3819 & 1146 formatting
        String msg3819 = DBConnection.formatSqlError(new SQLException("Check constraint 'chk_x' is violated.", "HY000", 3819));
        check("Error 3819 returns friendly message", msg3819.toLowerCase().contains("database validation rule"));
        String msg1146 = DBConnection.formatSqlError(new SQLException("Table 'expense_tracker.receivables' doesn't exist", "42S02", 1146));
        check("Error 1146 mentions migrate_v1_to_v2.sql", msg1146.contains("migrate_v1_to_v2.sql"));

        System.out.println("\nTOTAL: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) System.exit(1);
    }
}
