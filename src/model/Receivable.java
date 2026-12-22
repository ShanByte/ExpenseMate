package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Model class representing a row in the 'receivables' table
 * (money lent to or expected back from another person).
 */
public class Receivable extends BaseEntity {

    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_PARTIAL = "Partial";
    public static final String STATUS_RECEIVED = "Received";

    private String personName;
    private BigDecimal amount;
    private BigDecimal receivedAmount;
    private LocalDate lentDate;
    private LocalDate dueDate;
    private String status;
    private String description;
    private Integer expenseId;
    private String expenseTitle; // optional display value when joined with expenses

    public Receivable() {
        super();
        this.personName = "";
        this.amount = BigDecimal.ZERO;
        this.receivedAmount = BigDecimal.ZERO;
        this.lentDate = LocalDate.now();
        this.status = STATUS_PENDING;
        this.description = "";
    }

    public Receivable(int receivableId, String personName, BigDecimal amount,
                      BigDecimal receivedAmount, LocalDate lentDate, LocalDate dueDate,
                      String status, String description, Integer expenseId, String expenseTitle) {
        super(receivableId);
        this.personName = personName;
        this.amount = (amount == null) ? BigDecimal.ZERO : amount;
        this.receivedAmount = (receivedAmount == null) ? BigDecimal.ZERO : receivedAmount;
        this.lentDate = (lentDate == null) ? LocalDate.now() : lentDate;
        this.dueDate = dueDate;
        this.status = (status == null || status.isBlank()) ? STATUS_PENDING : status;
        this.description = (description == null) ? "" : description;
        this.expenseId = expenseId;
        this.expenseTitle = expenseTitle;
    }

    /**
     * Computes remaining amount still to be received from this person.
     */
    public BigDecimal getRemainingAmount() {
        BigDecimal rem = amount.subtract(receivedAmount);
        return rem.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.ZERO : rem;
    }

    /**
     * Computes the status string from total and received amounts.
     */
    public static String computeStatus(BigDecimal totalAmount, BigDecimal totalReceived) {
        if (totalReceived == null || totalReceived.compareTo(BigDecimal.ZERO) <= 0) {
            return STATUS_PENDING;
        }
        if (totalAmount != null && totalReceived.compareTo(totalAmount) >= 0) {
            return STATUS_RECEIVED;
        }
        return STATUS_PARTIAL;
    }

    /**
     * Returns true when this receivable is not fully paid and past its due date.
     */
    public boolean isOverdue() {
        return !STATUS_RECEIVED.equals(status)
                && dueDate != null
                && dueDate.isBefore(LocalDate.now());
    }

    public int getReceivableId() {
        return getId();
    }

    public void setReceivableId(int receivableId) {
        setId(receivableId);
    }

    public String getPersonName() {
        return personName;
    }

    public void setPersonName(String personName) {
        this.personName = personName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = (amount == null) ? BigDecimal.ZERO : amount;
    }

    public BigDecimal getReceivedAmount() {
        return receivedAmount;
    }

    public void setReceivedAmount(BigDecimal receivedAmount) {
        this.receivedAmount = (receivedAmount == null) ? BigDecimal.ZERO : receivedAmount;
    }

    public LocalDate getLentDate() {
        return lentDate;
    }

    public void setLentDate(LocalDate lentDate) {
        this.lentDate = lentDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = (description == null) ? "" : description;
    }

    public Integer getExpenseId() {
        return expenseId;
    }

    public void setExpenseId(Integer expenseId) {
        this.expenseId = expenseId;
    }

    public String getExpenseTitle() {
        return expenseTitle;
    }

    public void setExpenseTitle(String expenseTitle) {
        this.expenseTitle = expenseTitle;
    }

    @Override
    public String getDisplayLabel() {
        return "#" + getReceivableId() + " - " + personName + " (" + getRemainingAmount() + " left)";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
