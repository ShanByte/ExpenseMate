package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Model class representing a row in the 'expenses' table
 * joined with its category name from 'categories'.
 */
public class Expense extends BaseEntity {

    private String title;
    private BigDecimal amount;
    private int categoryId;
    private String categoryName;
    private LocalDate expenseDate;
    private String description;

    public Expense() {
        super();
        this.title = "";
        this.amount = BigDecimal.ZERO;
        this.categoryId = 0;
        this.categoryName = "";
        this.expenseDate = LocalDate.now();
        this.description = "";
    }

    /**
     * Constructor for creating a new Expense before inserting into MySQL.
     */
    public Expense(String title, BigDecimal amount, int categoryId, String categoryName,
                   LocalDate expenseDate, String description) {
        this(0, title, amount, categoryId, categoryName, expenseDate, description);
    }

    /**
     * Full constructor used when loading an Expense record from MySQL.
     */
    public Expense(int expenseId, String title, BigDecimal amount, int categoryId,
                   String categoryName, LocalDate expenseDate, String description) {
        super(expenseId);
        this.title = title;
        this.amount = amount;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.expenseDate = expenseDate;
        this.description = (description == null) ? "" : description;
    }

    public int getExpenseId() {
        return getId();
    }

    public void setExpenseId(int expenseId) {
        setId(expenseId);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = (description == null) ? "" : description;
    }

    @Override
    public String getDisplayLabel() {
        return "#" + getExpenseId() + " - " + title + " (" + amount + ")";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
