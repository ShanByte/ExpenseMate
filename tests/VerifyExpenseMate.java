import database.DBConnection;
import gui.CategoryBarChartPanel;
import model.BaseEntity;
import model.Category;
import model.Expense;
import model.ExpenseSummaryData;
import model.ExpenseSummaryData.CategoryTotal;
import utility.UITheme;
import utility.Validation;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class VerifyExpenseMate {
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
            System.out.println("FAIL: " + name + " (expected " + expected.getSimpleName() + ", got nothing)");
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                passed++;
                System.out.println("PASS: " + name + " -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
            } else {
                failed++;
                System.out.println("FAIL: " + name + " (expected " + expected.getSimpleName()
                        + ", got " + t.getClass().getSimpleName() + ": " + t.getMessage() + ")");
            }
        }
    }

    public static void main(String[] args) {
        // 1. Model & OOP inheritance checks
        Category food = new Category(1, "Food");
        Category foodSameId = new Category(1, "Food Updated");
        BaseEntity entityRef = food;
        check("Category inherits BaseEntity", entityRef.getId() == 1);
        check("Category equals by ID", food.equals(foodSameId));
        check("Category toString returns name", "Food".equals(food.toString()));

        Expense exp = Validation.validateExpense("College Lunch", "140.5", food, "2026-12-20", "Canteen thali");
        check("Valid expense title trimmed", "College Lunch".equals(exp.getTitle()));
        check("Valid expense amount scaled to 2 decimals", new BigDecimal("140.50").equals(exp.getAmount()));
        check("Valid expense date parsed", LocalDate.of(2026, 12, 20).equals(exp.getExpenseDate()));
        check("Expense inherits BaseEntity", exp instanceof BaseEntity);

        // 2. Overloaded validateAmount
        check("Overloaded validateAmount(BigDecimal)",
                new BigDecimal("50.00").equals(Validation.validateAmount(new BigDecimal("50"))));

        // 3. Invalid inputs & Exception Handling scenarios (matching prompt test list)
        expectThrows("Empty title rejected", IllegalArgumentException.class,
                () -> Validation.validateTitle("   "));
        expectThrows("Title > 100 chars rejected", IllegalArgumentException.class,
                () -> Validation.validateTitle("A".repeat(101)));
        expectThrows("Alphabets as amount throws NumberFormatException", NumberFormatException.class,
                () -> Validation.validateAmount("abc"));
        expectThrows("Empty amount rejected", IllegalArgumentException.class,
                () -> Validation.validateAmount(""));
        expectThrows("Negative amount rejected", IllegalArgumentException.class,
                () -> Validation.validateAmount("-50"));
        expectThrows("Zero amount rejected", IllegalArgumentException.class,
                () -> Validation.validateAmount("0"));
        expectThrows("Zero decimal amount rejected", IllegalArgumentException.class,
                () -> Validation.validateAmount("0.00"));
        expectThrows("More than 2 decimal places rejected", IllegalArgumentException.class,
                () -> Validation.validateAmount("12.345"));
        expectThrows("Amount exceeding DECIMAL(10,2) rejected", IllegalArgumentException.class,
                () -> Validation.validateAmount("100000000.00"));
        expectThrows("Invalid calendar date 2026-02-30 throws DateTimeParseException", DateTimeParseException.class,
                () -> Validation.validateDate("2026-02-30"));
        expectThrows("Malformed date throws DateTimeParseException", DateTimeParseException.class,
                () -> Validation.validateDate("20/12/2026"));
        expectThrows("Invalid expense ID throws NumberFormatException", NumberFormatException.class,
                () -> Validation.validateOptionalExpenseId("xyz"));
        expectThrows("Negative expense ID rejected", IllegalArgumentException.class,
                () -> Validation.validateOptionalExpenseId("-3"));
        expectThrows("Inverted date range rejected", IllegalArgumentException.class,
                () -> Validation.validateDateRange(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10)));
        expectThrows("Inverted amount range rejected", IllegalArgumentException.class,
                () -> Validation.validateAmountRange(new BigDecimal("500"), new BigDecimal("100")));
        expectThrows("Null category rejected", IllegalArgumentException.class,
                () -> Validation.validateCategory(null));
        expectThrows("Description > 255 chars rejected", IllegalArgumentException.class,
                () -> Validation.validateDescription("X".repeat(256)));

        // Optional filters blank return null
        check("Blank optional date returns null", Validation.validateOptionalDate("  ", "Exact Date") == null);
        check("Blank optional amount returns null", Validation.validateOptionalFilterAmount("", "Min") == null);
        check("Blank optional ID returns null", Validation.validateOptionalExpenseId("") == null);

        // 4. Formatting checks
        check("UITheme formats currency", "\u20B91,250.50".equals(UITheme.formatCurrency(new BigDecimal("1250.5"))));
        check("UITheme formats plain amount", "1250.50".equals(UITheme.formatPlainAmount(new BigDecimal("1250.5"))));

        // 5. DBConnection graceful offline check
        String dbError = DBConnection.testConnection();
        check("DBConnection handles missing driver / offline DB gracefully", dbError != null && !dbError.isBlank());
        check("DBConnection sanitized URL hides password", !DBConnection.getDisplayUrl().contains("password"));
        System.out.println("INFO: DB offline message -> " + dbError);

        // 6. Custom Graphics2D chart rendering check (headless BufferedImage)
        CategoryBarChartPanel chart = new CategoryBarChartPanel();
        chart.setSize(500, 300);
        BufferedImage img = new BufferedImage(500, 300, BufferedImage.TYPE_INT_ARGB);
        chart.paint(img.getGraphics()); // Empty state
        chart.setChartData(List.of(
                new CategoryTotal("Food", 5, new BigDecimal("1200.00"), new BigDecimal("240.00"), 60.0),
                new CategoryTotal("Transport", 3, new BigDecimal("800.00"), new BigDecimal("266.67"), 40.0)
        ), "Empty");
        chart.paint(img.getGraphics()); // Populated state
        check("Graphics2D CategoryBarChartPanel renders without error", true);

        // 7. ExpenseSummaryData null safety
        ExpenseSummaryData summary = new ExpenseSummaryData();
        summary.setTotalExpenses(null);
        summary.setHighestCategory("  ");
        check("ExpenseSummaryData null total defaults to ZERO", BigDecimal.ZERO.equals(summary.getTotalExpenses()));
        check("ExpenseSummaryData blank highestCategory defaults to N/A", "N/A".equals(summary.getHighestCategory()));

        System.out.println("\nTOTAL: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
