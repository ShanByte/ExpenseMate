package gui;

import dao.ReceivableDAO;
import database.DBConnection;
import model.Expense;
import model.Receivable;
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
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal dialog allowing users to split an existing expense with one or more friends,
 * creating linked receivable entries in a single transaction.
 */
public class SplitExpenseDialog extends JDialog {

    private final ReceivableDAO receivableDAO;
    private final Expense expense;

    private final JTextField namesField;
    private final JRadioButton equalSplitRadio;
    private final JRadioButton customAmountRadio;
    private final JCheckBox includeMyselfCheck;
    private final JTextField customAmountField;
    private final JTextField dueDateField;
    private final JTextField noteField;
    private final JLabel previewLabel;
    private boolean saved = false;

    public SplitExpenseDialog(Window owner, ReceivableDAO receivableDAO, Expense expense) {
        super(owner, "Split Expense #" + expense.getExpenseId(), ModalityType.APPLICATION_MODAL);
        this.receivableDAO = receivableDAO;
        this.expense = expense;

        setSize(520, 450);
        setLocationRelativeTo(owner);
        setResizable(false);
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UITheme.CANVAS_BG);

        JPanel card = UITheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        // Expense summary header
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        JLabel title = new JLabel("Split: " + expense.getTitle());
        title.setFont(UITheme.FONT_SECTION);
        title.setForeground(UITheme.TEXT_PRIMARY);
        JLabel sub = new JLabel("<html>Expense ID <b>#" + expense.getExpenseId()
                + "</b> • Total Paid: <b>" + UITheme.formatCurrency(expense.getAmount())
                + "</b> • Date: " + Validation.formatDate(expense.getExpenseDate()) + "</html>");
        sub.setFont(UITheme.FONT_SMALL);
        sub.setForeground(UITheme.TEXT_SECONDARY);
        header.add(title, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        card.add(header, BorderLayout.NORTH);

        // Form
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        namesField = UITheme.createTextField(22);
        namesField.setToolTipText("Enter one name or multiple names separated by commas (e.g., Rahul, Priya)");

        equalSplitRadio = new JRadioButton("Equal Split", true);
        customAmountRadio = new JRadioButton("Custom Amount per Person", false);
        equalSplitRadio.setOpaque(false);
        customAmountRadio.setOpaque(false);
        equalSplitRadio.setFont(UITheme.FONT_BODY);
        customAmountRadio.setFont(UITheme.FONT_BODY);
        ButtonGroup group = new ButtonGroup();
        group.add(equalSplitRadio);
        group.add(customAmountRadio);

        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        modePanel.setOpaque(false);
        modePanel.add(equalSplitRadio);
        modePanel.add(customAmountRadio);

        includeMyselfCheck = new JCheckBox("Include myself in equal split (divide by friends + 1)", true);
        includeMyselfCheck.setOpaque(false);
        includeMyselfCheck.setFont(UITheme.FONT_SMALL);
        includeMyselfCheck.setForeground(UITheme.TEXT_SECONDARY);

        customAmountField = UITheme.createTextField(12);
        customAmountField.setEnabled(false);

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

        noteField = UITheme.createTextField(22);
        noteField.setText("Split of: " + expense.getTitle() + " (Expense #" + expense.getExpenseId() + ")");

        previewLabel = new JLabel("Enter name(s) to preview each person's share.");
        previewLabel.setFont(UITheme.FONT_BODY_BOLD);
        previewLabel.setForeground(UITheme.PRIMARY_DARK);
        previewLabel.setOpaque(true);
        previewLabel.setBackground(new Color(238, 242, 255));
        previewLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(199, 210, 254), 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        addRow(form, gbc, 0, "Friend(s) *:", namesField);
        gbc.gridx = 1; gbc.gridy = 1;
        JLabel nameHint = new JLabel("Separate multiple names with commas (e.g., Amit, Priya).");
        nameHint.setFont(UITheme.FONT_SMALL);
        nameHint.setForeground(UITheme.TEXT_MUTED);
        form.add(nameHint, gbc);

        addRow(form, gbc, 2, "Split Mode:", modePanel);
        gbc.gridx = 1; gbc.gridy = 3;
        form.add(includeMyselfCheck, gbc);

        addRow(form, gbc, 4, "Custom Share (" + UITheme.CURRENCY_SYMBOL + "):", customAmountField);
        addRow(form, gbc, 5, "Due Date (optional):", dueRow);
        addRow(form, gbc, 6, "Note:", noteField);

        gbc.gridx = 0; gbc.gridy = 7; gbc.gridwidth = 2;
        form.add(previewLabel, gbc);
        gbc.gridwidth = 1;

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

        // Live preview listeners
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePreview(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePreview(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePreview(); }
        };
        namesField.getDocument().addDocumentListener(dl);
        customAmountField.getDocument().addDocumentListener(dl);
        includeMyselfCheck.addActionListener(e -> updatePreview());
        equalSplitRadio.addActionListener(e -> {
            includeMyselfCheck.setEnabled(true);
            customAmountField.setEnabled(false);
            updatePreview();
        });
        customAmountRadio.addActionListener(e -> {
            includeMyselfCheck.setEnabled(false);
            customAmountField.setEnabled(true);
            updatePreview();
        });
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(UITheme.createFormLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(comp, gbc);
    }

    private List<String> parseNames() {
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

    private BigDecimal computePerPersonShare(int friendCount) {
        if (friendCount <= 0) {
            return BigDecimal.ZERO;
        }
        if (equalSplitRadio.isSelected()) {
            int divisor = includeMyselfCheck.isSelected() ? (friendCount + 1) : friendCount;
            return expense.getAmount().divide(BigDecimal.valueOf(divisor), 2, RoundingMode.HALF_UP);
        }
        return Validation.validateAmount(customAmountField.getText());
    }

    private void updatePreview() {
        List<String> names = parseNames();
        if (names.isEmpty()) {
            previewLabel.setText("Enter name(s) to preview each person's share.");
            return;
        }
        try {
            BigDecimal perPerson = computePerPersonShare(names.size());
            BigDecimal totalToReceive = perPerson.multiply(BigDecimal.valueOf(names.size()));
            if (equalSplitRadio.isSelected()) {
                int divisor = includeMyselfCheck.isSelected() ? (names.size() + 1) : names.size();
                previewLabel.setText("Divided by " + divisor + " -> Each owes "
                        + UITheme.formatCurrency(perPerson) + " (Total to receive: "
                        + UITheme.formatCurrency(totalToReceive) + ")");
            } else {
                previewLabel.setText(names.size() + " person(s) x "
                        + UITheme.formatCurrency(perPerson) + " = "
                        + UITheme.formatCurrency(totalToReceive) + " to receive");
            }
        } catch (RuntimeException ex) {
            previewLabel.setText("Enter a valid positive custom amount to preview.");
        }
    }

    private void handleSplitSave() {
        try {
            List<String> names = parseNames();
            if (names.isEmpty()) {
                throw new IllegalArgumentException("Please enter at least one person's name.");
            }
            for (String n : names) {
                Validation.validatePersonName(n);
            }

            BigDecimal share = computePerPersonShare(names.size());
            if (share.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Each person's share must be greater than zero.");
            }
            BigDecimal totalRequested = share.multiply(BigDecimal.valueOf(names.size()));
            if (totalRequested.compareTo(expense.getAmount().add(new BigDecimal("0.05"))) > 0) {
                throw new IllegalArgumentException(
                        "Total receivables (" + UITheme.formatCurrency(totalRequested)
                                + ") exceed the original expense amount ("
                                + UITheme.formatCurrency(expense.getAmount()) + ").");
            }

            LocalDate dueDate = Validation.validateOptionalDate(dueDateField.getText(), "Due Date");
            Validation.validateDueDate(expense.getExpenseDate(), dueDate);
            String note = Validation.validateDescription(noteField.getText());

            List<Receivable> batch = new ArrayList<>();
            for (String name : names) {
                Receivable r = new Receivable();
                r.setPersonName(Validation.validatePersonName(name));
                r.setAmount(share);
                r.setLentDate(expense.getExpenseDate());
                r.setDueDate(dueDate);
                r.setDescription(note);
                r.setExpenseId(expense.getExpenseId());
                batch.add(r);
            }

            receivableDAO.addReceivablesBatch(batch);
            saved = true;

            JOptionPane.showMessageDialog(this,
                    "Created " + batch.size() + " receivable entry/entries!\n\n"
                            + "Expense: #" + expense.getExpenseId() + " - " + expense.getTitle() + "\n"
                            + "Share per person: " + UITheme.formatCurrency(share) + "\n"
                            + "People: " + String.join(", ", names),
                    "Expense Split Saved", JOptionPane.INFORMATION_MESSAGE);
            dispose();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Amount", JOptionPane.WARNING_MESSAGE);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Due Date", JOptionPane.WARNING_MESSAGE);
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
