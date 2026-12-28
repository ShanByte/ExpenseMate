package gui;

import dao.ReceivableDAO;
import database.DBConnection;
import model.Expense;
import model.Receivable;
import utility.InvalidInputException;
import utility.UITheme;
import utility.Validation;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal dialog allowing users to split an existing expense across one or more friends.
 * Supports:
 * - Equal split with exact paisa/cent remainder distribution (never loses or invents 0.01)
 * - True per-person custom amounts via editable table (e.g., Amit 250, Priya 450)
 * - Duplicate-name prevention
 * - Existing-split check warning users before over-splitting the same expense
 */
public class SplitExpenseDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final String MODE_EQUAL = "EQUAL";
    private static final String MODE_CUSTOM = "CUSTOM";

    private final transient ReceivableDAO receivableDAO;
    private final transient Expense expense;
    private transient BigDecimal alreadySplitTotal = BigDecimal.ZERO;

    private final JRadioButton equalSplitRadio;
    private final JRadioButton customAmountRadio;
    private final CardLayout modeCardLayout = new CardLayout();
    private final JPanel modeCards = new JPanel(modeCardLayout);

    // Equal split controls
    private final JTextField namesField;
    private final JCheckBox includeMyselfCheck;

    // Custom per-person controls
    private final DefaultTableModel customTableModel;
    private final JTable customTable;

    // Common controls
    private final JTextField dueDateField;
    private final JTextField noteField;
    private final JLabel previewLabel;
    private boolean saved = false;

    public SplitExpenseDialog(Window owner, ReceivableDAO receivableDAO, Expense expense) {
        super(owner, "Split Expense #" + expense.getExpenseId(), ModalityType.APPLICATION_MODAL);
        this.receivableDAO = receivableDAO;
        this.expense = expense;

        setSize(580, 560);
        setLocationRelativeTo(owner);
        setResizable(false);
        setLayout(new BorderLayout(0, 10));
        getContentPane().setBackground(UITheme.CANVAS_BG);

        JPanel card = UITheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 12));

        // Expense summary header (HTML-escaped!)
        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setOpaque(false);
        JLabel title = new JLabel("Split: " + expense.getTitle());
        title.setFont(UITheme.FONT_SECTION);
        title.setForeground(UITheme.TEXT_PRIMARY);
        JLabel sub = new JLabel("<html>Expense ID <b>#" + expense.getExpenseId()
                + "</b> &bull; Total Paid: <b>" + UITheme.formatCurrency(expense.getAmount())
                + "</b> &bull; Date: " + Validation.formatDate(expense.getExpenseDate()) + "</html>");
        sub.setFont(UITheme.FONT_SMALL);
        sub.setForeground(UITheme.TEXT_SECONDARY);
        header.add(title, BorderLayout.NORTH);
        header.add(sub, BorderLayout.CENTER);

        // Check existing linked receivables for this expense
        List<Receivable> existing = loadExistingSplits();
        if (!existing.isEmpty()) {
            for (Receivable r : existing) {
                alreadySplitTotal = alreadySplitTotal.add(r.getAmount());
            }
            BigDecimal unsplit = expense.getAmount().subtract(alreadySplitTotal);
            if (unsplit.compareTo(BigDecimal.ZERO) < 0) unsplit = BigDecimal.ZERO;
            JLabel warn = new JLabel("<html><b>Already split:</b> " + existing.size()
                    + " entry/entries totaling " + UITheme.formatCurrency(alreadySplitTotal)
                    + ". Remaining unsplit: " + UITheme.formatCurrency(unsplit) + "</html>");
            warn.setFont(UITheme.FONT_SMALL);
            warn.setForeground(new Color(146, 64, 14));
            warn.setOpaque(true);
            warn.setBackground(new Color(254, 243, 199));
            warn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(252, 211, 77), 1),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
            header.add(warn, BorderLayout.SOUTH);
        }
        card.add(header, BorderLayout.NORTH);

        // Body layout
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // Mode selector
        equalSplitRadio = new JRadioButton("Equal Split", true);
        customAmountRadio = new JRadioButton("Custom Amount per Person", false);
        equalSplitRadio.setOpaque(false);
        customAmountRadio.setOpaque(false);
        equalSplitRadio.setFont(UITheme.FONT_BODY_BOLD);
        customAmountRadio.setFont(UITheme.FONT_BODY_BOLD);
        ButtonGroup group = new ButtonGroup();
        group.add(equalSplitRadio);
        group.add(customAmountRadio);

        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        modeRow.setOpaque(false);
        modeRow.add(equalSplitRadio);
        modeRow.add(customAmountRadio);

        // Mode Card 1: Equal Split
        JPanel equalPanel = new JPanel(new GridBagLayout());
        equalPanel.setOpaque(false);
        GridBagConstraints eg = new GridBagConstraints();
        eg.insets = new Insets(4, 2, 4, 2);
        eg.fill = GridBagConstraints.HORIZONTAL;
        eg.anchor = GridBagConstraints.WEST;

        namesField = UITheme.createTextField(24);
        namesField.setToolTipText("Comma-separated names (e.g., Rahul, Priya, Sneha)");
        includeMyselfCheck = new JCheckBox("Include myself in equal split (divide by friends + 1)", true);
        includeMyselfCheck.setOpaque(false);
        includeMyselfCheck.setFont(UITheme.FONT_SMALL);
        includeMyselfCheck.setForeground(UITheme.TEXT_SECONDARY);

        eg.gridx = 0; eg.gridy = 0; eg.weightx = 0;
        equalPanel.add(UITheme.createFormLabel("Friend(s) *:"), eg);
        eg.gridx = 1; eg.weightx = 1;
        equalPanel.add(namesField, eg);
        eg.gridx = 1; eg.gridy = 1;
        JLabel hint = new JLabel("Separate multiple names with commas. Remainder paise handled automatically.");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_MUTED);
        equalPanel.add(hint, eg);
        eg.gridy = 2;
        equalPanel.add(includeMyselfCheck, eg);

        // Mode Card 2: True Custom Per-Person Table
        customTableModel = new DefaultTableModel(new String[]{"Person Name", "Share (" + UITheme.CURRENCY_SYMBOL + ")"}, 0);
        customTableModel.addRow(new Object[]{"", ""});
        customTableModel.addRow(new Object[]{"", ""});
        customTable = new JTable(customTableModel);
        UITheme.styleTable(customTable);
        customTable.setRowHeight(28);
        customTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JScrollPane customScroll = new JScrollPane(customTable);
        customScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        customScroll.setPreferredSize(new java.awt.Dimension(460, 120));

        JPanel customBtnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        customBtnBar.setOpaque(false);
        JButton addRowBtn = UITheme.createSecondaryButton("+ Add Person");
        JButton removeRowBtn = UITheme.createSecondaryButton("Remove Row");
        addRowBtn.addActionListener(e -> customTableModel.addRow(new Object[]{"", ""}));
        removeRowBtn.addActionListener(e -> {
            int row = customTable.getSelectedRow();
            if (row >= 0 && customTableModel.getRowCount() > 1) {
                customTableModel.removeRow(row);
                updatePreview();
            }
        });
        customBtnBar.add(addRowBtn);
        customBtnBar.add(removeRowBtn);

        JPanel customPanel = new JPanel(new BorderLayout(0, 6));
        customPanel.setOpaque(false);
        customPanel.add(customScroll, BorderLayout.CENTER);
        customPanel.add(customBtnBar, BorderLayout.SOUTH);

        modeCards.setOpaque(false);
        modeCards.add(equalPanel, MODE_EQUAL);
        modeCards.add(customPanel, MODE_CUSTOM);

        // Common fields
        dueDateField = UITheme.createTextField(12);
        dueDateField.setToolTipText("Optional YYYY-MM-DD");
        JPanel dueRow = new JPanel(new BorderLayout(6, 0));
        dueRow.setOpaque(false);
        JButton pickBtn = UITheme.createSecondaryButton("Pick");
        pickBtn.addActionListener(e -> {
            String picked = DatePickerDialog.pickDate(this, dueDateField.getText());
            if (picked != null) {
                dueDateField.setText(picked);
            }
        });
        dueRow.add(dueDateField, BorderLayout.CENTER);
        dueRow.add(pickBtn, BorderLayout.EAST);

        noteField = UITheme.createTextField(24);
        noteField.setText("Split of: " + expense.getTitle() + " (Expense #" + expense.getExpenseId() + ")");

        previewLabel = new JLabel("Enter split details to preview exact shares.");
        previewLabel.setFont(UITheme.FONT_SMALL);
        previewLabel.setForeground(UITheme.PRIMARY_DARK);
        previewLabel.setOpaque(true);
        previewLabel.setBackground(new Color(238, 242, 255));
        previewLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(199, 210, 254), 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; gbc.weightx = 1;
        form.add(modeRow, gbc);
        gbc.gridy = 1; gbc.weighty = 1; gbc.fill = GridBagConstraints.BOTH;
        form.add(modeCards, gbc);
        gbc.weighty = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.gridwidth = 1;

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        form.add(UITheme.createFormLabel("Due Date (optional):"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(dueRow, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        form.add(UITheme.createFormLabel("Note:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(noteField, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        form.add(previewLabel, gbc);

        card.add(form, BorderLayout.CENTER);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.setBorder(BorderFactory.createEmptyBorder(14, 14, 0, 14));
        outer.add(card, BorderLayout.CENTER);
        add(outer, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));
        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");
        JButton saveBtn = UITheme.createPrimaryButton("Create Receivable(s)");
        cancelBtn.addActionListener(e -> dispose());
        saveBtn.addActionListener(e -> handleSplitSave());
        actions.add(cancelBtn);
        actions.add(saveBtn);
        add(actions, BorderLayout.SOUTH);

        // Listeners
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePreview(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePreview(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePreview(); }
        };
        namesField.getDocument().addDocumentListener(dl);
        includeMyselfCheck.addActionListener(e -> updatePreview());
        customTableModel.addTableModelListener(e -> updatePreview());

        equalSplitRadio.addActionListener(e -> {
            modeCardLayout.show(modeCards, MODE_EQUAL);
            updatePreview();
        });
        customAmountRadio.addActionListener(e -> {
            modeCardLayout.show(modeCards, MODE_CUSTOM);
            updatePreview();
        });
    }

    private List<Receivable> loadExistingSplits() {
        try {
            return receivableDAO.getReceivablesForExpense(expense.getExpenseId());
        } catch (SQLException ignored) {
            return new ArrayList<>();
        }
    }

    private List<String> parseEqualNames() {
        List<String> names = new ArrayList<>();
        String raw = namesField.getText();
        if (raw == null || raw.trim().isEmpty()) {
            return names;
        }
        for (String part : raw.split(",")) {
            String cleaned = part.trim().replaceAll("\\s+", " ");
            if (!cleaned.isEmpty()) {
                names.add(cleaned);
            }
        }
        return names;
    }

    private void updatePreview() {
        try {
            if (equalSplitRadio.isSelected()) {
                List<String> names = parseEqualNames();
                if (names.isEmpty()) {
                    previewLabel.setText("Enter friend name(s) separated by commas to preview exact shares.");
                    return;
                }
                Validation.validateUniquePersonNames(names);
                List<BigDecimal> shares = Validation.calculateEqualSplitShares(
                        expense.getAmount(), names.size(), includeMyselfCheck.isSelected());
                BigDecimal sumFriends = BigDecimal.ZERO;
                StringBuilder breakdown = new StringBuilder();
                for (int i = 0; i < names.size(); i++) {
                    if (i > 0) breakdown.append(", ");
                    breakdown.append(UITheme.escapeHtml(names.get(i))).append(": ")
                            .append(UITheme.formatCurrency(shares.get(i)));
                    sumFriends = sumFriends.add(shares.get(i));
                }
                BigDecimal yourShare = expense.getAmount().subtract(sumFriends);
                previewLabel.setText("<html>" + breakdown
                        + " &nbsp;|&nbsp; <b>To receive: " + UITheme.formatCurrency(sumFriends) + "</b>"
                        + (includeMyselfCheck.isSelected()
                                ? " (Your share: " + UITheme.formatCurrency(yourShare) + ")" : "")
                        + "</html>");
            } else {
                BigDecimal total = BigDecimal.ZERO;
                int count = 0;
                for (int i = 0; i < customTableModel.getRowCount(); i++) {
                    Object nObj = customTableModel.getValueAt(i, 0);
                    Object aObj = customTableModel.getValueAt(i, 1);
                    String n = (nObj == null) ? "" : nObj.toString().trim();
                    String a = (aObj == null) ? "" : aObj.toString().trim();
                    if (!n.isEmpty() && !a.isEmpty()) {
                        total = total.add(Validation.validateAmount(a));
                        count++;
                    }
                }
                if (count == 0) {
                    previewLabel.setText("Enter person name and custom share in each row.");
                } else {
                    BigDecimal yourShare = expense.getAmount().subtract(total);
                    previewLabel.setText("<html>" + count + " person(s) &bull; <b>To receive: "
                            + UITheme.formatCurrency(total) + "</b>"
                            + " (Remaining / your share: " + UITheme.formatCurrency(yourShare) + ")</html>");
                }
            }
        } catch (RuntimeException ex) {
            previewLabel.setText(ex.getMessage());
        }
    }

    private void handleSplitSave() {
        if (customTable.isEditing() && customTable.getCellEditor() != null) {
            customTable.getCellEditor().stopCellEditing();
        }
        try {
            List<String> names = new ArrayList<>();
            List<BigDecimal> shares = new ArrayList<>();

            if (equalSplitRadio.isSelected()) {
                names = parseEqualNames();
                if (names.isEmpty()) {
                    throw new InvalidInputException("Friends", "Please enter at least one person's name.");
                }
                for (String n : names) {
                    Validation.validatePersonName(n);
                }
                Validation.validateUniquePersonNames(names);
                shares = Validation.calculateEqualSplitShares(
                        expense.getAmount(), names.size(), includeMyselfCheck.isSelected());
            } else {
                for (int i = 0; i < customTableModel.getRowCount(); i++) {
                    Object nObj = customTableModel.getValueAt(i, 0);
                    Object aObj = customTableModel.getValueAt(i, 1);
                    String rawName = (nObj == null) ? "" : nObj.toString().trim();
                    String rawAmt = (aObj == null) ? "" : aObj.toString().trim();
                    if (rawName.isEmpty() && rawAmt.isEmpty()) {
                        continue; // ignore blank template rows
                    }
                    names.add(Validation.validatePersonName(rawName));
                    shares.add(Validation.validateAmount(rawAmt));
                }
                if (names.isEmpty()) {
                    throw new InvalidInputException("Custom Split",
                            "Please enter at least one person and amount in the table.");
                }
                Validation.validateUniquePersonNames(names);
            }

            BigDecimal totalNewShares = BigDecimal.ZERO;
            for (BigDecimal s : shares) {
                if (s.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new InvalidInputException("Share", "Each person's share must be greater than zero.");
                }
                totalNewShares = totalNewShares.add(s);
            }

            BigDecimal combinedTotal = alreadySplitTotal.add(totalNewShares);
            if (combinedTotal.compareTo(expense.getAmount()) > 0) {
                throw new InvalidInputException("Split Total",
                        "Total receivables (" + UITheme.formatCurrency(combinedTotal)
                                + (alreadySplitTotal.compareTo(BigDecimal.ZERO) > 0
                                        ? ", including " + UITheme.formatCurrency(alreadySplitTotal) + " already split"
                                        : "")
                                + ") exceed the original expense amount ("
                                + UITheme.formatCurrency(expense.getAmount()) + ").");
            }

            LocalDate dueDate = Validation.validateOptionalDate(dueDateField.getText(), "Due Date");
            Validation.validateDueDate(expense.getExpenseDate(), dueDate);
            String note = Validation.validateDescription(noteField.getText());

            List<Receivable> batch = new ArrayList<>();
            for (int i = 0; i < names.size(); i++) {
                Receivable r = new Receivable();
                r.setPersonName(Validation.validatePersonName(names.get(i)));
                r.setAmount(shares.get(i));
                r.setLentDate(expense.getExpenseDate());
                r.setDueDate(dueDate);
                r.setDescription(note);
                r.setExpenseId(expense.getExpenseId());
                batch.add(r);
            }

            receivableDAO.addReceivablesBatch(batch);
            saved = true;

            StringBuilder summaryMsg = new StringBuilder();
            summaryMsg.append("Created ").append(batch.size()).append(" receivable entry/entries!\n\n");
            summaryMsg.append("Expense: #").append(expense.getExpenseId()).append(" - ").append(expense.getTitle()).append("\n");
            for (Receivable r : batch) {
                summaryMsg.append("• ").append(r.getPersonName()).append(": ")
                        .append(UITheme.formatCurrency(r.getAmount())).append("\n");
            }
            JOptionPane.showMessageDialog(this, summaryMsg.toString(),
                    "Expense Split Saved", JOptionPane.INFORMATION_MESSAGE);
            dispose();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Amount", JOptionPane.WARNING_MESSAGE);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Due Date", JOptionPane.WARNING_MESSAGE);
        } catch (InvalidInputException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error (" + ex.getFieldName() + ")", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while splitting expense: " + ex.getMessage(),
                    "Unexpected Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
