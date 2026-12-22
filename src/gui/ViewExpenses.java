package gui;

import dao.CategoryDAO;
import dao.ExpenseDAO;
import dao.ReceivableDAO;
import database.DBConnection;
import model.Category;
import model.Expense;
import utility.UITheme;
import utility.Validation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Modules 3, 5 & 6: View All Expenses, Delete Expense, and Search & Filter panel.
 * Retrieves actual records from MySQL via PreparedStatement.
 */
public class ViewExpenses extends JPanel {

    private final MainFrame mainFrame;
    private final ExpenseDAO expenseDAO;
    private final CategoryDAO categoryDAO;
    private final ReceivableDAO receivableDAO;

    // Filter controls
    private final JTextField searchTitleField;
    private final JTextField searchIdField;
    private final JComboBox<Category> categoryFilterCombo;
    private final JTextField exactDateField;
    private final JTextField fromDateField;
    private final JTextField toDateField;
    private final JTextField minAmountField;
    private final JTextField maxAmountField;

    // Results table & status
    private final DefaultTableModel tableModel;
    private final JTable expenseTable;
    private final JLabel statusLabel;
    private List<Expense> displayedExpenses = new ArrayList<>();
    private boolean filtersActive = false;

    public ViewExpenses(MainFrame mainFrame, ExpenseDAO expenseDAO,
                        CategoryDAO categoryDAO, ReceivableDAO receivableDAO) {
        this.mainFrame = mainFrame;
        this.expenseDAO = expenseDAO;
        this.categoryDAO = categoryDAO;
        this.receivableDAO = receivableDAO;

        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(this, 20, 24, 20, 24);

        // Header
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.add(UITheme.createPageHeader("View & Search Expenses",
                "Browse, filter, edit, or delete expenses stored in MySQL"), BorderLayout.WEST);
        JButton addNewBtn = UITheme.createPrimaryButton("+ Add Expense");
        addNewBtn.addActionListener(e -> mainFrame.navigateTo(MainFrame.CARD_ADD));
        headerRow.add(addNewBtn, BorderLayout.EAST);

        // Search & Filter Card
        JPanel filterCard = UITheme.createCardPanel(14);
        filterCard.setLayout(new BorderLayout(0, 10));

        JLabel filterHeading = new JLabel("Search & Filter");
        filterHeading.setFont(UITheme.FONT_SECTION);
        filterHeading.setForeground(UITheme.TEXT_PRIMARY);
        filterCard.add(filterHeading, BorderLayout.NORTH);

        JPanel fGrid = new JPanel(new GridBagLayout());
        fGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        searchTitleField = UITheme.createTextField(16);
        searchTitleField.setToolTipText("Search expense title (partial match)");
        searchIdField = UITheme.createTextField(8);
        searchIdField.setToolTipText("Exact Expense ID number");
        categoryFilterCombo = UITheme.createComboBox();

        exactDateField = UITheme.createTextField(10);
        exactDateField.setToolTipText("YYYY-MM-DD");
        fromDateField = UITheme.createTextField(10);
        fromDateField.setToolTipText("Start date (YYYY-MM-DD)");
        toDateField = UITheme.createTextField(10);
        toDateField.setToolTipText("End date (YYYY-MM-DD)");

        minAmountField = UITheme.createTextField(8);
        minAmountField.setToolTipText("Minimum amount");
        maxAmountField = UITheme.createTextField(8);
        maxAmountField.setToolTipText("Maximum amount");

        // Row 0: Title, Expense ID, Category
        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("Title:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.4; fGrid.add(searchTitleField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("Expense ID:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.2; fGrid.add(searchIdField, gbc);
        gbc.gridx = 4; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("Category:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.4; fGrid.add(categoryFilterCombo, gbc);

        // Row 1: Exact Date, From Date, To Date
        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("Exact Date:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35; fGrid.add(wrapWithPicker(exactDateField), gbc);
        gbc.gridx = 2; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("From Date:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.32; fGrid.add(wrapWithPicker(fromDateField), gbc);
        gbc.gridx = 4; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("To Date:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.33; fGrid.add(wrapWithPicker(toDateField), gbc);

        // Row 2: Min Amount, Max Amount, Filter Buttons
        gbc.gridy = 2;
        gbc.gridx = 0; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("Min Amount:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25; fGrid.add(minAmountField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; fGrid.add(UITheme.createFormLabel("Max Amount:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.25; fGrid.add(maxAmountField, gbc);

        JPanel filterBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterBtnPanel.setOpaque(false);
        JButton applyBtn = UITheme.createPrimaryButton("Apply Filters");
        JButton clearBtn = UITheme.createSecondaryButton("Clear Filters");
        filterBtnPanel.add(clearBtn);
        filterBtnPanel.add(applyBtn);

        gbc.gridx = 4;
        gbc.gridwidth = 2;
        gbc.weightx = 0.5;
        fGrid.add(filterBtnPanel, gbc);
        gbc.gridwidth = 1;

        filterCard.add(fGrid, BorderLayout.CENTER);

        JPanel northWrap = new JPanel(new BorderLayout(0, 12));
        northWrap.setOpaque(false);
        northWrap.add(headerRow, BorderLayout.NORTH);
        northWrap.add(filterCard, BorderLayout.SOUTH);
        add(northWrap, BorderLayout.NORTH);

        // Table Card
        JPanel tableCard = UITheme.createCardPanel(14);
        tableCard.setLayout(new BorderLayout(0, 10));

        JPanel actionBar = new JPanel(new BorderLayout(10, 0));
        actionBar.setOpaque(false);
        statusLabel = new JLabel("Showing 0 record(s) | Total: " + UITheme.formatCurrency(BigDecimal.ZERO));
        statusLabel.setFont(UITheme.FONT_BODY_BOLD);
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);
        actionBar.add(statusLabel, BorderLayout.WEST);

        JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rowButtons.setOpaque(false);
        JButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        JButton splitBtn = UITheme.createSuccessButton("Split Expense");
        JButton editBtn = UITheme.createPrimaryButton("Edit Selected");
        JButton deleteBtn = UITheme.createDangerButton("Delete Selected");
        rowButtons.add(refreshBtn);
        rowButtons.add(splitBtn);
        rowButtons.add(editBtn);
        rowButtons.add(deleteBtn);
        actionBar.add(rowButtons, BorderLayout.EAST);
        tableCard.add(actionBar, BorderLayout.NORTH);

        String[] columns = {"Expense ID", "Title", "Amount", "Category", "Date", "Description"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        expenseTable = new JTable(tableModel);
        UITheme.styleTable(expenseTable);
        expenseTable.getColumnModel().getColumn(0).setPreferredWidth(85);
        expenseTable.getColumnModel().getColumn(0).setMaxWidth(100);
        expenseTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        expenseTable.getColumnModel().getColumn(2).setPreferredWidth(115);
        expenseTable.getColumnModel().getColumn(3).setPreferredWidth(120);
        expenseTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        expenseTable.getColumnModel().getColumn(5).setPreferredWidth(280);

        expenseTable.getColumnModel().getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        expenseTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        expenseTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));

        expenseTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && expenseTable.getSelectedRow() >= 0) {
                    editSelectedExpense();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(expenseTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        tableCard.add(scrollPane, BorderLayout.CENTER);

        JLabel footerTip = new JLabel("Select a row to edit or delete. Double-clicking a row opens Update Expense directly.");
        footerTip.setFont(UITheme.FONT_SMALL);
        footerTip.setForeground(UITheme.TEXT_MUTED);
        tableCard.add(footerTip, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);

        // Wire event listeners
        applyBtn.addActionListener(e -> applyFilters(true));
        clearBtn.addActionListener(e -> clearFilters());
        refreshBtn.addActionListener(e -> {
            if (filtersActive) {
                applyFilters(false);
            } else {
                refreshData();
            }
        });
        splitBtn.addActionListener(e -> splitSelectedExpense());
        editBtn.addActionListener(e -> editSelectedExpense());
        deleteBtn.addActionListener(e -> deleteSelectedExpense());

        // Enter key triggers search
        java.awt.event.ActionListener enterSearch = e -> applyFilters(true);
        searchTitleField.addActionListener(enterSearch);
        searchIdField.addActionListener(enterSearch);
        exactDateField.addActionListener(enterSearch);
        fromDateField.addActionListener(enterSearch);
        toDateField.addActionListener(enterSearch);
        minAmountField.addActionListener(enterSearch);
        maxAmountField.addActionListener(enterSearch);
    }

    private JPanel wrapWithPicker(JTextField field) {
        JPanel p = new JPanel(new BorderLayout(4, 0));
        p.setOpaque(false);
        JButton pickBtn = UITheme.createSecondaryButton("...");
        pickBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        pickBtn.setToolTipText("Pick date from calendar");
        pickBtn.addActionListener(e -> {
            String picked = DatePickerDialog.pickDate(this, field.getText());
            if (picked != null) {
                field.setText(picked);
            }
        });
        p.add(field, BorderLayout.CENTER);
        p.add(pickBtn, BorderLayout.EAST);
        return p;
    }

    /**
     * Reloads categories and all expense records (preserving current filter if active).
     */
    public void refreshData() {
        loadCategoryFilterOptions();
        if (filtersActive) {
            applyFilters(false);
            return;
        }
        try {
            List<Expense> expenses = expenseDAO.getAllExpenses();
            populateTable(expenses, false);
        } catch (SQLException ex) {
            tableModel.setRowCount(0);
            displayedExpenses = new ArrayList<>();
            statusLabel.setText("Database unavailable — cannot load expenses.");
        }
    }

    private void loadCategoryFilterOptions() {
        Category selected = (Category) categoryFilterCombo.getSelectedItem();
        categoryFilterCombo.removeAllItems();
        Category allOption = new Category(0, "All Categories");
        categoryFilterCombo.addItem(allOption);
        try {
            for (Category c : categoryDAO.getAllCategories()) {
                categoryFilterCombo.addItem(c);
            }
            if (selected != null) {
                categoryFilterCombo.setSelectedItem(selected);
            }
        } catch (SQLException ignored) {
            // Keep "All Categories" option when offline.
        }
    }

    private void applyFilters(boolean showNoResultDialog) {
        try {
            Integer expenseId = Validation.validateOptionalExpenseId(searchIdField.getText());
            String titleKeyword = searchTitleField.getText().trim();

            Category selectedCat = (Category) categoryFilterCombo.getSelectedItem();
            Integer categoryId = (selectedCat != null && selectedCat.getCategoryId() > 0)
                    ? selectedCat.getCategoryId() : null;

            LocalDate exactDate = Validation.validateOptionalDate(exactDateField.getText(), "Exact Date");
            LocalDate fromDate = Validation.validateOptionalDate(fromDateField.getText(), "From Date");
            LocalDate toDate = Validation.validateOptionalDate(toDateField.getText(), "To Date");
            Validation.validateDateRange(fromDate, toDate);

            BigDecimal minAmount = Validation.validateOptionalFilterAmount(minAmountField.getText(), "Min Amount");
            BigDecimal maxAmount = Validation.validateOptionalFilterAmount(maxAmountField.getText(), "Max Amount");
            Validation.validateAmountRange(minAmount, maxAmount);

            boolean hasAnyFilter = (expenseId != null)
                    || !titleKeyword.isEmpty()
                    || (categoryId != null)
                    || (exactDate != null)
                    || (fromDate != null)
                    || (toDate != null)
                    || (minAmount != null)
                    || (maxAmount != null);

            filtersActive = hasAnyFilter;
            List<Expense> results = expenseDAO.searchExpenses(
                    expenseId, titleKeyword, categoryId, exactDate, fromDate, toDate, minAmount, maxAmount);

            populateTable(results, hasAnyFilter);

            if (showNoResultDialog && results.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "No expenses matched your search/filter criteria.",
                        "No Results Found", JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Filter Number", JOptionPane.WARNING_MESSAGE);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Filter Date", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Filter Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error during search: " + ex.getMessage(),
                    "Unexpected Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearFilters() {
        searchTitleField.setText("");
        searchIdField.setText("");
        if (categoryFilterCombo.getItemCount() > 0) {
            categoryFilterCombo.setSelectedIndex(0);
        }
        exactDateField.setText("");
        fromDateField.setText("");
        toDateField.setText("");
        minAmountField.setText("");
        maxAmountField.setText("");
        filtersActive = false;
        refreshData();
    }

    private void populateTable(List<Expense> expenses, boolean isFiltered) {
        displayedExpenses = expenses;
        tableModel.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;

        for (Expense exp : expenses) {
            tableModel.addRow(new Object[]{
                    exp.getExpenseId(),
                    exp.getTitle(),
                    UITheme.formatCurrency(exp.getAmount()),
                    exp.getCategoryName(),
                    Validation.formatDate(exp.getExpenseDate()),
                    exp.getDescription()
            });
            total = total.add(exp.getAmount());
        }

        if (expenses.isEmpty()) {
            statusLabel.setText(isFiltered
                    ? "No matching expenses found | Total: " + UITheme.formatCurrency(BigDecimal.ZERO)
                    : "No expenses recorded yet | Total: " + UITheme.formatCurrency(BigDecimal.ZERO));
        } else {
            String prefix = isFiltered ? "Filtered: " : "Showing ";
            statusLabel.setText(prefix + expenses.size() + " record(s) | Total: "
                    + UITheme.formatCurrency(total));
        }
    }

    private Expense getSelectedExpense() {
        int row = expenseTable.getSelectedRow();
        if (row < 0 || row >= displayedExpenses.size()) {
            return null;
        }
        return displayedExpenses.get(row);
    }

    private void splitSelectedExpense() {
        Expense selected = getSelectedExpense();
        if (selected == null) {
            JOptionPane.showMessageDialog(this,
                    "Please select an expense row to split with friends.",
                    "No Expense Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SplitExpenseDialog dlg = new SplitExpenseDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), receivableDAO, selected);
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            mainFrame.refreshAllViews();
            mainFrame.navigateTo(MainFrame.CARD_RECEIVABLES);
        }
    }

    private void editSelectedExpense() {
        Expense selected = getSelectedExpense();
        if (selected == null) {
            JOptionPane.showMessageDialog(this,
                    "Please select an expense row from the table first.",
                    "No Expense Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        mainFrame.openUpdateExpense(selected);
    }

    /**
     * Module 5: Confirms and deletes the selected expense from MySQL.
     */
    private void deleteSelectedExpense() {
        Expense selected = getSelectedExpense();
        if (selected == null) {
            JOptionPane.showMessageDialog(this,
                    "Please select an expense row to delete.",
                    "No Expense Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to permanently delete this expense?\n\n"
                        + "Expense ID: #" + selected.getExpenseId() + "\n"
                        + "Title: " + selected.getTitle() + "\n"
                        + "Amount: " + UITheme.formatCurrency(selected.getAmount()) + "\n"
                        + "Date: " + Validation.formatDate(selected.getExpenseDate()),
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean deleted = expenseDAO.deleteExpense(selected.getExpenseId());
            if (deleted) {
                JOptionPane.showMessageDialog(this,
                        "Expense #" + selected.getExpenseId() + " deleted successfully.",
                        "Deleted", JOptionPane.INFORMATION_MESSAGE);
                mainFrame.refreshAllViews();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Expense #" + selected.getExpenseId() + " could not be found. It may already be deleted.",
                        "Delete Failed", JOptionPane.WARNING_MESSAGE);
                mainFrame.refreshAllViews();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while deleting expense: " + ex.getMessage(),
                    "Unexpected Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
