package gui;

import dao.ExpenseDAO;
import database.DBConnection;
import model.ExpenseSummaryData;
import model.ExpenseSummaryData.CategoryTotal;
import utility.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Module 7: Expense Summary & Analytics panel.
 * Uses SQL aggregate functions (SUM, COUNT, AVG, GROUP BY, ORDER BY)
 * and renders a category spending chart with Java Graphics2D.
 */
public class ExpenseSummary extends JPanel {

    private final MainFrame mainFrame;
    private final ExpenseDAO expenseDAO;

    private final JComboBox<String> monthCombo;
    private final JComboBox<String> yearCombo;

    private final JLabel totalExpVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel periodExpVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel periodCardSub = new JLabel("Selected period");
    private final JLabel avgDailyVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel highestCatVal = new JLabel("N/A");
    private final JLabel highestCatSub = new JLabel("No expenses in period");
    private final JLabel txnCountVal = new JLabel("0");
    private final JLabel txnCountSub = new JLabel("All-time: 0");

    private final DefaultTableModel breakdownModel;
    private final CategoryBarChartPanel chartPanel;
    private boolean updatingCombos = false;

    public ExpenseSummary(MainFrame mainFrame, ExpenseDAO expenseDAO) {
        this.mainFrame = mainFrame;
        this.expenseDAO = expenseDAO;

        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(this, 20, 24, 20, 24);

        // Header + Month/Year Selector Bar
        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setOpaque(false);
        headerRow.add(UITheme.createPageHeader("Expense Summary & Analysis",
                "Monthly and category-wise analytics powered by SQL SUM(), COUNT(), AVG(), and GROUP BY"),
                BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);

        monthCombo = UITheme.createComboBox();
        monthCombo.addItem("All Months");
        for (Month m : Month.values()) {
            monthCombo.addItem(m.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        }
        monthCombo.setSelectedIndex(LocalDate.now().getMonthValue());

        yearCombo = UITheme.createComboBox();
        yearCombo.addItem("All Years");
        yearCombo.addItem(String.valueOf(LocalDate.now().getYear()));
        yearCombo.setSelectedItem(String.valueOf(LocalDate.now().getYear()));

        JButton analyzeBtn = UITheme.createPrimaryButton("Analyze");
        JButton thisMonthBtn = UITheme.createSecondaryButton("This Month");
        JButton refreshBtn = UITheme.createSecondaryButton("Refresh");

        analyzeBtn.addActionListener(e -> loadSummary());
        refreshBtn.addActionListener(e -> mainFrame.refreshAllViews());
        thisMonthBtn.addActionListener(e -> {
            updatingCombos = true;
            LocalDate now = LocalDate.now();
            monthCombo.setSelectedIndex(now.getMonthValue());
            yearCombo.setSelectedItem(String.valueOf(now.getYear()));
            updatingCombos = false;
            loadSummary();
        });
        monthCombo.addActionListener(e -> {
            if (!updatingCombos) loadSummary();
        });
        yearCombo.addActionListener(e -> {
            if (!updatingCombos) loadSummary();
        });

        controls.add(UITheme.createFormLabel("Month:"));
        controls.add(monthCombo);
        controls.add(UITheme.createFormLabel("Year:"));
        controls.add(yearCombo);
        controls.add(analyzeBtn);
        controls.add(thisMonthBtn);
        controls.add(refreshBtn);
        headerRow.add(controls, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);

        // Body layout
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;

        // Stat Cards Row 1 (3 primary)
        JPanel row1 = new JPanel(new GridLayout(1, 3, 14, 14));
        row1.setOpaque(false);
        row1.add(UITheme.createStatCard("Total Expenditure (All-Time)", totalExpVal,
                new JLabel("Across entire database"), UITheme.PRIMARY));
        row1.add(UITheme.createStatCard("Monthly / Period Expenditure", periodExpVal,
                periodCardSub, UITheme.INFO));
        row1.add(UITheme.createStatCard("Average Daily Expenditure", avgDailyVal,
                new JLabel("For selected month / year"), UITheme.SUCCESS));

        gbc.gridy = 0;
        gbc.weighty = 0.0;
        gbc.insets = new Insets(0, 0, 14, 0);
        body.add(row1, gbc);

        // Stat Cards Row 2 (2 secondary)
        JPanel row2 = new JPanel(new GridLayout(1, 2, 14, 14));
        row2.setOpaque(false);
        row2.add(UITheme.createStatCard("Highest Spending Category", highestCatVal,
                highestCatSub, UITheme.WARNING));
        row2.add(UITheme.createStatCard("Number of Transactions", txnCountVal,
                txnCountSub, new Color(139, 92, 246)));

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 16, 0);
        body.add(row2, gbc);

        // Bottom Split: Category-wise Table (left) + Graphics2D Bar Chart (right)
        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);
        GridBagConstraints bgbc = new GridBagConstraints();
        bgbc.fill = GridBagConstraints.BOTH;
        bgbc.weighty = 1.0;

        // Category table card
        JPanel tableCard = UITheme.createCardPanel(14);
        tableCard.setLayout(new BorderLayout(0, 10));
        JLabel tblTitle = new JLabel("Category-Wise Expenditure Breakdown");
        tblTitle.setFont(UITheme.FONT_SECTION);
        tblTitle.setForeground(UITheme.TEXT_PRIMARY);
        tableCard.add(tblTitle, BorderLayout.NORTH);

        breakdownModel = new DefaultTableModel(
                new String[]{"Category", "Transactions", "Total Spent", "Avg / Txn", "% Share"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable breakdownTable = new JTable(breakdownModel);
        UITheme.styleTable(breakdownTable);
        breakdownTable.getColumnModel().getColumn(0).setPreferredWidth(130);
        breakdownTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        breakdownTable.getColumnModel().getColumn(2).setPreferredWidth(115);
        breakdownTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        breakdownTable.getColumnModel().getColumn(4).setPreferredWidth(75);
        breakdownTable.getColumnModel().getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        breakdownTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        breakdownTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        breakdownTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));

        JScrollPane tableScroll = new JScrollPane(breakdownTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        tableCard.add(tableScroll, BorderLayout.CENTER);

        bgbc.gridx = 0;
        bgbc.weightx = 0.50;
        bgbc.insets = new Insets(0, 0, 0, 12);
        bottom.add(tableCard, bgbc);

        // Graphics2D Chart card
        JPanel chartCard = UITheme.createCardPanel(14);
        chartCard.setLayout(new BorderLayout(0, 10));
        JLabel chartTitle = new JLabel("Spending Distribution Chart (Graphics2D)");
        chartTitle.setFont(UITheme.FONT_SECTION);
        chartTitle.setForeground(UITheme.TEXT_PRIMARY);
        chartCard.add(chartTitle, BorderLayout.NORTH);

        chartPanel = new CategoryBarChartPanel();
        JScrollPane chartScroll = new JScrollPane(chartPanel);
        chartScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        chartScroll.getVerticalScrollBar().setUnitIncrement(12);
        chartCard.add(chartScroll, BorderLayout.CENTER);

        bgbc.gridx = 1;
        bgbc.weightx = 0.50;
        bgbc.insets = new Insets(0, 0, 0, 0);
        bottom.add(chartCard, bgbc);

        gbc.gridy = 2;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        body.add(bottom, gbc);

        add(body, BorderLayout.CENTER);
    }

    /**
     * Reloads available years and recalculates the active summary view from MySQL.
     */
    public void refreshData() {
        loadYears();
        loadSummary();
    }

    private void loadYears() {
        updatingCombos = true;
        String currentSelection = (String) yearCombo.getSelectedItem();
        yearCombo.removeAllItems();
        yearCombo.addItem("All Years");

        int currentYear = LocalDate.now().getYear();
        boolean addedCurrent = false;
        try {
            List<Integer> years = expenseDAO.getAvailableYears();
            for (Integer yr : years) {
                yearCombo.addItem(String.valueOf(yr));
                if (yr == currentYear) {
                    addedCurrent = true;
                }
            }
        } catch (SQLException ignored) {
            // Fall through to ensure current year exists in dropdown.
        }
        if (!addedCurrent) {
            yearCombo.addItem(String.valueOf(currentYear));
        }

        if (currentSelection != null) {
            yearCombo.setSelectedItem(currentSelection);
        }
        if (yearCombo.getSelectedIndex() < 0) {
            yearCombo.setSelectedItem(String.valueOf(currentYear));
        }
        updatingCombos = false;
    }

    private void loadSummary() {
        int monthIndex = monthCombo.getSelectedIndex();
        Integer month = (monthIndex <= 0) ? null : monthIndex;

        String yearStr = (String) yearCombo.getSelectedItem();
        Integer year = (yearStr == null || "All Years".equals(yearStr)) ? null : Integer.parseInt(yearStr);

        String periodLabel = buildPeriodLabel(month, year);

        try {
            ExpenseSummaryData data = expenseDAO.getExpenseSummary(month, year);

            totalExpVal.setText(UITheme.formatCurrency(data.getTotalExpenses()));
            periodExpVal.setText(UITheme.formatCurrency(data.getPeriodExpenses()));
            periodCardSub.setText(periodLabel);
            avgDailyVal.setText(UITheme.formatCurrency(data.getAverageDailyExpense()));

            highestCatVal.setText(data.getHighestCategory());
            if (data.getHighestCategoryAmount().compareTo(BigDecimal.ZERO) > 0) {
                highestCatSub.setText(UITheme.formatCurrency(data.getHighestCategoryAmount())
                        + " in " + periodLabel);
            } else {
                highestCatSub.setText("No expenses recorded in " + periodLabel);
            }

            txnCountVal.setText(String.valueOf(data.getPeriodTransactionCount()));
            txnCountSub.setText("All-time total: " + data.getTransactionCount() + " transaction(s)");

            breakdownModel.setRowCount(0);
            List<CategoryTotal> totals = data.getCategoryTotals();
            for (CategoryTotal ct : totals) {
                breakdownModel.addRow(new Object[]{
                        ct.getCategoryName(),
                        ct.getTransactionCount(),
                        UITheme.formatCurrency(ct.getTotalAmount()),
                        UITheme.formatCurrency(ct.getAverageAmount()),
                        String.format("%.1f%%", ct.getPercentageShare())
                });
            }
            chartPanel.setChartData(totals, "No expenses found for " + periodLabel + ".");

        } catch (SQLException ex) {
            totalExpVal.setText("--");
            periodExpVal.setText("--");
            periodCardSub.setText("Database unavailable");
            avgDailyVal.setText("--");
            highestCatVal.setText("--");
            highestCatSub.setText("Connect MySQL to view analytics");
            txnCountVal.setText("--");
            txnCountSub.setText("Offline");
            breakdownModel.setRowCount(0);
            chartPanel.setChartData(new ArrayList<>(), DBConnection.formatSqlError(ex));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while calculating summary: " + ex.getMessage(),
                    "Summary Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String buildPeriodLabel(Integer month, Integer year) {
        if (month == null && year == null) {
            return "All Time";
        }
        if (month == null) {
            return "Year " + year;
        }
        String monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return (year == null) ? monthName + " (All Years)" : monthName + " " + year;
    }
}
