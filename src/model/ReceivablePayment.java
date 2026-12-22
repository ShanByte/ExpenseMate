package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Model class representing one partial or full repayment entry
 * in the 'receivable_payments' table.
 */
public class ReceivablePayment extends BaseEntity {

    private int receivableId;
    private BigDecimal paymentAmount;
    private LocalDate paymentDate;
    private String note;
    private String personName;      // populated when joined with receivables
    private String receivableDesc;  // optional context for history view

    public ReceivablePayment() {
        super();
        this.paymentAmount = BigDecimal.ZERO;
        this.paymentDate = LocalDate.now();
        this.note = "";
    }

    public ReceivablePayment(int paymentId, int receivableId, BigDecimal paymentAmount,
                             LocalDate paymentDate, String note,
                             String personName, String receivableDesc) {
        super(paymentId);
        this.receivableId = receivableId;
        this.paymentAmount = (paymentAmount == null) ? BigDecimal.ZERO : paymentAmount;
        this.paymentDate = (paymentDate == null) ? LocalDate.now() : paymentDate;
        this.note = (note == null) ? "" : note;
        this.personName = personName;
        this.receivableDesc = receivableDesc;
    }

    public int getPaymentId() {
        return getId();
    }

    public void setPaymentId(int paymentId) {
        setId(paymentId);
    }

    public int getReceivableId() {
        return receivableId;
    }

    public void setReceivableId(int receivableId) {
        this.receivableId = receivableId;
    }

    public BigDecimal getPaymentAmount() {
        return paymentAmount;
    }

    public void setPaymentAmount(BigDecimal paymentAmount) {
        this.paymentAmount = (paymentAmount == null) ? BigDecimal.ZERO : paymentAmount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = (note == null) ? "" : note;
    }

    public String getPersonName() {
        return personName;
    }

    public void setPersonName(String personName) {
        this.personName = personName;
    }

    public String getReceivableDesc() {
        return receivableDesc;
    }

    public void setReceivableDesc(String receivableDesc) {
        this.receivableDesc = receivableDesc;
    }

    @Override
    public String getDisplayLabel() {
        return "Payment #" + getPaymentId() + " (" + paymentAmount + " on " + paymentDate + ")";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
