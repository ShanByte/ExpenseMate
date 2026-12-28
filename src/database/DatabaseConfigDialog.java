package database;

import utility.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;

/**
 * Dialog allowing users to update MySQL connection details without editing source code.
 */
public class DatabaseConfigDialog extends JDialog {

    private final JTextField hostField;
    private final JTextField portField;
    private final JTextField dbNameField;
    private final JTextField userField;
    private final JPasswordField passwordField;
    private final JCheckBox saveToFileCheck;
    private final JCheckBox keepPasswordCheck;
    private final JLabel statusLabel;
    private boolean connectionUpdated = false;

    public DatabaseConfigDialog(JFrame owner) {
        super(owner, "MySQL Database Settings", true);
        setSize(480, 430);
        setLocationRelativeTo(owner);
        setResizable(false);
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UITheme.CANVAS_BG);

        JPanel card = UITheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        JLabel header = new JLabel("Configure MySQL Connection");
        header.setFont(UITheme.FONT_SECTION);
        header.setForeground(UITheme.TEXT_PRIMARY);

        JLabel hint = new JLabel("<html>Defaults match local MySQL installations. "
                + "Run <b>database/expense_tracker.sql</b> before connecting.</html>");
        hint.setFont(UITheme.FONT_SMALL);
        hint.setForeground(UITheme.TEXT_SECONDARY);

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(hint, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        hostField = UITheme.createTextField(18);
        hostField.setText(DBConnection.getHost());

        portField = UITheme.createTextField(18);
        portField.setText(DBConnection.getPort());

        dbNameField = UITheme.createTextField(18);
        dbNameField.setText(DBConnection.getDbName());

        userField = UITheme.createTextField(18);
        userField.setText(DBConnection.getUser());

        passwordField = new JPasswordField(18);
        passwordField.setFont(UITheme.FONT_BODY);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        keepPasswordCheck = new JCheckBox("Keep existing configured password",
                DBConnection.hasPasswordConfigured());
        keepPasswordCheck.setOpaque(false);
        keepPasswordCheck.setFont(UITheme.FONT_SMALL);
        keepPasswordCheck.setForeground(UITheme.TEXT_SECONDARY);
        keepPasswordCheck.setVisible(DBConnection.hasPasswordConfigured());
        passwordField.setEnabled(!keepPasswordCheck.isSelected());
        keepPasswordCheck.addActionListener(e -> {
            passwordField.setEnabled(!keepPasswordCheck.isSelected());
            if (keepPasswordCheck.isSelected()) {
                passwordField.setText("");
            }
        });

        saveToFileCheck = new JCheckBox("Save settings to config/db.properties", true);
        saveToFileCheck.setOpaque(false);
        saveToFileCheck.setFont(UITheme.FONT_SMALL);
        saveToFileCheck.setForeground(UITheme.TEXT_SECONDARY);

        addRow(form, gbc, 0, "Host:", hostField);
        addRow(form, gbc, 1, "Port:", portField);
        addRow(form, gbc, 2, "Database:", dbNameField);
        addRow(form, gbc, 3, "Username:", userField);
        addRow(form, gbc, 4, "Password:", passwordField);

        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.weightx = 1.0;
        form.add(keepPasswordCheck, gbc);

        gbc.gridx = 1;
        gbc.gridy = 6;
        gbc.weightx = 1.0;
        form.add(saveToFileCheck, gbc);

        statusLabel = new JLabel("Current URL: " + DBConnection.getDisplayUrl());
        statusLabel.setFont(UITheme.FONT_SMALL);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 8));
        centerWrap.setOpaque(false);
        centerWrap.add(form, BorderLayout.CENTER);
        centerWrap.add(statusLabel, BorderLayout.SOUTH);
        card.add(centerWrap, BorderLayout.CENTER);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.setBorder(BorderFactory.createEmptyBorder(14, 14, 0, 14));
        outer.add(card, BorderLayout.CENTER);
        add(outer, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));

        JButton testBtn = UITheme.createSecondaryButton("Test Connection");
        JButton saveBtn = UITheme.createPrimaryButton("Save & Connect");
        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");

        testBtn.addActionListener(e -> applyAndTest(false));
        saveBtn.addActionListener(e -> applyAndTest(true));
        cancelBtn.addActionListener(e -> dispose());

        actions.add(testBtn);
        actions.add(saveBtn);
        actions.add(cancelBtn);
        add(actions, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(UITheme.createFormLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void applyAndTest(boolean closeOnSuccess) {
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        String dbName = dbNameField.getText().trim();
        String user = userField.getText().trim();
        String password = (keepPasswordCheck.isVisible() && keepPasswordCheck.isSelected())
                ? DBConnection.getConfiguredPasswordForInternalUse()
                : new String(passwordField.getPassword());

        try {
            int portNum = Integer.parseInt(port);
            if (portNum <= 0 || portNum > 65535) {
                throw new IllegalArgumentException("Port must be between 1 and 65535.");
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric port (default: 3306).",
                    "Invalid Port", JOptionPane.WARNING_MESSAGE);
            return;
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Port", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Test WITHOUT mutating active runtime configuration first!
        String error = DBConnection.testConnection(host, port, dbName, user, password);
        if (error == null) {
            if (closeOnSuccess) {
                try {
                    DBConnection.saveConfiguration(host, port, dbName, user, password,
                            saveToFileCheck.isSelected());
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this,
                            "Could not write config/db.properties: " + ex.getMessage(),
                            "Configuration Warning", JOptionPane.WARNING_MESSAGE);
                }
                connectionUpdated = true;
            }
            String displayUrl = "jdbc:mysql://" + host + ":" + port + "/" + dbName;
            statusLabel.setText("Connected: " + displayUrl);
            statusLabel.setForeground(UITheme.SUCCESS);
            JOptionPane.showMessageDialog(this,
                    "Successfully connected to " + displayUrl + ".",
                    "Connection Successful", JOptionPane.INFORMATION_MESSAGE);
            if (closeOnSuccess) {
                dispose();
            }
        } else {
            statusLabel.setText("Connection failed. Check settings.");
            statusLabel.setForeground(UITheme.DANGER);
            JOptionPane.showMessageDialog(this, error,
                    "Connection Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isConnectionUpdated() {
        return connectionUpdated;
    }
}
