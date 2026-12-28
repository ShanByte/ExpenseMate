package gui;

import dao.ReceivableDAO;
import database.DBConnection;
import model.Receivable;
import utility.UITheme;
import utility.Validation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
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

/**
 * Modal dialog for recording a partial or full repayment against a receivable entry.
 */
public class RecordPaymentDialog extends JDialog {

    private final ReceivableDAO receivableDAO;
    private final Receivable receivable;
    private final JTextField amountField;
    private final JTextField dateField;
    private final JTextField noteField;
    private boolean saved = false;

    public RecordPaymentDialog(Window owner, ReceivableDAO receivableDAO, Receivable receivable) {
        super(owner, "Record Payment — " + receivable.getPersonName(), ModalityType.APPLICATION_MODAL);
        this.receivableDAO = receivableDAO;
        this.receivable = receivable;

        setSize(450, 360);
        setLocationRelativeTo(owner);
        setResizable(false);
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UITheme.CANVAS_BG);

        BigDecimal remaining = receivable.getRemainingAmount();

        JPanel card = UITheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        // Summary header
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        JLabel title = new JLabel("Payment from " + receivable.getPersonName());
        title.setFont(UITheme.FONT_SECTION);
        title.setForeground(UITheme.TEXT_PRIMARY);
        JLabel sub = new JLabel("<html>Entry #" + receivable.getReceivableId()
                + " &bull; Total: <b>" + UITheme.formatCurrency(receivable.getAmount()) + "</b>"
                + " &bull; Received: <b>" + UITheme.formatCurrency(receivable.getReceivedAmount()) + "</b>"
                + " &bull; Remaining: <b style='color:#dc2626'>" + UITheme.formatCurrency(remaining) + "</b></html>");
        sub.setFont(UITheme.FONT_SMALL);
        sub.setForeground(UITheme.TEXT_SECONDARY);
        header.add(title, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        card.add(header, BorderLayout.NORTH);

        // Form fields
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        amountField = UITheme.createTextField(14);
        amountField.setText(UITheme.formatPlainAmount(remaining));

        JPanel amountRow = new JPanel(new BorderLayout(6, 0));
        amountRow.setOpaque(false);
        JButton fullBtn = UITheme.createSecondaryButton("Pay Full");
        fullBtn.addActionListener(e -> amountField.setText(UITheme.formatPlainAmount(remaining)));
        amountRow.add(amountField, BorderLayout.CENTER);
        amountRow.add(fullBtn, BorderLayout.EAST);

        dateField = UITheme.createTextField(12);
        dateField.setText(Validation.formatDate(LocalDate.now()));
        JPanel dateRow = new JPanel(new BorderLayout(6, 0));
        dateRow.setOpaque(false);
        JButton pickBtn = UITheme.createSecondaryButton("Pick");
        pickBtn.addActionListener(e -> {
            String picked = DatePickerDialog.pickDate(this, dateField.getText());
            if (picked != null) {
                dateField.setText(picked);
            }
        });
        dateRow.add(dateField, BorderLayout.CENTER);
        dateRow.add(pickBtn, BorderLayout.EAST);

        noteField = UITheme.createTextField(18);
        noteField.setToolTipText("Optional note (e.g., UPI transfer, cash, partial share)");

        addRow(form, gbc, 0, "Amount (" + UITheme.CURRENCY_SYMBOL + ") *:", amountRow);
        addRow(form, gbc, 1, "Payment Date *:", dateRow);
        addRow(form, gbc, 2, "Note (optional):", noteField);

        gbc.gridx = 1;
        gbc.gridy = 3;
        JLabel hint = new JLabel("Enter less than remaining for a Partial payment.");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_MUTED);
        form.add(hint, gbc);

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
        JButton saveBtn = UITheme.createSuccessButton("Save Payment");
        cancelBtn.addActionListener(e -> dispose());
        saveBtn.addActionListener(e -> handleSave());
        amountField.addActionListener(e -> handleSave());
        noteField.addActionListener(e -> handleSave());
        actions.add(cancelBtn);
        actions.add(saveBtn);
        add(actions, BorderLayout.SOUTH);

        // Give subtle visual feedback on the remaining balance line
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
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

    private void handleSave() {
        try {
            BigDecimal remaining = receivable.getRemainingAmount();
            BigDecimal payAmount = Validation.validatePaymentAmount(amountField.getText(), remaining);
            LocalDate payDate = Validation.validateDate(dateField.getText());
            String note = Validation.validateDescription(noteField.getText());

            receivableDAO.recordPayment(receivable.getReceivableId(), payAmount, payDate, note);
            saved = true;

            BigDecimal newRemaining = remaining.subtract(payAmount);
            String newStatus = Receivable.computeStatus(
                    receivable.getAmount(), receivable.getReceivedAmount().add(payAmount));

            JOptionPane.showMessageDialog(this,
                    "Payment of " + UITheme.formatCurrency(payAmount) + " recorded!\n\n"
                            + "Status: " + newStatus + "\n"
                            + "Remaining Balance: " + UITheme.formatCurrency(newRemaining),
                    "Payment Saved", JOptionPane.INFORMATION_MESSAGE);
            dispose();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Amount", JOptionPane.WARNING_MESSAGE);
            amountField.requestFocusInWindow();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
            dateField.requestFocusInWindow();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while saving payment: " + ex.getMessage(),
                    "Unexpected Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
