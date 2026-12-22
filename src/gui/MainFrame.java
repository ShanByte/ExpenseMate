package gui;

import dao.CategoryDAO;
import dao.ExpenseDAO;
import dao.ReceivableDAO;
import database.DBConnection;
import database.DatabaseConfigDialog;
import model.Expense;
import utility.UITheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Primary desktop application window hosting the sidebar navigation
 * and a CardLayout containing all ExpenseMate functional modules.
 */
public class MainFrame extends JFrame {

    public static final String CARD_DASHBOARD = "DASHBOARD";
    public static final String CARD_ADD = "ADD";
    public static final String CARD_VIEW = "VIEW";
    public static final String CARD_UPDATE = "UPDATE";
    public static final String CARD_SUMMARY = "SUMMARY";
    public static final String CARD_RECEIVABLES = "RECEIVABLES";

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final ExpenseDAO expenseDAO = new ExpenseDAO();
    private final ReceivableDAO receivableDAO = new ReceivableDAO();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final Dashboard dashboardPanel;
    private final AddExpense addExpensePanel;
    private final ViewExpenses viewExpensesPanel;
    private final UpdateExpense updateExpensePanel;
    private final ExpenseSummary summaryPanel;
    private final ReceivablesPanel receivablesPanel;

    private final JLabel dbStatusDot = new JLabel("\u25CF");
    private final JLabel dbStatusText = new JLabel("Checking DB...");

    public MainFrame() {
        super("ExpenseMate \u2013 Personal Expense Tracking and Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 780);
        setMinimumSize(new Dimension(1000, 680));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Initialize all modules
        dashboardPanel = new Dashboard(this, expenseDAO, receivableDAO);
        addExpensePanel = new AddExpense(this, expenseDAO, categoryDAO);
        viewExpensesPanel = new ViewExpenses(this, expenseDAO, categoryDAO, receivableDAO);
        updateExpensePanel = new UpdateExpense(this, expenseDAO, categoryDAO);
        summaryPanel = new ExpenseSummary(this, expenseDAO);
        receivablesPanel = new ReceivablesPanel(this, receivableDAO);

        contentPanel.add(dashboardPanel, CARD_DASHBOARD);
        contentPanel.add(addExpensePanel, CARD_ADD);
        contentPanel.add(viewExpensesPanel, CARD_VIEW);
        contentPanel.add(updateExpensePanel, CARD_UPDATE);
        contentPanel.add(summaryPanel, CARD_SUMMARY);
        contentPanel.add(receivablesPanel, CARD_RECEIVABLES);

        add(buildSidebar(), BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        // Initialize defaults & load live DB data
        tryEnsureDefaultCategories();
        refreshAllViews();
        navigateTo(CARD_DASHBOARD);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(235, getHeight()));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(30, 41, 59)));

        // Brand block
        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(24, 20, 22, 20));

        JLabel logo = new JLabel("ExpenseMate");
        logo.setFont(new Font("SansSerif", Font.BOLD, 22));
        logo.setForeground(Color.WHITE);

        JLabel tagline = new JLabel("Personal Expense Tracker");
        tagline.setFont(UITheme.FONT_SMALL);
        tagline.setForeground(UITheme.SIDEBAR_MUTED);

        brand.add(logo);
        brand.add(Box.createVerticalStrut(4));
        brand.add(tagline);
        sidebar.add(brand, BorderLayout.NORTH);

        // Navigation buttons
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(BorderFactory.createEmptyBorder(6, 12, 12, 12));

        addNavButton(navList, CARD_DASHBOARD, "Dashboard");
        addNavButton(navList, CARD_ADD, "Add Expense");
        addNavButton(navList, CARD_VIEW, "View & Search");
        addNavButton(navList, CARD_UPDATE, "Update Expense");
        addNavButton(navList, CARD_RECEIVABLES, "To Receive");
        addNavButton(navList, CARD_SUMMARY, "Expense Summary");

        navList.add(Box.createVerticalGlue());
        sidebar.add(navList, BorderLayout.CENTER);

        // Footer: Database status & settings button
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(30, 41, 59)),
                BorderFactory.createEmptyBorder(14, 16, 18, 16)
        ));

        JPanel statusRow = new JPanel(new BorderLayout(8, 0));
        statusRow.setOpaque(false);
        statusRow.setMaximumSize(new Dimension(210, 24));
        dbStatusDot.setFont(new Font("SansSerif", Font.BOLD, 12));
        dbStatusDot.setForeground(UITheme.WARNING);
        dbStatusText.setFont(UITheme.FONT_SMALL);
        dbStatusText.setForeground(UITheme.SIDEBAR_TEXT);
        statusRow.add(dbStatusDot, BorderLayout.WEST);
        statusRow.add(dbStatusText, BorderLayout.CENTER);
        statusRow.setAlignmentX(LEFT_ALIGNMENT);

        JButton dbSettingsBtn = createSidebarActionButton("DB Settings");
        dbSettingsBtn.addActionListener(e -> openDatabaseSettings());

        footer.add(statusRow);
        footer.add(Box.createVerticalStrut(10));
        footer.add(dbSettingsBtn);
        sidebar.add(footer, BorderLayout.SOUTH);

        return sidebar;
    }

    private void addNavButton(JPanel container, String cardName, String label) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBackground(UITheme.SIDEBAR_BG);
        btn.setForeground(UITheme.SIDEBAR_TEXT);
        btn.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setAlignmentX(LEFT_ALIGNMENT);

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!btn.getBackground().equals(UITheme.SIDEBAR_ACTIVE)) {
                    btn.setBackground(UITheme.SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (!btn.getBackground().equals(UITheme.SIDEBAR_ACTIVE)) {
                    btn.setBackground(UITheme.SIDEBAR_BG);
                }
            }
        });

        btn.addActionListener(e -> navigateTo(cardName));
        navButtons.put(cardName, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    private JButton createSidebarActionButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(UITheme.FONT_BODY_BOLD);
        btn.setBackground(UITheme.SIDEBAR_HOVER);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        return btn;
    }

    /**
     * Switches the visible module inside CardLayout and highlights the active sidebar item.
     */
    public void navigateTo(String cardName) {
        cardLayout.show(contentPanel, cardName);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(cardName);
            JButton btn = entry.getValue();
            btn.setBackground(active ? UITheme.SIDEBAR_ACTIVE : UITheme.SIDEBAR_BG);
            btn.setForeground(active ? Color.WHITE : UITheme.SIDEBAR_TEXT);
        }
    }

    /**
     * Navigates directly to Update Expense with the given record pre-populated.
     */
    public void openUpdateExpense(Expense expense) {
        updateExpensePanel.loadExpenseForEditing(expense);
        navigateTo(CARD_UPDATE);
    }

    /**
     * Refreshes database status indicator and every module screen.
     */
    public void refreshAllViews() {
        updateDbStatus();
        dashboardPanel.refreshData();
        addExpensePanel.refreshData();
        viewExpensesPanel.refreshData();
        updateExpensePanel.refreshData();
        summaryPanel.refreshData();
        receivablesPanel.refreshData();
    }

    /**
     * Opens the modal MySQL Database Settings dialog and refreshes all views if updated.
     */
    public void openDatabaseSettings() {
        DatabaseConfigDialog dialog = new DatabaseConfigDialog(this);
        dialog.setVisible(true);
        if (dialog.isConnectionUpdated()) {
            tryEnsureDefaultCategories();
        }
        refreshAllViews();
    }

    private void tryEnsureDefaultCategories() {
        try {
            categoryDAO.ensureDefaultCategories();
        } catch (SQLException ignored) {
            // Silently skipped while offline; user is informed via status bar & dashboard banner.
        }
    }

    private void updateDbStatus() {
        String error = DBConnection.testConnection();
        if (error == null) {
            dbStatusDot.setForeground(new Color(52, 211, 153)); // Emerald 400
            dbStatusText.setText("MySQL Connected");
            dbStatusText.setToolTipText(DBConnection.getDisplayUrl());
        } else {
            dbStatusDot.setForeground(new Color(248, 113, 113)); // Red 400
            dbStatusText.setText("MySQL Offline");
            dbStatusText.setToolTipText(error);
        }
    }
}
