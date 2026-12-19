package gui;

import model.ExpenseSummaryData.CategoryTotal;
import utility.UITheme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom Swing component rendering a horizontal category-wise spending bar chart
 * using built-in Java Graphics2D (no external charting libraries).
 */
public class CategoryBarChartPanel extends JPanel {

    private List<CategoryTotal> data = new ArrayList<>();
    private String emptyMessage = "No expense data available for chart.";

    public CategoryBarChartPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(420, 260));
    }

    public void setChartData(List<CategoryTotal> totals, String emptyMessage) {
        this.data = (totals == null) ? new ArrayList<>() : new ArrayList<>(totals);
        if (emptyMessage != null && !emptyMessage.isBlank()) {
            this.emptyMessage = emptyMessage;
        }
        int neededHeight = Math.max(220, 28 + this.data.size() * 40);
        setPreferredSize(new Dimension(420, neededHeight));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            if (data.isEmpty()) {
                g2.setFont(UITheme.FONT_BODY);
                g2.setColor(UITheme.TEXT_MUTED);
                FontMetrics fm = g2.getFontMetrics();
                int textW = fm.stringWidth(emptyMessage);
                g2.drawString(emptyMessage, Math.max(12, (width - textW) / 2), height / 2);
                return;
            }

            BigDecimal maxAmount = BigDecimal.ZERO;
            for (CategoryTotal item : data) {
                if (item.getTotalAmount().compareTo(maxAmount) > 0) {
                    maxAmount = item.getTotalAmount();
                }
            }
            if (maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
                maxAmount = BigDecimal.ONE;
            }

            int leftMargin = 112;
            int rightMargin = 132;
            int topMargin = 14;
            int rowHeight = 38;
            int barHeight = 20;
            int maxBarWidth = Math.max(60, width - leftMargin - rightMargin);

            Font labelFont = new Font("SansSerif", Font.BOLD, 12);
            Font valueFont = new Font("SansSerif", Font.PLAIN, 12);

            for (int i = 0; i < data.size(); i++) {
                CategoryTotal item = data.get(i);
                int y = topMargin + i * rowHeight;

                // Category label (left)
                g2.setFont(labelFont);
                g2.setColor(UITheme.TEXT_PRIMARY);
                FontMetrics lfm = g2.getFontMetrics();
                String name = truncateText(item.getCategoryName(), lfm, leftMargin - 14);
                g2.drawString(name, 8, y + 15);

                // Background track
                g2.setColor(new Color(241, 245, 249));
                g2.fillRoundRect(leftMargin, y + 1, maxBarWidth, barHeight, 8, 8);

                // Colored spending bar
                double ratio = item.getTotalAmount().doubleValue() / maxAmount.doubleValue();
                int barW = Math.max(4, (int) Math.round(ratio * maxBarWidth));
                Color barColor = UITheme.CHART_COLORS[i % UITheme.CHART_COLORS.length];
                g2.setColor(barColor);
                g2.fillRoundRect(leftMargin, y + 1, barW, barHeight, 8, 8);

                // Amount & percentage label (right)
                g2.setFont(valueFont);
                g2.setColor(UITheme.TEXT_SECONDARY);
                String text = UITheme.formatCurrency(item.getTotalAmount())
                        + String.format(" (%.1f%%)", item.getPercentageShare());
                g2.drawString(text, leftMargin + maxBarWidth + 10, y + 15);
            }
        } finally {
            g2.dispose();
        }
    }

    private String truncateText(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int available = maxWidth - fm.stringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (fm.stringWidth(sb.toString() + text.charAt(i)) > available) {
                break;
            }
            sb.append(text.charAt(i));
        }
        return sb.append(ellipsis).toString();
    }
}
