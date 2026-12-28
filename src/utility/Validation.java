package utility;

import model.Category;
import model.Expense;
import model.Receivable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Centralized input validation utility for ExpenseMate.
 * Demonstrates method overloading and strict exception handling
 * (NumberFormatException, DateTimeParseException, IllegalArgumentException).
 */
public final class Validation {

    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_DESCRIPTION_LENGTH = 255;
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");

    // 'uuuu' with STRICT resolver rejects impossible dates such as 2026-02-30.
    public static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private Validation() {
        // Prevent instantiation of utility class.
    }

    /**
     * Validates an expense title.
     *
     * @throws IllegalArgumentException if title is blank or too long
     */
    public static String validateTitle(String rawTitle) {
        if (rawTitle == null || rawTitle.trim().isEmpty()) {
            throw new InvalidInputException("Title", "Expense title cannot be empty.");
        }
        String cleaned = rawTitle.trim();
        if (cleaned.length() > MAX_TITLE_LENGTH) {
            throw new InvalidInputException("Title",
                    "Expense title cannot exceed " + MAX_TITLE_LENGTH + " characters.");
        }
        return cleaned;
    }

    /**
     * Parses and validates a positive monetary amount from text input.
     *
     * @throws NumberFormatException    if input is not a valid number
     * @throws IllegalArgumentException if amount is empty, zero, negative, has >2 decimals, or exceeds limit
     */
    public static BigDecimal validateAmount(String rawAmount) {
        if (rawAmount == null || rawAmount.trim().isEmpty()) {
            throw new IllegalArgumentException("Amount cannot be empty.");
        }
        String cleaned = rawAmount.trim().replace(",", "");
        BigDecimal value;
        try {
            value = new BigDecimal(cleaned);
        } catch (NumberFormatException ex) {
            throw new NumberFormatException(
                    "Invalid amount '" + rawAmount.trim() + "'. Please enter numbers only (e.g., 250.50).");
        }
        return validateAmount(value);
    }

    /**
     * Overloaded method: validates an already-parsed BigDecimal amount.
     *
     * @throws IllegalArgumentException if amount is null, zero, negative, has >2 decimals, or exceeds limit
     */
    public static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be empty.");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (amount.scale() > 2) {
            BigDecimal stripped = amount.stripTrailingZeros();
            if (stripped.scale() > 2) {
                throw new IllegalArgumentException("Amount can have at most 2 decimal places (e.g., 125.50).");
            }
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount cannot exceed 99,999,999.99.");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Parses and validates an optional filter amount. Returns null if blank.
     */
    public static BigDecimal validateOptionalFilterAmount(String rawAmount, String fieldLabel) {
        if (rawAmount == null || rawAmount.trim().isEmpty()) {
            return null;
        }
        String cleaned = rawAmount.trim().replace(",", "");
        BigDecimal value;
        try {
            value = new BigDecimal(cleaned);
        } catch (NumberFormatException ex) {
            throw new NumberFormatException(
                    "Invalid " + fieldLabel + " '" + rawAmount.trim() + "'. Enter numbers only.");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldLabel + " cannot be negative.");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException(fieldLabel + " cannot exceed 99,999,999.99.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Parses and validates a date string in YYYY-MM-DD format strictly.
     *
     * @throws DateTimeParseException if date format or calendar day is invalid
     */
    public static LocalDate validateDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            throw new IllegalArgumentException("Expense date cannot be empty. Use YYYY-MM-DD format.");
        }
        String cleaned = rawDate.trim();
        try {
            return LocalDate.parse(cleaned, DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new DateTimeParseException(
                    "Invalid date '" + cleaned + "'. Please use valid YYYY-MM-DD format (e.g., 2026-12-20).",
                    cleaned, ex.getErrorIndex());
        }
    }

    /**
     * Parses an optional filter date string. Returns null if blank.
     */
    public static LocalDate validateOptionalDate(String rawDate, String fieldLabel) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return null;
        }
        String cleaned = rawDate.trim();
        try {
            return LocalDate.parse(cleaned, DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new DateTimeParseException(
                    "Invalid " + fieldLabel + " '" + cleaned + "'. Use YYYY-MM-DD format.",
                    cleaned, ex.getErrorIndex());
        }
    }

    /**
     * Validates an optional numeric Expense ID for search filters. Returns null if blank.
     */
    public static Integer validateOptionalExpenseId(String rawId) {
        if (rawId == null || rawId.trim().isEmpty()) {
            return null;
        }
        String cleaned = rawId.trim();
        int id;
        try {
            id = Integer.parseInt(cleaned);
        } catch (NumberFormatException ex) {
            throw new NumberFormatException(
                    "Invalid Expense ID '" + cleaned + "'. Please enter a whole number.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("Expense ID must be a positive whole number.");
        }
        return id;
    }

    /**
     * Validates a category selection from a JComboBox.
     */
    public static Category validateCategory(Category category) {
        if (category == null || category.getCategoryId() <= 0) {
            throw new IllegalArgumentException("Please select a valid expense category.");
        }
        return category;
    }

    /**
     * Validates an optional description field.
     */
    public static String validateDescription(String rawDescription) {
        if (rawDescription == null) {
            return "";
        }
        String cleaned = rawDescription.trim();
        if (cleaned.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Description cannot exceed " + MAX_DESCRIPTION_LENGTH + " characters.");
        }
        return cleaned;
    }

    /**
     * Validates a date range ensuring startDate is not after endDate.
     */
    public static void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Start date ('From') cannot be after end date ('To').");
        }
    }

    /**
     * Validates a numeric amount range ensuring minAmount is not greater than maxAmount.
     */
    public static void validateAmountRange(BigDecimal minAmount, BigDecimal maxAmount) {
        if (minAmount != null && maxAmount != null && minAmount.compareTo(maxAmount) > 0) {
            throw new IllegalArgumentException("Minimum amount cannot be greater than maximum amount.");
        }
    }

    /**
     * Overloaded helper: validates raw form fields and builds a new Expense object.
     */
    public static Expense validateExpense(String rawTitle, String rawAmount, Category category,
                                          String rawDate, String rawDescription) {
        return validateExpense(0, rawTitle, rawAmount, category, rawDate, rawDescription);
    }

    /**
     * Overloaded helper: validates raw form fields for an existing Expense ID.
     */
    public static Expense validateExpense(int expenseId, String rawTitle, String rawAmount,
                                          Category category, String rawDate, String rawDescription) {
        String title = validateTitle(rawTitle);
        BigDecimal amount = validateAmount(rawAmount);
        Category validCategory = validateCategory(category);
        LocalDate date = validateDate(rawDate);
        String description = validateDescription(rawDescription);

        return new Expense(
                expenseId,
                title,
                amount,
                validCategory.getCategoryId(),
                validCategory.getCategoryName(),
                date,
                description
        );
    }

    /**
     * Validates a person's name for money-receivable tracking.
     */
    public static String validatePersonName(String rawName) {
        if (rawName == null || rawName.trim().isEmpty()) {
            throw new InvalidInputException("Person Name", "Person name cannot be empty.");
        }
        String cleaned = rawName.trim().replaceAll("\\s+", " ");
        if (cleaned.length() > MAX_TITLE_LENGTH) {
            throw new InvalidInputException("Person Name",
                    "Person name cannot exceed " + MAX_TITLE_LENGTH + " characters.");
        }
        return cleaned;
    }

    /**
     * Ensures there are no duplicate names (case-insensitive) when splitting an expense.
     */
    public static void validateUniquePersonNames(List<String> names) {
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            String key = name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ENGLISH);
            if (!seen.add(key)) {
                throw new InvalidInputException("Person Names",
                        "Duplicate person name '" + name + "' found. Each person should appear once.");
            }
        }
    }

    /**
     * Calculates exact equal-split shares in currency units (2 decimal places),
     * handling rounding remainders accurately without losing or inventing paise/cents.
     *
     * Rules:
     * - When includeMyself is false: remainder paise are assigned +0.01 to the first
     *   N friends so that all friends' shares sum exactly to totalAmount.
     * - When includeMyself is true: each friend receives the floored equal share, and
     *   the payer absorbs any rounding remainder so friends are never overcharged.
     *
     * Example:
     * - 100.00 / 3 friends (exclude self) -> [33.34, 33.33, 33.33] (sum = 100.00)
     * - 100.00 / 2 friends + self (3 ppl) -> [33.33, 33.33] (payer share = 33.34)
     */
    public static List<BigDecimal> calculateEqualSplitShares(BigDecimal totalAmount,
                                                             int friendCount,
                                                             boolean includeMyself) {
        validateAmount(totalAmount);
        if (friendCount <= 0) {
            throw new InvalidInputException("Friends", "At least one friend is required to split an expense.");
        }
        int divisor = includeMyself ? (friendCount + 1) : friendCount;
        BigDecimal total = totalAmount.setScale(2, RoundingMode.HALF_UP);
        long totalPaise = total.movePointRight(2).longValueExact();
        long basePaise = totalPaise / divisor;
        long remainderPaise = totalPaise % divisor;

        List<BigDecimal> shares = new ArrayList<>(friendCount);
        for (int i = 0; i < friendCount; i++) {
            long sharePaise = basePaise;
            if (!includeMyself && i < remainderPaise) {
                sharePaise += 1;
            }
            shares.add(BigDecimal.valueOf(sharePaise, 2));
        }
        return shares;
    }

    /**
     * Escapes SQL LIKE wildcard characters (backslash, %, _) so user search text matches literally.
     */
    public static String escapeSqlLikePattern(String rawText) {
        if (rawText == null) {
            return "";
        }
        return rawText.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /**
     * Validates that an optional due date is not earlier than the lent date.
     */
    public static void validateDueDate(LocalDate lentDate, LocalDate dueDate) {
        if (lentDate != null && dueDate != null && dueDate.isBefore(lentDate)) {
            throw new IllegalArgumentException("Due date cannot be earlier than the date money was given.");
        }
    }

    /**
     * Validates raw form inputs and builds a Receivable object.
     */
    public static Receivable validateReceivable(int receivableId, String rawPersonName, String rawAmount,
                                                String rawLentDate, String rawDueDate,
                                                String rawDescription, Integer expenseId) {
        String personName = validatePersonName(rawPersonName);
        BigDecimal amount = validateAmount(rawAmount);
        LocalDate lentDate = validateDate(rawLentDate);
        LocalDate dueDate = validateOptionalDate(rawDueDate, "Due Date");
        validateDueDate(lentDate, dueDate);
        String description = validateDescription(rawDescription);

        Receivable r = new Receivable();
        r.setReceivableId(receivableId);
        r.setPersonName(personName);
        r.setAmount(amount);
        r.setLentDate(lentDate);
        r.setDueDate(dueDate);
        r.setDescription(description);
        r.setExpenseId(expenseId);
        return r;
    }

    /**
     * Validates a partial or full payment amount against the remaining balance due.
     */
    public static BigDecimal validatePaymentAmount(String rawAmount, BigDecimal remainingBalance) {
        BigDecimal amount = validateAmount(rawAmount);
        if (remainingBalance == null || remainingBalance.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("This entry has already been fully received.");
        }
        if (amount.compareTo(remainingBalance) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount cannot exceed the remaining balance ("
                            + UITheme.formatCurrency(remainingBalance) + ").");
        }
        return amount;
    }

    /**
     * Formats a LocalDate using the standard YYYY-MM-DD format.
     */
    public static String formatDate(LocalDate date) {
        return (date == null) ? "" : date.format(DATE_FORMATTER);
    }
}
