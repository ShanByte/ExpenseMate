package model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds aggregated statistics returned from MySQL SQL queries
 * for both the Dashboard and Expense Summary screens.
 */
public class ExpenseSummaryData {

    private BigDecimal totalExpenses = BigDecimal.ZERO;
    private BigDecimal todayExpenses = BigDecimal.ZERO;
    private BigDecimal periodExpenses = BigDecimal.ZERO;
    private BigDecimal averageDailyExpense = BigDecimal.ZERO;
    private int transactionCount = 0;
    private int periodTransactionCount = 0;
    private String highestCategory = "N/A";
    private BigDecimal highestCategoryAmount = BigDecimal.ZERO;
    private List<CategoryTotal> categoryTotals = new ArrayList<>();

    public BigDecimal getTotalExpenses() {
        return totalExpenses;
    }

    public void setTotalExpenses(BigDecimal totalExpenses) {
        this.totalExpenses = (totalExpenses == null) ? BigDecimal.ZERO : totalExpenses;
    }

    public BigDecimal getTodayExpenses() {
        return todayExpenses;
    }

    public void setTodayExpenses(BigDecimal todayExpenses) {
        this.todayExpenses = (todayExpenses == null) ? BigDecimal.ZERO : todayExpenses;
    }

    public BigDecimal getPeriodExpenses() {
        return periodExpenses;
    }

    public void setPeriodExpenses(BigDecimal periodExpenses) {
        this.periodExpenses = (periodExpenses == null) ? BigDecimal.ZERO : periodExpenses;
    }

    public BigDecimal getAverageDailyExpense() {
        return averageDailyExpense;
    }

    public void setAverageDailyExpense(BigDecimal averageDailyExpense) {
        this.averageDailyExpense = (averageDailyExpense == null) ? BigDecimal.ZERO : averageDailyExpense;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public void setTransactionCount(int transactionCount) {
        this.transactionCount = transactionCount;
    }

    public int getPeriodTransactionCount() {
        return periodTransactionCount;
    }

    public void setPeriodTransactionCount(int periodTransactionCount) {
        this.periodTransactionCount = periodTransactionCount;
    }

    public String getHighestCategory() {
        return highestCategory;
    }

    public void setHighestCategory(String highestCategory) {
        this.highestCategory = (highestCategory == null || highestCategory.isBlank()) ? "N/A" : highestCategory;
    }

    public BigDecimal getHighestCategoryAmount() {
        return highestCategoryAmount;
    }

    public void setHighestCategoryAmount(BigDecimal highestCategoryAmount) {
        this.highestCategoryAmount = (highestCategoryAmount == null) ? BigDecimal.ZERO : highestCategoryAmount;
    }

    public List<CategoryTotal> getCategoryTotals() {
        return categoryTotals;
    }

    public void setCategoryTotals(List<CategoryTotal> categoryTotals) {
        this.categoryTotals = (categoryTotals == null) ? new ArrayList<>() : categoryTotals;
    }

    /**
     * Represents one row of a GROUP BY category aggregate query.
     */
    public static class CategoryTotal {
        private final String categoryName;
        private final int transactionCount;
        private final BigDecimal totalAmount;
        private final BigDecimal averageAmount;
        private final double percentageShare;

        public CategoryTotal(String categoryName, int transactionCount,
                             BigDecimal totalAmount, BigDecimal averageAmount,
                             double percentageShare) {
            this.categoryName = categoryName;
            this.transactionCount = transactionCount;
            this.totalAmount = (totalAmount == null) ? BigDecimal.ZERO : totalAmount;
            this.averageAmount = (averageAmount == null) ? BigDecimal.ZERO : averageAmount;
            this.percentageShare = percentageShare;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public int getTransactionCount() {
            return transactionCount;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public BigDecimal getAverageAmount() {
            return averageAmount;
        }

        public double getPercentageShare() {
            return percentageShare;
        }
    }
}
