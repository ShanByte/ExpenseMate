package gui;

import dao.CategoryDAO;
import dao.ExpenseDAO;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Module 4: Update Expense screen.
 * Allows selecting a record from the table (or arriving pre-populated from ViewExpenses),
 * modifying its fields with validation, saving updates to MySQL, or deleting it.
 */
public class UpdateExpense extends JPanel {

    private final MainFrame mainFrame;
    private final ExpenseDAO expenseDAO;
    private final CategoryDAO categoryDAO;

    // Selection table
    private final JTextField quickSearchField;
    private final DefaultTableModel tableModel;
    private final JTable expenseTable;
    private List<Expense> tableExpenses = new ArrayList<>();
    private Expense currentExpense = null;

    // Form fields
    private final JTextField idField;
    private final JTextField titleField;
    private final JTextField amountField;
    private final JComboBox<Category> categoryCombo;
    private final JTextField dateField;
    private final JTextArea descriptionArea;
    private final JLabel charCountLabel;

    private final JButton saveBtn;
    private final JButton deleteBtn;
    private final JButton resetBtn;
    private final JButton pickDateBtn;

    public UpdateExpense(MainFrame mainFrame, ExpenseDAO expenseDAO, CategoryDAO categoryDAO) {
        this.mainFrame = mainFrame;
        this.expenseDAO = expenseDAO;
        this.categoryDAO = categoryDAO;

        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(this, 20, 24, 20, 24);

        // Header
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.add(UITheme.createPageHeader("Update Expense",
                "Select any expense from the table below to auto-populate and edit its details"),
                BorderLayout.WEST);
        JButton refreshBtn = UITheme.createSecondaryButton("Refresh List");
        refreshBtn.addActionListener(e -> refreshData());
        headerRow.add(refreshBtn, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);

        // Main area: Selection table (top) + Edit form (bottom)
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints bgbc = new GridBagConstraints();
        bgbc.gridx = 0;
        bgbc.fill = GridBagConstraints.BOTH;
        bgbc.weightx = 1.0;

        // Top Card: Table selector
        JPanel selectCard = UITheme.createCardPanel(12);
        selectCard.setLayout(new BorderLayout(0, 8));

        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        JLabel selectLabel = new JLabel("1. Select an Expense to Edit");
        selectLabel.setFont(UITheme.FONT_SECTION);
        selectLabel.setForeground(UITheme.TEXT_PRIMARY);
        searchRow.add(selectLabel, BorderLayout.WEST);

        JPanel searchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchControls.setOpaque(false);
        quickSearchField = UITheme.createTextField(16);
        quickSearchField.setToolTipText("Filter by title keyword");
        JButton findBtn = UITheme.createSecondaryButton("Find");
        JButton clearFindBtn = UITheme.createSecondaryButton("Show All");
        findBtn.addActionListener(e -> loadTable(quickSearchField.getText().trim()));
        clearFindBtn.addActionListener(e -> {
            quickSearchField.setText("");
            loadTable("");
        });
        quickSearchField.addActionListener(e -> loadTable(quickSearchField.getText().trim()));
        searchControls.add(new JLabel("Title:"));
        searchControls.add(quickSearchField);
        searchControls.add(findBtn);
        searchControls.add(clearFindBtn);
        searchRow.add(searchControls, BorderLayout.EAST);
        selectCard.add(searchRow, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"Expense ID", "Title", "Amount", "Category", "Date", "Description"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        expenseTable = new JTable(tableModel);
        UITheme.styleTable(expenseTable);
        expenseTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        expenseTable.getColumnModel().getColumn(0).setMaxWidth(95);
        expenseTable.getColumnModel().getColumn(1).setPreferredWidth(190);
        expenseTable.getColumnModel().getColumn(2).setPreferredWidth(105);
        expenseTable.getColumnModel().getColumn(3).setPreferredWidth(115);
        expenseTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        expenseTable.getColumnModel().getColumn(5).setPreferredWidth(240);
        expenseTable.getColumnModel().getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        expenseTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        expenseTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));

        expenseTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = expenseTable.getSelectedRow();
                if (row >= 0 && row < tableExpenses.size()) {
                    populateForm(tableExpenses.get(row));
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(expenseTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        selectCard.add(tableScroll, BorderLayout.CENTER);

        bgbc.gridy = 0;
        bgbc.weighty = 0.48;
        bgbc.insets = new Insets(0, 0, 14, 0);
        body.add(selectCard, bgbc);

        // Bottom Card: Edit Form
        JPanel formCard = UITheme.createCardPanel(16);
        formCard.setLayout(new BorderLayout(0, 12));

        JLabel formHeading = new JLabel("2. Modify Expense Details");
        formHeading.setFont(UITheme.FONT_SECTION);
        formHeading.setForeground(UITheme.TEXT_PRIMARY);
        formCard.add(formHeading, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        idField = UITheme.createTextField(10);
        idField.setEditable(false);
        idField.setBackground(new Color(248, 250, 252));
        idField.setForeground(UITheme.TEXT_MUTED);

        titleField = UITheme.createTextField(20);
        amountField = UITheme.createTextField(12);
        categoryCombo = UITheme.createComboBox();
        dateField = UITheme.createTextField(12);

        JPanel dateWrap = new JPanel(new BorderLayout(6, 0));
        dateWrap.setOpaque(false);
        pickDateBtn = UITheme.createSecondaryButton("Pick");
        pickDateBtn.addActionListener(e -> {
            String chosen = DatePickerDialog.pickDate(this, dateField.getText());
            if (chosen != null) {
                dateField.setText(chosen);
            }
        });
        dateWrap.add(dateField, BorderLayout.CENTER);
        dateWrap.add(pickDateBtn, BorderLayout.EAST);

        descriptionArea = new JTextArea(3, 24);
        descriptionArea.setFont(UITheme.FONT_BODY);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1));

        charCountLabel = new JLabel("0 / " + Validation.MAX_DESCRIPTION_LENGTH + " characters");
        charCountLabel.setFont(UITheme.FONT_SMALL);
        charCountLabel.setForeground(UITheme.TEXT_MUTED);
        descriptionArea.getDocument().addDocumentListener(new DocumentListener() {
            private void updateCount() {
                int len = descriptionArea.getText().length();
                charCountLabel.setText(len + " / " + Validation.MAX_DESCRIPTION_LENGTH + " characters");
                charCountLabel.setForeground(len > Validation.MAX_DESCRIPTION_LENGTH
                        ? UITheme.DANGER : UITheme.TEXT_MUTED);
            }
            @Override public void insertUpdate(DocumentEvent e) { updateCount(); }
            @Override public void removeUpdate(DocumentEvent e) { updateCount(); }
            @Override public void changedUpdate(DocumentEvent e) { updateCount(); }
        });

        JPanel descWrap = new JPanel(new BorderLayout(0, 3));
        descWrap.setOpaque(false);
        descWrap.add(descScroll, BorderLayout.CENTER);
        descWrap.add(charCountLabel, BorderLayout.SOUTH);

        // Two-column compact form layout
        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0; form.add(UITheme.createFormLabel("Expense ID:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.45; form.add(idField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; form.add(UITheme.createFormLabel("Title *:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.55; form.add(titleField, gbc);

        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 0; form.add(UITheme.createFormLabel("Amount (" + UITheme.CURRENCY_SYMBOL + ") *:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.45; form.add(amountField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; form.add(UITheme.createFormLabel("Category *:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.55; form.add(categoryCombo, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0; gbc.weightx = 0; form.add(UITheme.createFormLabel("Date (YYYY-MM-DD) *:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.45; form.add(dateWrap, gbc);
        gbc.gridx = 2; gbc.weightx = 0; gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(UITheme.createFormLabel("Description:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.55; gbc.anchor = GridBagConstraints.WEST;
        form.add(descWrap, gbc);

        formCard.add(form, BorderLayout.CENTER);

        // Action buttons
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton clearBtn = UITheme.createSecondaryButton("Clear Selection");
        resetBtn = UITheme.createSecondaryButton("Reset Form");
        deleteBtn = UITheme.createDangerButton("Delete Expense");
        saveBtn = UITheme.createSuccessButton("Save Changes");

        clearBtn.addActionListener(e -> clearForm());
        resetBtn.addActionListener(e -> {
            if (currentExpense != null) {
                populateForm(currentExpense);
            }
        });
        deleteBtn.addActionListener(e -> handleDelete());
        saveBtn.addActionListener(e -> handleUpdate());

        actions.add(clearBtn);
        actions.add(resetBtn);
        actions.add(deleteBtn);
        actions.add(saveBtn);
        formCard.add(actions, BorderLayout.SOUTH);

        bgbc.gridy = 1;
        bgbc.weighty = 0.52;
        bgbc.insets = new Insets(0, 0, 0, 0);
        body.add(formCard, bgbc);

        add(body, BorderLayout.CENTER);
        setFormEnabled(false);
    }

    /**
     * Reloads categories and expense rows from MySQL.
     */
    public void refreshData() {
        loadCategories();
        loadTable(quickSearchField.getText().trim());
    }

    private void loadCategories() {
        Category previous = (Category) categoryCombo.getSelectedItem();
        categoryCombo.removeAllItems();
        try {
            for (Category c : categoryDAO.getAllCategories()) {
                categoryCombo.addItem(c);
            }
            if (previous != null) {
                categoryCombo.setSelectedItem(previous);
            }
        } catch (SQLException ignored) {
            // Leave empty when DB is unreachable.
        }
    }

    private void loadTable(String keyword) {
        int previouslySelectedId = (currentExpense == null) ? -1 : currentExpense.getExpenseId();
        tableModel.setRowCount(0);
        tableExpenses = new ArrayList<>();
        try {
            List<Expense> results = keyword.isEmpty()
                    ? expenseDAO.getAllExpenses()
                    : expenseDAO.searchExpenses(keyword);
            tableExpenses = results;
            int selectRow = -1;
            for (int i = 0; i < results.size(); i++) {
                Expense exp = results.get(i);
                tableModel.addRow(new Object[]{
                        exp.getExpenseId(),
                        exp.getTitle(),
                        UITheme.formatCurrency(exp.getAmount()),
                        exp.getCategoryName(),
                        Validation.formatDate(exp.getExpenseDate()),
                        exp.getDescription()
                });
                if (exp.getExpenseId() == previouslySelectedId) {
                    selectRow = i;
                }
            }
            if (selectRow >= 0) {
                expenseTable.setRowSelectionInterval(selectRow, selectRow);
            }
        } catch (SQLException ex) {
            // Keep table empty silently during global refresh (Dashboard banner informs user).
        }
    }

    /**
     * Called externally (from ViewExpenses or Dashboard) to open a specific record ready for editing.
     */
    public void loadExpenseForEditing(Expense expense) {
        if (expense == null) {
            return;
        }
        currentExpense = expense;
        loadCategories();
        quickSearchField.setText("");
        loadTable("");

        // Highlight the matching row in the table if present
        for (int i = 0; i < tableExpenses.size(); i++) {
            if (tableExpenses.get(i).getExpenseId() == expense.getExpenseId()) {
                expenseTable.setRowSelectionInterval(i, i);
                expenseTable.scrollRectToVisible(expenseTable.getCellRect(i, 0, true));
                break;
            }
        }
        populateForm(expense);
        titleField.requestFocusInWindow();
    }

    private void populateForm(Expense expense) {
        currentExpense = expense;
        idField.setText(String.valueOf(expense.getExpenseId()));
        titleField.setText(expense.getTitle());
        amountField.setText(UITheme.formatPlainAmount(expense.getAmount()));
        dateField.setText(Validation.formatDate(expense.getExpenseDate()));
        descriptionArea.setText(expense.getDescription());

        // Select matching Category object
        for (int i = 0; i < categoryCombo.getItemCount(); i++) {
            Category c = categoryCombo.getItemAt(i);
            if (c.getCategoryId() == expense.getCategoryId()) {
                categoryCombo.setSelectedIndex(i);
                break;
            }
        }
        setFormEnabled(true);
    }

    private void clearForm() {
        currentExpense = null;
        expenseTable.clearSelection();
        idField.setText("");
        titleField.setText("");
        amountField.setText("");
        if (categoryCombo.getItemCount() > 0) {
            categoryCombo.setSelectedIndex(0);
        }
        dateField.setText("");
        descriptionArea.setText("");
        setFormEnabled(false);
    }

    private void setFormEnabled(boolean enabled) {
        titleField.setEnabled(enabled);
        amountField.setEnabled(enabled);
        categoryCombo.setEnabled(enabled);
        dateField.setEnabled(enabled);
        pickDateBtn.setEnabled(enabled);
        descriptionArea.setEnabled(enabled);
        saveBtn.setEnabled(enabled);
        deleteBtn.setEnabled(enabled);
        resetBtn.setEnabled(enabled);
    }

    private void handleUpdate() {
        if (currentExpense == null) {
            JOptionPane.showMessageDialog(this, "Please select an expense to update.",
                    "No Expense Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Category selectedCategory = (Category) categoryCombo.getSelectedItem();
            Expense updated = Validation.validateExpense(
                    currentExpense.getExpenseId(),
                    titleField.getText(),
                    amountField.getText(),
                    selectedCategory,
                    dateField.getText(),
                    descriptionArea.getText()
            );

            boolean saved = expenseDAO.updateExpense(updated);
            if (saved) {
                currentExpense = updated;
                JOptionPane.showMessageDialog(this,
                        "Expense #" + updated.getExpenseId() + " updated successfully!",
                        "Update Confirmed", JOptionPane.INFORMATION_MESSAGE);
                mainFrame.refreshAllViews();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Could not update Expense #" + updated.getExpenseId()
                                + ". It may have been deleted.",
                        "Update Failed", JOptionPane.WARNING_MESSAGE);
                clearForm();
                mainFrame.refreshAllViews();
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Amount Input", JOptionPane.WARNING_MESSAGE);
            amountField.requestFocusInWindow();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Date Input", JOptionPane.WARNING_MESSAGE);
            dateField.requestFocusInWindow();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while updating expense: " + ex.getMessage(),
                    "Unexpected Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDelete() {
        if (currentExpense == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete Expense #" + currentExpense.getExpenseId() + " ("
                        + currentExpense.getTitle() + " — "
                        + UITheme.formatCurrency(currentExpense.getAmount()) + ")?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (expenseDAO.deleteExpense(currentExpense.getExpenseId())) {
                JOptionPane.showMessageDialog(this,
                        "Expense #" + currentExpense.getExpenseId() + " deleted successfully.",
                        "Deleted", JOptionPane.INFORMATION_MESSAGE);
                clearForm();
                mainFrame.refreshAllViews();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Expense record was not found.",
                        "Delete Failed", JOptionPane.WARNING_MESSAGE);
                clearForm();
                mainFrame.refreshAllViews();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
