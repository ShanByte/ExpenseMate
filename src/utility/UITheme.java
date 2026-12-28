package utility;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Shared visual theme, typography, colors, currency formatting,
 * and reusable Swing component builders for ExpenseMate.
 */
public final class UITheme {

    public static final String CURRENCY_SYMBOL = "\u20B9"; // Indian Rupee (₹)

    // Color Palette — Clean Slate & Indigo
    public static final Color SIDEBAR_BG = new Color(15, 23, 42);         // Deep Navy Slate
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);      // Muted Slate
    public static final Color SIDEBAR_ACTIVE = new Color(79, 70, 229);    // Indigo 600
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);    // Slate 200
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);   // Slate 400

    public static final Color CANVAS_BG = new Color(241, 245, 249);       // Slate 100
    public static final Color CARD_BG = Color.WHITE;
    public static final Color CARD_BORDER = new Color(226, 232, 240);     // Slate 200
    public static final Color TABLE_ALT_ROW = new Color(248, 250, 252);   // Slate 50
    public static final Color TABLE_SELECTION_BG = new Color(224, 231, 255); // Indigo 100
    public static final Color TABLE_SELECTION_FG = new Color(30, 27, 75);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Color PRIMARY = new Color(79, 70, 229);           // Indigo 600
    public static final Color PRIMARY_DARK = new Color(67, 56, 202);
    public static final Color SUCCESS = new Color(5, 150, 105);           // Emerald 600
    public static final Color WARNING = new Color(217, 119, 6);           // Amber 600
    public static final Color DANGER = new Color(220, 38, 38);            // Red 600
    public static final Color INFO = new Color(2, 132, 199);              // Sky 600
    public static final Color NEUTRAL_BTN = new Color(241, 245, 249);

    // Chart palette for category bars
    public static final Color[] CHART_COLORS = {
            new Color(79, 70, 229),   // Indigo
            new Color(14, 165, 233),  // Sky
            new Color(16, 185, 129),  // Emerald
            new Color(245, 158, 11),  // Amber
            new Color(236, 72, 153),  // Pink
            new Color(139, 92, 246),  // Violet
            new Color(239, 68, 68),   // Red
            new Color(100, 116, 139)  // Slate
    };

    // Typography
    public static final Font FONT_APP_TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_PAGE_TITLE = new Font("SansSerif", Font.BOLD, 24);
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 15);
    public static final Font FONT_CARD_LABEL = new Font("SansSerif", Font.BOLD, 11);
    public static final Font FONT_CARD_VALUE = new Font("SansSerif", Font.BOLD, 22);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_BUTTON = new Font("SansSerif", Font.BOLD, 13);

    private static final DecimalFormatSymbols CURRENCY_SYMBOLS = new DecimalFormatSymbols(Locale.US);

    private UITheme() {
    }

    /**
     * Formats a BigDecimal monetary value with the currency symbol (e.g., ₹1,250.00).
     */
    public static String formatCurrency(BigDecimal amount) {
        DecimalFormat df = new DecimalFormat("#,##0.00", CURRENCY_SYMBOLS);
        BigDecimal safe = (amount == null) ? BigDecimal.ZERO : amount;
        return CURRENCY_SYMBOL + df.format(safe);
    }

    /**
     * Escapes special HTML characters before embedding user text in Swing HTML labels.
     */
    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /**
     * Formats a plain numeric amount without symbol for text field editing.
     */
    public static String formatPlainAmount(BigDecimal amount) {
        DecimalFormat df = new DecimalFormat("0.00", CURRENCY_SYMBOLS);
        BigDecimal safe = (amount == null) ? BigDecimal.ZERO : amount;
        return df.format(safe);
    }

    /**
     * Creates a white card panel with subtle border and inner padding.
     */
    public static JPanel createCardPanel(int padding) {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        Border outer = BorderFactory.createLineBorder(CARD_BORDER, 1);
        Border inner = BorderFactory.createEmptyBorder(padding, padding, padding, padding);
        panel.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        return panel;
    }

    /**
     * Creates a dashboard statistic card with a colored top accent bar.
     */
    public static JPanel createStatCard(String labelText, JLabel valueLabel, JLabel subLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accentColor);
                g2.fillRect(0, 0, getWidth(), 4);
                g2.dispose();
            }
        };
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(16, 16, 14, 16)
        ));

        JLabel title = new JLabel(labelText.toUpperCase());
        title.setFont(FONT_CARD_LABEL);
        title.setForeground(TEXT_MUTED);

        valueLabel.setFont(FONT_CARD_VALUE);
        valueLabel.setForeground(TEXT_PRIMARY);

        card.add(title, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);

        if (subLabel != null) {
            subLabel.setFont(FONT_SMALL);
            subLabel.setForeground(TEXT_SECONDARY);
            card.add(subLabel, BorderLayout.SOUTH);
        }
        return card;
    }

    /**
     * Creates a header panel with page title and subtitle.
     */
    public static JPanel createPageHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(FONT_PAGE_TITLE);
        titleLbl.setForeground(TEXT_PRIMARY);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(FONT_BODY);
        subLbl.setForeground(TEXT_SECONDARY);

        header.add(titleLbl, BorderLayout.NORTH);
        header.add(subLbl, BorderLayout.SOUTH);
        return header;
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY, Color.WHITE, PRIMARY_DARK);
    }

    public static JButton createSuccessButton(String text) {
        return createStyledButton(text, SUCCESS, Color.WHITE, new Color(4, 120, 87));
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER, Color.WHITE, new Color(185, 28, 28));
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = createStyledButton(text, NEUTRAL_BTN, TEXT_PRIMARY, new Color(226, 232, 240));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
        return btn;
    }

    private static JButton createStyledButton(String text, Color bg, Color fg, Color hoverBg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BUTTON);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(bg);
                }
            }
        });
        return btn;
    }

    public static JTextField createTextField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        field.setPreferredSize(new Dimension(field.getPreferredSize().width, 34));
        return field;
    }

    public static <T> JComboBox<T> createComboBox() {
        JComboBox<T> box = new JComboBox<>();
        box.setFont(FONT_BODY);
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT_PRIMARY);
        box.setPreferredSize(new Dimension(box.getPreferredSize().width, 34));
        return box;
    }

    public static JLabel createFormLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_BODY_BOLD);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    /**
     * Applies clean styling, alternating row shading, and readable spacing to a JTable.
     */
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(30);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(241, 245, 249));
        table.setSelectionBackground(TABLE_SELECTION_BG);
        table.setSelectionForeground(TABLE_SELECTION_FG);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        table.getTableHeader().setReorderingAllowed(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(TEXT_SECONDARY);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER));

        table.setDefaultRenderer(Object.class, new StripedCellRenderer(SwingConstants.LEFT));
    }

    public static DefaultTableCellRenderer createAlignedRenderer(int horizontalAlignment) {
        return new StripedCellRenderer(horizontalAlignment);
    }

    /**
     * Ensures consistent padding around a Swing component.
     */
    public static void addPadding(JComponent component, int top, int left, int bottom, int right) {
        component.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }

    /**
     * Custom table cell renderer adding subtle zebra striping and horizontal padding.
     */
    private static class StripedCellRenderer extends DefaultTableCellRenderer {
        private final int alignment;

        StripedCellRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(alignment);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (isSelected) {
                c.setBackground(TABLE_SELECTION_BG);
                c.setForeground(TABLE_SELECTION_FG);
            } else {
                c.setBackground((row % 2 == 0) ? Color.WHITE : TABLE_ALT_ROW);
                c.setForeground(TEXT_PRIMARY);
            }
            return c;
        }
    }
}
