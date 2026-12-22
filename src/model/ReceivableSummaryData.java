package model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Holds aggregated KPI metrics and per-person ledger balances
 * returned by ReceivableDAO SQL queries.
 */
public class ReceivableSummaryData {

    private BigDecimal totalPendingAmount = BigDecimal.ZERO;
    private BigDecimal totalReceivedAmount = BigDecimal.ZERO;
    private BigDecimal totalLentAmount = BigDecimal.ZERO;
    private int pendingCount = 0;
    private int partialCount = 0;
    private int receivedCount = 0;
    private int overdueCount = 0;
    private int activePeopleCount = 0;

    public BigDecimal getTotalPendingAmount() {
        return totalPendingAmount;
    }

    public void setTotalPendingAmount(BigDecimal totalPendingAmount) {
        this.totalPendingAmount = (totalPendingAmount == null) ? BigDecimal.ZERO : totalPendingAmount;
    }

    public BigDecimal getTotalReceivedAmount() {
        return totalReceivedAmount;
    }

    public void setTotalReceivedAmount(BigDecimal totalReceivedAmount) {
        this.totalReceivedAmount = (totalReceivedAmount == null) ? BigDecimal.ZERO : totalReceivedAmount;
    }

    public BigDecimal getTotalLentAmount() {
        return totalLentAmount;
    }

    public void setTotalLentAmount(BigDecimal totalLentAmount) {
        this.totalLentAmount = (totalLentAmount == null) ? BigDecimal.ZERO : totalLentAmount;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(int pendingCount) {
        this.pendingCount = pendingCount;
    }

    public int getPartialCount() {
        return partialCount;
    }

    public void setPartialCount(int partialCount) {
        this.partialCount = partialCount;
    }

    public int getReceivedCount() {
        return receivedCount;
    }

    public void setReceivedCount(int receivedCount) {
        this.receivedCount = receivedCount;
    }

    public int getOverdueCount() {
        return overdueCount;
    }

    public void setOverdueCount(int overdueCount) {
        this.overdueCount = overdueCount;
    }

    public int getActivePeopleCount() {
        return activePeopleCount;
    }

    public void setActivePeopleCount(int activePeopleCount) {
        this.activePeopleCount = activePeopleCount;
    }

    public int getUnsettledCount() {
        return pendingCount + partialCount;
    }

    /**
     * Summary ledger row for one person across all receivables.
     */
    public static class PersonBalance {
        private final String personName;
        private final int entryCount;
        private final BigDecimal totalLent;
        private final BigDecimal totalReceived;
        private final LocalDate lastLentDate;
        private final int overdueEntries;

        public PersonBalance(String personName, int entryCount, BigDecimal totalLent,
                             BigDecimal totalReceived, LocalDate lastLentDate, int overdueEntries) {
            this.personName = personName;
            this.entryCount = entryCount;
            this.totalLent = (totalLent == null) ? BigDecimal.ZERO : totalLent;
            this.totalReceived = (totalReceived == null) ? BigDecimal.ZERO : totalReceived;
            this.lastLentDate = lastLentDate;
            this.overdueEntries = overdueEntries;
        }

        public String getPersonName() {
            return personName;
        }

        public int getEntryCount() {
            return entryCount;
        }

        public BigDecimal getTotalLent() {
            return totalLent;
        }

        public BigDecimal getTotalReceived() {
            return totalReceived;
        }

        public BigDecimal getRemainingBalance() {
            BigDecimal rem = totalLent.subtract(totalReceived);
            return rem.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.ZERO : rem;
        }

        public LocalDate getLastLentDate() {
            return lastLentDate;
        }

        public int getOverdueEntries() {
            return overdueEntries;
        }

        public String getOverallStatus() {
            return Receivable.computeStatus(totalLent, totalReceived);
        }
    }
}
