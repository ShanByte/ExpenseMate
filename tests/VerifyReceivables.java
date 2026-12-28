import database.DBConnection;
import model.BaseEntity;
import model.Receivable;
import model.ReceivablePayment;
import model.ReceivableSummaryData.PersonBalance;
import utility.Validation;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

public class VerifyReceivables {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean condition) {
        if (condition) {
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
            System.out.println("FAIL: " + name + " (no exception thrown)");
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                passed++;
                System.out.println("PASS: " + name + " -> " + t.getClass().getSimpleName());
            } else {
                failed++;
                System.out.println("FAIL: " + name + " (got " + t.getClass().getSimpleName() + ": " + t.getMessage() + ")");
            }
        }
    }

    public static void main(String[] args) {
        // 1. Model inheritance & status calculation
        Receivable r = new Receivable(1, "Rahul  Sharma", new BigDecimal("1000.00"),
                new BigDecimal("350.00"), LocalDate.now().minusDays(10),
                LocalDate.now().minusDays(2), Receivable.STATUS_PARTIAL,
                "Dinner split", 5, "Dinner");
        check("Receivable inherits BaseEntity", r instanceof BaseEntity);
        check("Remaining balance computed accurately",
                new BigDecimal("650.00").equals(r.getRemainingAmount()));
        check("Overdue detected for unsettled past due date", r.isOverdue());
        check("Status Pending when received is 0",
                Receivable.STATUS_PENDING.equals(Receivable.computeStatus(new BigDecimal("500"), BigDecimal.ZERO)));
        check("Status Partial when 0 < received < total",
                Receivable.STATUS_PARTIAL.equals(Receivable.computeStatus(new BigDecimal("500"), new BigDecimal("200"))));
        check("Status Received when received >= total",
                Receivable.STATUS_RECEIVED.equals(Receivable.computeStatus(new BigDecimal("500"), new BigDecimal("500"))));

        r.setStatus(Receivable.STATUS_RECEIVED);
        r.setReceivedAmount(new BigDecimal("1000.00"));
        check("Settled receivable is never overdue", !r.isOverdue());
        check("Settled remaining balance is ZERO", BigDecimal.ZERO.equals(r.getRemainingAmount()));

        ReceivablePayment p = new ReceivablePayment(10, 1, new BigDecimal("350.00"),
                LocalDate.now(), "UPI", "Rahul", "Dinner split");
        check("ReceivablePayment inherits BaseEntity", p instanceof BaseEntity);

        PersonBalance pb = new PersonBalance("Rahul", 2,
                new BigDecimal("1200.00"), new BigDecimal("500.00"), LocalDate.now(), 1);
        check("PersonBalance remaining = 700.00", new BigDecimal("700.00").equals(pb.getRemainingBalance()));
        check("PersonBalance status = Partial", Receivable.STATUS_PARTIAL.equals(pb.getOverallStatus()));

        // 2. Validation rules
        check("Person name trimmed & normalized", "Amit Patel".equals(Validation.validatePersonName("  Amit   Patel ")));
        expectThrows("Empty person name rejected", IllegalArgumentException.class,
                () -> Validation.validatePersonName("   "));
        expectThrows("Due date before lent date rejected", IllegalArgumentException.class,
                () -> Validation.validateDueDate(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10)));

        Receivable validRec = Validation.validateReceivable(
                0, "Priya", "400.5", "2026-12-15", "2026-12-30", "Movie split", 7);
        check("validateReceivable builds valid object",
                "Priya".equals(validRec.getPersonName())
                        && new BigDecimal("400.50").equals(validRec.getAmount())
                        && Integer.valueOf(7).equals(validRec.getExpenseId()));

        // Payment amount checks
        check("Valid partial payment accepted",
                new BigDecimal("250.00").equals(Validation.validatePaymentAmount("250", new BigDecimal("650.00"))));
        expectThrows("Overpayment rejected", IllegalArgumentException.class,
                () -> Validation.validatePaymentAmount("700", new BigDecimal("650.00")));
        expectThrows("Payment on settled entry rejected", IllegalArgumentException.class,
                () -> Validation.validatePaymentAmount("100", BigDecimal.ZERO));
        expectThrows("Non-numeric payment rejected", NumberFormatException.class,
                () -> Validation.validatePaymentAmount("abc", new BigDecimal("500.00")));
        expectThrows("Zero payment rejected", IllegalArgumentException.class,
                () -> Validation.validatePaymentAmount("0", new BigDecimal("500.00")));

        // 3. DBConnection error 1146 friendly hint
        String msg1146 = DBConnection.formatSqlError(new SQLException("Table 'expense_tracker.receivables' doesn't exist", "42S02", 1146));
        check("Error 1146 directs user to re-run expense_tracker.sql", msg1146.contains("expense_tracker.sql"));

        System.out.println("\nTOTAL: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) System.exit(1);
    }
}
