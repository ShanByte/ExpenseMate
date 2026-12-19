package gui;

import utility.UITheme;
import utility.Validation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Lightweight modal calendar date picker built strictly with standard Java Swing components.
 */
public class DatePickerDialog extends JDialog {

    private final JComboBox<String> monthCombo;
    private final JComboBox<Integer> yearCombo;
    private final JPanel daysGrid;
    private LocalDate selectedDate;
    private boolean confirmed = false;

    public DatePickerDialog(Window owner, LocalDate initialDate) {
        super(owner, "Select Date", ModalityType.APPLICATION_MODAL);
        this.selectedDate = (initialDate == null) ? LocalDate.now() : initialDate;

        setSize(340, 320);
        setLocationRelativeTo(owner);
        setResizable(false);
        setLayout(new BorderLayout(0, 8));
        getContentPane().setBackground(Color.WHITE);

        // Top controls: Month & Year selectors
        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 10));
        top.setBackground(UITheme.CANVAS_BG);
        top.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.CARD_BORDER));

        monthCombo = new JComboBox<>();
        monthCombo.setFont(UITheme.FONT_BODY);
        for (Month m : Month.values()) {
            monthCombo.addItem(m.getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        }
        monthCombo.setSelectedIndex(selectedDate.getMonthValue() - 1);

        yearCombo = new JComboBox<>();
        yearCombo.setFont(UITheme.FONT_BODY);
        int currentYear = LocalDate.now().getYear();
        int minYear = Math.min(2000, selectedDate.getYear() - 5);
        int maxYear = Math.max(currentYear + 5, selectedDate.getYear() + 5);
        for (int y = minYear; y <= maxYear; y++) {
            yearCombo.addItem(y);
        }
        yearCombo.setSelectedItem(selectedDate.getYear());

        monthCombo.addActionListener(e -> rebuildCalendar());
        yearCombo.addActionListener(e -> rebuildCalendar());

        top.add(monthCombo);
        top.add(yearCombo);
        add(top, BorderLayout.NORTH);

        // Calendar grid
        daysGrid = new JPanel(new GridLayout(0, 7, 3, 3));
        daysGrid.setBackground(Color.WHITE);
        daysGrid.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(daysGrid, BorderLayout.CENTER);

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        footer.setBackground(UITheme.CANVAS_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.CARD_BORDER));

        JButton todayBtn = UITheme.createSecondaryButton("Today");
        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");

        todayBtn.addActionListener(e -> {
            selectedDate = LocalDate.now();
            confirmed = true;
            dispose();
        });
        cancelBtn.addActionListener(e -> dispose());

        footer.add(todayBtn);
        footer.add(cancelBtn);
        add(footer, BorderLayout.SOUTH);

        rebuildCalendar();
    }

    private void rebuildCalendar() {
        daysGrid.removeAll();
        String[] headers = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String h : headers) {
            JLabel lbl = new JLabel(h, SwingConstants.CENTER);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
            lbl.setForeground(UITheme.TEXT_MUTED);
            daysGrid.add(lbl);
        }

        int month = monthCombo.getSelectedIndex() + 1;
        Integer yearObj = (Integer) yearCombo.getSelectedItem();
        int year = (yearObj == null) ? LocalDate.now().getYear() : yearObj;

        YearMonth ym = YearMonth.of(year, month);
        LocalDate first = ym.atDay(1);
        int startOffset = first.getDayOfWeek() == DayOfWeek.SUNDAY ? 0 : first.getDayOfWeek().getValue();

        for (int i = 0; i < startOffset; i++) {
            daysGrid.add(new JLabel(""));
        }

        LocalDate today = LocalDate.now();
        for (int day = 1; day <= ym.lengthOfMonth(); day++) {
            LocalDate date = ym.atDay(day);
            JButton btn = new JButton(String.valueOf(day));
            btn.setFont(UITheme.FONT_SMALL);
            btn.setFocusPainted(false);
            btn.setOpaque(true);
            btn.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));

            if (date.equals(selectedDate)) {
                btn.setBackground(UITheme.PRIMARY);
                btn.setForeground(Color.WHITE);
            } else if (date.equals(today)) {
                btn.setBackground(new Color(224, 231, 255));
                btn.setForeground(UITheme.PRIMARY_DARK);
            } else {
                btn.setBackground(Color.WHITE);
                btn.setForeground(UITheme.TEXT_PRIMARY);
            }

            btn.addActionListener(e -> {
                selectedDate = date;
                confirmed = true;
                dispose();
            });
            daysGrid.add(btn);
        }

        daysGrid.revalidate();
        daysGrid.repaint();
    }

    /**
     * Convenience helper that opens the modal picker and returns YYYY-MM-DD or null if cancelled.
     */
    public static String pickDate(Component parent, String currentText) {
        LocalDate initial = LocalDate.now();
        if (currentText != null && !currentText.trim().isEmpty()) {
            try {
                initial = Validation.validateDate(currentText);
            } catch (RuntimeException ignored) {
                initial = LocalDate.now();
            }
        }
        Window owner = (parent instanceof Window w) ? w : javax.swing.SwingUtilities.getWindowAncestor(parent);
        DatePickerDialog dialog = new DatePickerDialog(owner, initial);
        dialog.setVisible(true);
        return dialog.confirmed ? Validation.formatDate(dialog.selectedDate) : null;
    }
}
