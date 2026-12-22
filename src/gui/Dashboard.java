package gui;

import dao.ExpenseDAO;
import dao.ReceivableDAO;
import database.DBConnection;
import model.Expense;
import model.ExpenseSummaryData;
import model.ExpenseSummaryData.CategoryTotal;
import model.ReceivableSummaryData;
import utility.UITheme;
import utility.Validation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Module 1: Main Dashboard panel displaying live MySQL statistics,
 * recent transactions, and category-wise spending overview.
 */
public class Dashboard extends JPanel {

    private static final int RECENT_LIMIT = 8;

    private final MainFrame mainFrame;
    private final ExpenseDAO expenseDAO;
    private final ReceivableDAO receivableDAO;

    private final JLabel totalExpensesVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel todayExpensesVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel monthExpensesVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel monthSubLabel = new JLabel("This month");
    private final JLabel txnCountVal = new JLabel("0");
    private final JLabel highestCatVal = new JLabel("N/A");
    private final JLabel highestCatSubLabel = new JLabel("No expenses recorded yet");
    private final JLabel toReceiveVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel toReceiveSubLabel = new JLabel("Pending & partial repayments");

    private final JPanel dbWarningBanner;
    private final JLabel dbWarningText;

    private final DefaultTableModel recentTableModel;
    private final JTable recentTable;
    private List<Expense> currentRecentExpenses = new ArrayList<>();

    private final DefaultTableModel categoryTableModel;
    private final CategoryBarChartPanel chartPanel;

    public Dashboard(MainFrame mainFrame, ExpenseDAO expenseDAO, ReceivableDAO receivableDAO) {
        this.mainFrame = mainFrame;
        this.expenseDAO = expenseDAO;
        this.receivableDAO = receivableDAO;

        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(this, 20, 24, 20, 24);

        // Top header bar with quick actions
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);
        String todayText = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy"));
        topBar.add(UITheme.createPageHeader("Dashboard Overview",
                "Live snapshot of your personal spending • " + todayText), BorderLayout.WEST);

        JPanel quickBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickBtns.setOpaque(false);
        JButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        JButton addBtn = UITheme.createPrimaryButton("+ Add Expense");
        refreshBtn.addActionListener(e -> mainFrame.refreshAllViews());
        addBtn.addActionListener(e -> mainFrame.navigateTo(MainFrame.CARD_ADD));
        quickBtns.add(refreshBtn);
        quickBtns.add(addBtn);
        topBar.add(quickBtns, BorderLayout.EAST);

        // Warning banner when MySQL is unavailable
        dbWarningBanner = new JPanel(new BorderLayout(12, 0));
        dbWarningBanner.setBackground(new Color(254, 242, 242));
        dbWarningBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(252, 165, 165), 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        dbWarningText = new JLabel("Database disconnected.");
        dbWarningText.setFont(UITheme.FONT_SMALL);
        dbWarningText.setForeground(new Color(153, 27, 27));
        JButton configBtn = UITheme.createDangerButton("Configure Database");
        configBtn.addActionListener(e -> mainFrame.openDatabaseSettings());
        dbWarningBanner.add(dbWarningText, BorderLayout.CENTER);
        dbWarningBanner.add(configBtn, BorderLayout.EAST);
        dbWarningBanner.setVisible(false);

        JPanel northWrap = new JPanel(new BorderLayout(0, 12));
        northWrap.setOpaque(false);
        northWrap.add(topBar, BorderLayout.NORTH);
        northWrap.add(dbWarningBanner, BorderLayout.SOUTH);
        add(northWrap, BorderLayout.NORTH);

        // Main content: Stat cards + Recent/Category section
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;

        // Row 1: 3 Primary Metric Cards
        JPanel row1 = new JPanel(new GridLayout(1, 3, 14, 14));
        row1.setOpaque(false);
        row1.add(UITheme.createStatCard("Total Expenses", totalExpensesVal,
                new JLabel("All recorded transactions"), UITheme.PRIMARY));
        row1.add(UITheme.createStatCard("Today's Expenses", todayExpensesVal,
                new JLabel(Validation.formatDate(LocalDate.now())), UITheme.SUCCESS));
        row1.add(UITheme.createStatCard("Current Month", monthExpensesVal,
                monthSubLabel, UITheme.INFO));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weighty = 0.0;
        gbc.insets = new Insets(0, 0, 14, 0);
        content.add(row1, gbc);

        // Row 2: 3 Secondary Metric Cards
        JPanel row2 = new JPanel(new GridLayout(1, 3, 14, 14));
        row2.setOpaque(false);
        row2.add(UITheme.createStatCard("Total Transactions", txnCountVal,
                new JLabel("Stored in MySQL database"), new Color(139, 92, 246)));
        row2.add(UITheme.createStatCard("Highest Spending Category", highestCatVal,
                highestCatSubLabel, UITheme.WARNING));
        JPanel receiveCard = UITheme.createStatCard("Money to Receive", toReceiveVal,
                toReceiveSubLabel, new Color(13, 148, 136));
        receiveCard.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        receiveCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                mainFrame.navigateTo(MainFrame.CARD_RECEIVABLES);
            }
        });
        row2.add(receiveCard);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 16, 0);
        content.add(row2, gbc);

        // Row 3: Recent Transactions (left) & Category Summary (right)
        JPanel bottomGrid = new JPanel(new GridBagLayout());
        bottomGrid.setOpaque(false);
        GridBagConstraints bgbc = new GridBagConstraints();
        bgbc.fill = GridBagConstraints.BOTH;
        bgbc.weighty = 1.0;

        // Left card: Recent Transactions table
        JPanel recentCard = UITheme.createCardPanel(14);
        recentCard.setLayout(new BorderLayout(0, 10));

        JPanel recentHeader = new JPanel(new BorderLayout());
        recentHeader.setOpaque(false);
        JLabel recentTitle = new JLabel("Recent Transactions");
        recentTitle.setFont(UITheme.FONT_SECTION);
        recentTitle.setForeground(UITheme.TEXT_PRIMARY);
        JButton viewAllBtn = UITheme.createSecondaryButton("View All");
        viewAllBtn.addActionListener(e -> mainFrame.navigateTo(MainFrame.CARD_VIEW));
        recentHeader.add(recentTitle, BorderLayout.WEST);
        recentHeader.add(viewAllBtn, BorderLayout.EAST);
        recentCard.add(recentHeader, BorderLayout.NORTH);

        recentTableModel = new DefaultTableModel(
                new String[]{"ID", "Title", "Amount", "Category", "Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recentTable = new JTable(recentTableModel);
        UITheme.styleTable(recentTable);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        recentTable.getColumnModel().getColumn(0).setMaxWidth(70);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        recentTable.getColumnModel().getColumn(4).setPreferredWidth(95);
        recentTable.getColumnModel().getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        recentTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        recentTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));

        recentTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && recentTable.getSelectedRow() >= 0) {
                    int row = recentTable.getSelectedRow();
                    if (row < currentRecentExpenses.size()) {
                        mainFrame.openUpdateExpense(currentRecentExpenses.get(row));
                    }
                }
            }
        });

        JScrollPane recentScroll = new JScrollPane(recentTable);
        recentScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        recentCard.add(recentScroll, BorderLayout.CENTER);

        JLabel tipLabel = new JLabel("Tip: Double-click any recent transaction to edit it.");
        tipLabel.setFont(UITheme.FONT_SMALL);
        tipLabel.setForeground(UITheme.TEXT_MUTED);
        recentCard.add(tipLabel, BorderLayout.SOUTH);

        bgbc.gridx = 0;
        bgbc.weightx = 0.56;
        bgbc.insets = new Insets(0, 0, 0, 12);
        bottomGrid.add(recentCard, bgbc);

        // Right card: Category-wise Spending Summary (Chart + Table tabs)
        JPanel catCard = UITheme.createCardPanel(14);
        catCard.setLayout(new BorderLayout(0, 10));

        JPanel catHeader = new JPanel(new BorderLayout());
        catHeader.setOpaque(false);
        JLabel catTitle = new JLabel("Category Breakdown");
        catTitle.setFont(UITheme.FONT_SECTION);
        catTitle.setForeground(UITheme.TEXT_PRIMARY);
        JButton summaryBtn = UITheme.createSecondaryButton("Full Summary");
        summaryBtn.addActionListener(e -> mainFrame.navigateTo(MainFrame.CARD_SUMMARY));
        catHeader.add(catTitle, BorderLayout.WEST);
        catHeader.add(summaryBtn, BorderLayout.EAST);
        catCard.add(catHeader, BorderLayout.NORTH);

        chartPanel = new CategoryBarChartPanel();
        JScrollPane chartScroll = new JScrollPane(chartPanel);
        chartScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        chartScroll.getVerticalScrollBar().setUnitIncrement(12);

        categoryTableModel = new DefaultTableModel(
                new String[]{"Category", "Txns", "Total Spent", "Share"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable categoryTable = new JTable(categoryTableModel);
        UITheme.styleTable(categoryTable);
        categoryTable.getColumnModel().getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        categoryTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        categoryTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));

        JScrollPane catTableScroll = new JScrollPane(categoryTable);
        catTableScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_BODY);
        tabs.addTab("Bar Chart", chartScroll);
        tabs.addTab("Table View", catTableScroll);
        catCard.add(tabs, BorderLayout.CENTER);

        bgbc.gridx = 1;
        bgbc.weightx = 0.44;
        bgbc.insets = new Insets(0, 0, 0, 0);
        bottomGrid.add(catCard, bgbc);

        gbc.gridy = 2;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        content.add(bottomGrid, gbc);

        add(content, BorderLayout.CENTER);
    }

    /**
     * Fetches live statistics, recent transactions, and category breakdown from MySQL.
     */
    public void refreshData() {
        try {
            ExpenseSummaryData summary = expenseDAO.getDashboardSummary();
            List<Expense> recent = expenseDAO.getRecentExpenses(RECENT_LIMIT);

            dbWarningBanner.setVisible(false);

            totalExpensesVal.setText(UITheme.formatCurrency(summary.getTotalExpenses()));
            todayExpensesVal.setText(UITheme.formatCurrency(summary.getTodayExpenses()));
            monthExpensesVal.setText(UITheme.formatCurrency(summary.getPeriodExpenses()));
            String monthLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                    + " • " + summary.getPeriodTransactionCount() + " txn(s)";
            monthSubLabel.setText(monthLabel);

            txnCountVal.setText(String.valueOf(summary.getTransactionCount()));
            highestCatVal.setText(summary.getHighestCategory());
            if (summary.getHighestCategoryAmount().compareTo(BigDecimal.ZERO) > 0) {
                highestCatSubLabel.setText(UITheme.formatCurrency(summary.getHighestCategoryAmount()) + " spent overall");
            } else {
                highestCatSubLabel.setText("No expenses recorded yet");
            }

            // Populate recent transactions table
            currentRecentExpenses = recent;
            recentTableModel.setRowCount(0);
            for (Expense exp : recent) {
                recentTableModel.addRow(new Object[]{
                        exp.getExpenseId(),
                        exp.getTitle(),
                        UITheme.formatCurrency(exp.getAmount()),
                        exp.getCategoryName(),
                        Validation.formatDate(exp.getExpenseDate())
                });
            }

            // Populate category table and Graphics2D bar chart
            List<CategoryTotal> totals = summary.getCategoryTotals();
            categoryTableModel.setRowCount(0);
            for (CategoryTotal ct : totals) {
                categoryTableModel.addRow(new Object[]{
                        ct.getCategoryName(),
                        ct.getTransactionCount(),
                        UITheme.formatCurrency(ct.getTotalAmount()),
                        String.format("%.1f%%", ct.getPercentageShare())
                });
            }
            chartPanel.setChartData(totals, "Add expenses to see category spending chart.");

            // Load pending receivables summary separately so missing new tables don't break dashboard
            try {
                ReceivableSummaryData rec = receivableDAO.getSummary();
                toReceiveVal.setText(UITheme.formatCurrency(rec.getTotalPendingAmount()));
                String sub = rec.getActivePeopleCount() + " person(s) • "
                        + rec.getUnsettledCount() + " pending/partial";
                if (rec.getOverdueCount() > 0) {
                    sub += " • " + rec.getOverdueCount() + " overdue";
                }
                toReceiveSubLabel.setText(sub);
            } catch (SQLException recEx) {
                toReceiveVal.setText("--");
                toReceiveSubLabel.setText("Re-run expense_tracker.sql to enable");
            }

        } catch (SQLException ex) {
            String message = DBConnection.formatSqlError(ex);
            dbWarningText.setText("<html><b>Database Offline:</b> " + escapeHtml(message) + "</html>");
            dbWarningBanner.setVisible(true);

            totalExpensesVal.setText("--");
            todayExpensesVal.setText("--");
            monthExpensesVal.setText("--");
            monthSubLabel.setText("Connect MySQL to view data");
            txnCountVal.setText("--");
            highestCatVal.setText("--");
            highestCatSubLabel.setText("Database unavailable");
            toReceiveVal.setText("--");
            toReceiveSubLabel.setText("Database unavailable");

            currentRecentExpenses = new ArrayList<>();
            recentTableModel.setRowCount(0);
            categoryTableModel.setRowCount(0);
            chartPanel.setChartData(new ArrayList<>(), "Database disconnected. Click Configure Database above.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while loading dashboard: " + ex.getMessage(),
                    "Dashboard Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
