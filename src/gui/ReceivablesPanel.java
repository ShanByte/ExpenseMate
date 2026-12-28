package gui;

import dao.ReceivableDAO;
import database.DBConnection;
import model.Receivable;
import model.ReceivablePayment;
import model.ReceivableSummaryData;
import model.ReceivableSummaryData.PersonBalance;
import utility.UITheme;
import utility.Validation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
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
 * Module 8: Money to Receive (Receivables) & Person History Ledger.
 * Supports Pending, Partial, and Received statuses, individual partial repayment
 * history, linked split expenses, and full per-person transaction history.
 */
public class ReceivablesPanel extends JPanel {

    private static final int TAB_ALL = 0;
    private static final int TAB_PERSON_HISTORY = 1;
    private static final int TAB_FORM = 2;

    private final MainFrame mainFrame;
    private final ReceivableDAO receivableDAO;
    private final JTabbedPane tabs;

    // Header KPI cards
    private final JLabel totalPendingVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel totalPendingSub = new JLabel("0 unsettled entries");
    private final JLabel totalReceivedVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel totalReceivedSub = new JLabel("0 settled entries");
    private final JLabel partialVal = new JLabel("0");
    private final JLabel overdueVal = new JLabel("0");

    // Tab 1: All Receivables controls
    private final JTextField filterPersonField = UITheme.createTextField(14);
    private final JComboBox<String> filterStatusCombo = UITheme.createComboBox();
    private final JTextField filterFromDate = UITheme.createTextField(10);
    private final JTextField filterToDate = UITheme.createTextField(10);
    private final JLabel listStatusLabel = new JLabel("Showing 0 record(s)");
    private final DefaultTableModel allTableModel;
    private final JTable allTable;
    private List<Receivable> displayedReceivables = new ArrayList<>();

    // Tab 2: Person History controls
    private final JTextField personSearchField = UITheme.createTextField(14);
    private final DefaultTableModel peopleModel;
    private final JTable peopleTable;
    private List<PersonBalance> peopleList = new ArrayList<>();

    private final JLabel personHeadingLabel = new JLabel("Select a person to view full history");
    private final JLabel personLentVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel personReceivedVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel personRemainingVal = new JLabel(UITheme.formatCurrency(BigDecimal.ZERO));
    private final JLabel personEntriesVal = new JLabel("0");

    private final DefaultTableModel personGivenModel;
    private final JTable personGivenTable;
    private List<Receivable> personReceivables = new ArrayList<>();

    private final DefaultTableModel personPaymentsModel;
    private final JTable personPaymentsTable;
    private List<ReceivablePayment> personPayments = new ArrayList<>();
    private String selectedPersonName = null;

    // Tab 3: Add / Edit Entry Form controls
    private final JLabel formTitleLabel = new JLabel("Add Money to Receive");
    private final JComboBox<String> personNameCombo = UITheme.createComboBox();
    private final JTextField amountField = UITheme.createTextField(16);
    private final JTextField lentDateField = UITheme.createTextField(12);
    private final JTextField dueDateField = UITheme.createTextField(12);
    private final JLabel linkedExpenseLabel = new JLabel("None (Standalone entry)");
    private final JTextArea descriptionArea = new JTextArea(4, 24);
    private final JLabel descCharCountLabel = new JLabel("0 / " + Validation.MAX_DESCRIPTION_LENGTH + " characters");
    private final JButton saveFormBtn = UITheme.createPrimaryButton("Save Entry");
    private int editingReceivableId = 0;
    private Integer linkedExpenseId = null;

    // Table models created cleanly in constructor
    public ReceivablesPanel(MainFrame mainFrame, ReceivableDAO receivableDAO) {
        this.mainFrame = mainFrame;
        this.receivableDAO = receivableDAO;

        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(this, 20, 24, 20, 24);

        // Header row
        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setOpaque(false);
        headerRow.add(UITheme.createPageHeader("Money to Receive",
                "Track pending, partial, and received repayments with full per-person history"),
                BorderLayout.WEST);

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.setOpaque(false);
        JButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        JButton addTopBtn = UITheme.createPrimaryButton("+ Add Receivable");
        refreshBtn.addActionListener(e -> mainFrame.refreshAllViews());
        addTopBtn.addActionListener(e -> openNewEntryForm());
        topActions.add(refreshBtn);
        topActions.add(addTopBtn);
        headerRow.add(topActions, BorderLayout.EAST);

        // KPI Cards Row
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 14, 14));
        kpiRow.setOpaque(false);
        kpiRow.add(UITheme.createStatCard("Total To Receive", totalPendingVal,
                totalPendingSub, UITheme.WARNING));
        kpiRow.add(UITheme.createStatCard("Total Received", totalReceivedVal,
                totalReceivedSub, UITheme.SUCCESS));
        kpiRow.add(UITheme.createStatCard("Partial Payments", partialVal,
                new JLabel("Partially settled entries"), UITheme.INFO));
        kpiRow.add(UITheme.createStatCard("Overdue Entries", overdueVal,
                new JLabel("Past due date & unsettled"), UITheme.DANGER));

        JPanel northWrap = new JPanel(new BorderLayout(0, 12));
        northWrap.setOpaque(false);
        northWrap.add(headerRow, BorderLayout.NORTH);
        northWrap.add(kpiRow, BorderLayout.SOUTH);
        add(northWrap, BorderLayout.NORTH);

        // Initialize table models
        allTableModel = createReadOnlyModel(new String[]{
                "ID", "Person", "Total", "Received", "Remaining", "Status", "Given On", "Due Date", "Notes / Expense"
        });
        allTable = new JTable(allTableModel);

        peopleModel = createReadOnlyModel(new String[]{
                "Person", "Lent", "Received", "Remaining", "Status"
        });
        peopleTable = new JTable(peopleModel);

        personGivenModel = createReadOnlyModel(new String[]{
                "ID", "Given Date", "Total", "Received", "Remaining", "Status", "Due Date", "Details / Linked Expense"
        });
        personGivenTable = new JTable(personGivenModel);

        personPaymentsModel = createReadOnlyModel(new String[]{
                "Pay ID", "Entry #", "Amount Received", "Date", "Note / For"
        });
        personPaymentsTable = new JTable(personPaymentsModel);

        // Build Tabs
        tabs = new JTabbedPane();
        tabs.setFont(UITheme.FONT_BODY_BOLD);
        tabs.addTab("All Receivables", buildAllTab());
        tabs.addTab("Person History", buildPersonHistoryTab());
        tabs.addTab("Add / Edit Entry", buildFormTab());

        add(tabs, BorderLayout.CENTER);
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // -------------------------------------------------------------------------
    // Tab 1: All Receivables
    // -------------------------------------------------------------------------
    private JPanel buildAllTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(panel, 12, 0, 0, 0);

        // Filter card
        JPanel filterCard = UITheme.createCardPanel(12);
        filterCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        filterStatusCombo.addItem("All");
        filterStatusCombo.addItem(Receivable.STATUS_PENDING);
        filterStatusCombo.addItem(Receivable.STATUS_PARTIAL);
        filterStatusCombo.addItem(Receivable.STATUS_RECEIVED);

        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0; filterCard.add(UITheme.createFormLabel("Person:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.28; filterCard.add(filterPersonField, gbc);
        gbc.gridx = 2; gbc.weightx = 0; filterCard.add(UITheme.createFormLabel("Status:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.18; filterCard.add(filterStatusCombo, gbc);
        gbc.gridx = 4; gbc.weightx = 0; filterCard.add(UITheme.createFormLabel("From:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.22; filterCard.add(wrapWithPicker(filterFromDate), gbc);
        gbc.gridx = 6; gbc.weightx = 0; filterCard.add(UITheme.createFormLabel("To:"), gbc);
        gbc.gridx = 7; gbc.weightx = 0.22; filterCard.add(wrapWithPicker(filterToDate), gbc);

        JPanel filterBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterBtns.setOpaque(false);
        JButton clearBtn = UITheme.createSecondaryButton("Clear");
        JButton applyBtn = UITheme.createPrimaryButton("Filter");
        clearBtn.addActionListener(e -> {
            filterPersonField.setText("");
            filterStatusCombo.setSelectedIndex(0);
            filterFromDate.setText("");
            filterToDate.setText("");
            loadAllReceivables();
        });
        applyBtn.addActionListener(e -> loadAllReceivables());
        filterPersonField.addActionListener(e -> loadAllReceivables());
        filterStatusCombo.addActionListener(e -> loadAllReceivables());
        filterBtns.add(clearBtn);
        filterBtns.add(applyBtn);

        gbc.gridx = 8; gbc.weightx = 0.1; filterCard.add(filterBtns, gbc);
        panel.add(filterCard, BorderLayout.NORTH);

        // Table card
        JPanel tableCard = UITheme.createCardPanel(12);
        tableCard.setLayout(new BorderLayout(0, 10));

        JPanel actionBar = new JPanel(new BorderLayout(8, 0));
        actionBar.setOpaque(false);
        listStatusLabel.setFont(UITheme.FONT_BODY_BOLD);
        listStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        actionBar.add(listStatusLabel, BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btns.setOpaque(false);
        JButton payBtn = UITheme.createSuccessButton("Record Payment");
        JButton markDoneBtn = UITheme.createSecondaryButton("Mark Received");
        JButton historyBtn = UITheme.createSecondaryButton("Person History");
        JButton editBtn = UITheme.createPrimaryButton("Edit");
        JButton delBtn = UITheme.createDangerButton("Delete");

        payBtn.addActionListener(e -> recordPaymentForSelected(getSelectedReceivable(allTable, displayedReceivables)));
        markDoneBtn.addActionListener(e -> markSelectedFullyReceived(getSelectedReceivable(allTable, displayedReceivables)));
        historyBtn.addActionListener(e -> {
            Receivable r = getSelectedReceivable(allTable, displayedReceivables);
            if (r == null) {
                warnSelectRow("view person history");
                return;
            }
            openPersonHistory(r.getPersonName());
        });
        editBtn.addActionListener(e -> {
            Receivable r = getSelectedReceivable(allTable, displayedReceivables);
            if (r == null) {
                warnSelectRow("edit");
                return;
            }
            loadEntryIntoForm(r);
        });
        delBtn.addActionListener(e -> deleteSelectedReceivable(getSelectedReceivable(allTable, displayedReceivables)));

        btns.add(payBtn);
        btns.add(markDoneBtn);
        btns.add(historyBtn);
        btns.add(editBtn);
        btns.add(delBtn);
        actionBar.add(btns, BorderLayout.EAST);
        tableCard.add(actionBar, BorderLayout.NORTH);

        UITheme.styleTable(allTable);
        allTable.getColumnModel().getColumn(0).setPreferredWidth(48);
        allTable.getColumnModel().getColumn(0).setMaxWidth(62);
        allTable.getColumnModel().getColumn(1).setPreferredWidth(135);
        allTable.getColumnModel().getColumn(2).setPreferredWidth(92);
        allTable.getColumnModel().getColumn(3).setPreferredWidth(92);
        allTable.getColumnModel().getColumn(4).setPreferredWidth(92);
        allTable.getColumnModel().getColumn(5).setPreferredWidth(85);
        allTable.getColumnModel().getColumn(6).setPreferredWidth(92);
        allTable.getColumnModel().getColumn(7).setPreferredWidth(92);
        allTable.getColumnModel().getColumn(8).setPreferredWidth(210);

        allTable.getColumnModel().getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        allTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        allTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        allTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        allTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        allTable.getColumnModel().getColumn(6).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        allTable.getColumnModel().getColumn(7).setCellRenderer(new DueDateCellRenderer(5));

        allTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Receivable r = getSelectedReceivable(allTable, displayedReceivables);
                    if (r != null) {
                        openPersonHistory(r.getPersonName());
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(allTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        tableCard.add(scroll, BorderLayout.CENTER);

        JLabel tip = new JLabel("Tip: Double-click any row to open that person's complete lending & payment history.");
        tip.setFont(UITheme.FONT_SMALL);
        tip.setForeground(UITheme.TEXT_MUTED);
        tableCard.add(tip, BorderLayout.SOUTH);

        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    // -------------------------------------------------------------------------
    // Tab 2: Person History Ledger
    // -------------------------------------------------------------------------
    private JPanel buildPersonHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(panel, 12, 0, 0, 0);

        // Left: Searchable People list
        JPanel leftCard = UITheme.createCardPanel(12);
        leftCard.setLayout(new BorderLayout(0, 8));

        JLabel peopleTitle = new JLabel("People Summary");
        peopleTitle.setFont(UITheme.FONT_SECTION);
        peopleTitle.setForeground(UITheme.TEXT_PRIMARY);

        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.setOpaque(false);
        personSearchField.setToolTipText("Search person name");
        JButton searchBtn = UITheme.createSecondaryButton("Find");
        searchBtn.addActionListener(e -> loadPeopleList());
        personSearchField.addActionListener(e -> loadPeopleList());
        searchRow.add(personSearchField, BorderLayout.CENTER);
        searchRow.add(searchBtn, BorderLayout.EAST);

        JPanel leftTop = new JPanel(new BorderLayout(0, 6));
        leftTop.setOpaque(false);
        leftTop.add(peopleTitle, BorderLayout.NORTH);
        leftTop.add(searchRow, BorderLayout.SOUTH);
        leftCard.add(leftTop, BorderLayout.NORTH);

        UITheme.styleTable(peopleTable);
        peopleTable.getColumnModel().getColumn(0).setPreferredWidth(115);
        peopleTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        peopleTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        peopleTable.getColumnModel().getColumn(3).setPreferredWidth(80);
        peopleTable.getColumnModel().getColumn(4).setPreferredWidth(75);
        peopleTable.getColumnModel().getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        peopleTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        peopleTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        peopleTable.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());

        peopleTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = peopleTable.getSelectedRow();
                if (row >= 0 && row < peopleList.size()) {
                    loadPersonDetails(peopleList.get(row).getPersonName());
                }
            }
        });

        JScrollPane peopleScroll = new JScrollPane(peopleTable);
        peopleScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        leftCard.add(peopleScroll, BorderLayout.CENTER);

        // Right: Selected person full history
        JPanel rightCard = UITheme.createCardPanel(12);
        rightCard.setLayout(new BorderLayout(0, 10));

        JPanel rightHeader = new JPanel(new BorderLayout(8, 0));
        rightHeader.setOpaque(false);
        personHeadingLabel.setFont(UITheme.FONT_SECTION);
        personHeadingLabel.setForeground(UITheme.TEXT_PRIMARY);
        JButton addForPersonBtn = UITheme.createPrimaryButton("+ Give Money");
        addForPersonBtn.addActionListener(e -> {
            openNewEntryForm();
            if (selectedPersonName != null) {
                personNameCombo.setSelectedItem(selectedPersonName);
            }
        });
        rightHeader.add(personHeadingLabel, BorderLayout.WEST);
        rightHeader.add(addForPersonBtn, BorderLayout.EAST);

        JPanel pStats = new JPanel(new GridLayout(1, 4, 10, 10));
        pStats.setOpaque(false);
        pStats.add(UITheme.createStatCard("Total Given", personLentVal, null, UITheme.PRIMARY));
        pStats.add(UITheme.createStatCard("Received", personReceivedVal, null, UITheme.SUCCESS));
        pStats.add(UITheme.createStatCard("Remaining", personRemainingVal, null, UITheme.DANGER));
        pStats.add(UITheme.createStatCard("Entries", personEntriesVal, null, UITheme.INFO));

        JPanel rightTop = new JPanel(new BorderLayout(0, 8));
        rightTop.setOpaque(false);
        rightTop.add(rightHeader, BorderLayout.NORTH);
        rightTop.add(pStats, BorderLayout.SOUTH);
        rightCard.add(rightTop, BorderLayout.NORTH);

        // Given table
        JPanel givenPanel = new JPanel(new BorderLayout(0, 6));
        givenPanel.setOpaque(false);
        JPanel givenHeader = new JPanel(new BorderLayout());
        givenHeader.setOpaque(false);
        JLabel gTitle = new JLabel("Money Given to This Person");
        gTitle.setFont(UITheme.FONT_BODY_BOLD);
        gTitle.setForeground(UITheme.TEXT_PRIMARY);
        JPanel gBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        gBtns.setOpaque(false);
        JButton gPayBtn = UITheme.createSuccessButton("Record Payment");
        JButton gEditBtn = UITheme.createSecondaryButton("Edit Entry");
        gPayBtn.addActionListener(e -> recordPaymentForSelected(getSelectedReceivable(personGivenTable, personReceivables)));
        gEditBtn.addActionListener(e -> {
            Receivable r = getSelectedReceivable(personGivenTable, personReceivables);
            if (r == null) {
                warnSelectRow("edit");
                return;
            }
            loadEntryIntoForm(r);
        });
        gBtns.add(gPayBtn);
        gBtns.add(gEditBtn);
        givenHeader.add(gTitle, BorderLayout.WEST);
        givenHeader.add(gBtns, BorderLayout.EAST);

        UITheme.styleTable(personGivenTable);
        personGivenTable.getColumnModel().getColumn(0).setMaxWidth(58);
        personGivenTable.getColumnModel().getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        personGivenTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        personGivenTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        personGivenTable.getColumnModel().getColumn(4).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        personGivenTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        personGivenTable.getColumnModel().getColumn(6).setCellRenderer(new DueDateCellRenderer(5));
        JScrollPane gScroll = new JScrollPane(personGivenTable);
        gScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        givenPanel.add(givenHeader, BorderLayout.NORTH);
        givenPanel.add(gScroll, BorderLayout.CENTER);

        // Payments received table
        JPanel payPanel = new JPanel(new BorderLayout(0, 6));
        payPanel.setOpaque(false);
        JPanel payHeader = new JPanel(new BorderLayout());
        payHeader.setOpaque(false);
        JLabel pTitle = new JLabel("Payments Received History (Partial & Full)");
        pTitle.setFont(UITheme.FONT_BODY_BOLD);
        pTitle.setForeground(UITheme.TEXT_PRIMARY);
        JButton delPayBtn = UITheme.createDangerButton("Undo Selected Payment");
        delPayBtn.addActionListener(e -> deleteSelectedPayment());
        payHeader.add(pTitle, BorderLayout.WEST);
        payHeader.add(delPayBtn, BorderLayout.EAST);

        UITheme.styleTable(personPaymentsTable);
        personPaymentsTable.getColumnModel().getColumn(0).setMaxWidth(68);
        personPaymentsTable.getColumnModel().getColumn(1).setMaxWidth(68);
        personPaymentsTable.getColumnModel().getColumn(0).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        personPaymentsTable.getColumnModel().getColumn(1).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        personPaymentsTable.getColumnModel().getColumn(2).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.RIGHT));
        personPaymentsTable.getColumnModel().getColumn(3).setCellRenderer(UITheme.createAlignedRenderer(SwingConstants.CENTER));
        JScrollPane pScroll = new JScrollPane(personPaymentsTable);
        pScroll.setBorder(BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1));
        payPanel.add(payHeader, BorderLayout.NORTH);
        payPanel.add(pScroll, BorderLayout.CENTER);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, givenPanel, payPanel);
        rightSplit.setResizeWeight(0.55);
        rightSplit.setBorder(null);
        rightSplit.setOpaque(false);
        rightCard.add(rightSplit, BorderLayout.CENTER);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCard);
        mainSplit.setResizeWeight(0.36);
        mainSplit.setDividerLocation(360);
        mainSplit.setBorder(null);
        mainSplit.setOpaque(false);

        panel.add(mainSplit, BorderLayout.CENTER);
        return panel;
    }

    // -------------------------------------------------------------------------
    // Tab 3: Add / Edit Entry Form
    // -------------------------------------------------------------------------
    private JPanel buildFormTab() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(UITheme.CANVAS_BG);
        UITheme.addPadding(wrapper, 16, 0, 0, 0);

        JPanel formCard = UITheme.createCardPanel(24);
        formCard.setLayout(new BorderLayout(0, 16));
        formTitleLabel.setFont(UITheme.FONT_SECTION);
        formTitleLabel.setForeground(UITheme.TEXT_PRIMARY);
        formCard.add(formTitleLabel, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        personNameCombo.setEditable(true);
        lentDateField.setText(Validation.formatDate(LocalDate.now()));

        JPanel lentRow = new JPanel(new BorderLayout(6, 0));
        lentRow.setOpaque(false);
        JPanel lentBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        lentBtns.setOpaque(false);
        JButton todayBtn = UITheme.createSecondaryButton("Today");
        JButton pickLentBtn = UITheme.createSecondaryButton("Pick");
        todayBtn.addActionListener(e -> lentDateField.setText(Validation.formatDate(LocalDate.now())));
        pickLentBtn.addActionListener(e -> {
            String picked = DatePickerDialog.pickDate(this, lentDateField.getText());
            if (picked != null) lentDateField.setText(picked);
        });
        lentBtns.add(todayBtn);
        lentBtns.add(pickLentBtn);
        lentRow.add(lentDateField, BorderLayout.CENTER);
        lentRow.add(lentBtns, BorderLayout.EAST);

        JPanel dueRow = new JPanel(new BorderLayout(6, 0));
        dueRow.setOpaque(false);
        JPanel dueBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        dueBtns.setOpaque(false);
        JButton pickDueBtn = UITheme.createSecondaryButton("Pick");
        JButton clearDueBtn = UITheme.createSecondaryButton("Clear");
        pickDueBtn.addActionListener(e -> {
            String picked = DatePickerDialog.pickDate(this, dueDateField.getText());
            if (picked != null) dueDateField.setText(picked);
        });
        clearDueBtn.addActionListener(e -> dueDateField.setText(""));
        dueBtns.add(pickDueBtn);
        dueBtns.add(clearDueBtn);
        dueRow.add(dueDateField, BorderLayout.CENTER);
        dueRow.add(dueBtns, BorderLayout.EAST);

        linkedExpenseLabel.setFont(UITheme.FONT_SMALL);
        linkedExpenseLabel.setForeground(UITheme.TEXT_SECONDARY);

        descriptionArea.setFont(UITheme.FONT_BODY);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225), 1));
        descCharCountLabel.setFont(UITheme.FONT_SMALL);
        descCharCountLabel.setForeground(UITheme.TEXT_MUTED);
        descriptionArea.getDocument().addDocumentListener(new DocumentListener() {
            private void updateCount() {
                int len = descriptionArea.getText().length();
                descCharCountLabel.setText(len + " / " + Validation.MAX_DESCRIPTION_LENGTH + " characters");
                descCharCountLabel.setForeground(len > Validation.MAX_DESCRIPTION_LENGTH
                        ? UITheme.DANGER : UITheme.TEXT_MUTED);
            }
            @Override public void insertUpdate(DocumentEvent e) { updateCount(); }
            @Override public void removeUpdate(DocumentEvent e) { updateCount(); }
            @Override public void changedUpdate(DocumentEvent e) { updateCount(); }
        });
        JPanel descWrap = new JPanel(new BorderLayout(0, 4));
        descWrap.setOpaque(false);
        descWrap.add(descScroll, BorderLayout.CENTER);
        descWrap.add(descCharCountLabel, BorderLayout.SOUTH);

        addFormRow(form, gbc, 0, "Person Name *:", personNameCombo);
        addFormRow(form, gbc, 1, "Amount (" + UITheme.CURRENCY_SYMBOL + ") *:", amountField);
        addFormRow(form, gbc, 2, "Date Given (YYYY-MM-DD) *:", lentRow);
        addFormRow(form, gbc, 3, "Expected Due Date:", dueRow);
        addFormRow(form, gbc, 4, "Linked Expense:", linkedExpenseLabel);

        gbc.gridx = 0; gbc.gridy = 5; gbc.weightx = 0; gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(UITheme.createFormLabel("Reason / Notes:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; gbc.anchor = GridBagConstraints.WEST;
        form.add(descWrap, gbc);

        formCard.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton clearBtn = UITheme.createSecondaryButton("Clear Form");
        clearBtn.addActionListener(e -> resetForm());
        saveFormBtn.addActionListener(e -> handleSaveForm());
        actions.add(clearBtn);
        actions.add(saveFormBtn);
        formCard.add(actions, BorderLayout.SOUTH);

        GridBagConstraints wgbc = new GridBagConstraints();
        wgbc.gridx = 0;
        wgbc.gridy = 0;
        wgbc.weightx = 1.0;
        wgbc.weighty = 1.0;
        wgbc.anchor = GridBagConstraints.NORTH;
        wgbc.fill = GridBagConstraints.HORIZONTAL;
        wrapper.add(formCard, wgbc);
        return wrapper;
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0; gbc.anchor = GridBagConstraints.WEST;
        form.add(UITheme.createFormLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        form.add(comp, gbc);
    }

    private JPanel wrapWithPicker(JTextField field) {
        JPanel p = new JPanel(new BorderLayout(3, 0));
        p.setOpaque(false);
        JButton btn = UITheme.createSecondaryButton("...");
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.CARD_BORDER, 1),
                BorderFactory.createEmptyBorder(6, 7, 6, 7)
        ));
        btn.addActionListener(e -> {
            String picked = DatePickerDialog.pickDate(this, field.getText());
            if (picked != null) field.setText(picked);
        });
        p.add(field, BorderLayout.CENTER);
        p.add(btn, BorderLayout.EAST);
        return p;
    }

    // -------------------------------------------------------------------------
    // Public Navigation & Refresh Hooks
    // -------------------------------------------------------------------------
    public void refreshData() {
        loadSummary();
        loadPersonSuggestions();
        loadAllReceivables();
        loadPeopleList();
        if (selectedPersonName != null) {
            loadPersonDetails(selectedPersonName);
        }
    }

    public void openNewEntryForm() {
        resetForm();
        loadPersonSuggestions();
        tabs.setSelectedIndex(TAB_FORM);
    }

    public void openPersonHistory(String personName) {
        if (personName == null || personName.isBlank()) {
            return;
        }
        selectedPersonName = personName.trim();
        loadPeopleList();
        loadPersonDetails(selectedPersonName);
        tabs.setSelectedIndex(TAB_PERSON_HISTORY);
    }

    // -------------------------------------------------------------------------
    // Data Loading
    // -------------------------------------------------------------------------
    private void loadSummary() {
        try {
            ReceivableSummaryData s = receivableDAO.getSummary();
            totalPendingVal.setText(UITheme.formatCurrency(s.getTotalPendingAmount()));
            totalPendingSub.setText(s.getUnsettledCount() + " unsettled • " + s.getActivePeopleCount() + " person(s)");
            totalReceivedVal.setText(UITheme.formatCurrency(s.getTotalReceivedAmount()));
            totalReceivedSub.setText(s.getReceivedCount() + " fully settled");
            partialVal.setText(String.valueOf(s.getPartialCount()));
            overdueVal.setText(String.valueOf(s.getOverdueCount()));
        } catch (SQLException ex) {
            totalPendingVal.setText("--");
            totalPendingSub.setText("Run updated expense_tracker.sql");
            totalReceivedVal.setText("--");
            totalReceivedSub.setText("Unavailable");
            partialVal.setText("--");
            overdueVal.setText("--");
        }
    }

    private void loadPersonSuggestions() {
        Object current = personNameCombo.getEditor().getItem();
        personNameCombo.removeAllItems();
        try {
            for (String name : receivableDAO.getAllPersonNames()) {
                personNameCombo.addItem(name);
            }
        } catch (SQLException ignored) {
            // Leave editable dropdown empty while offline.
        }
        personNameCombo.getEditor().setItem(current == null ? "" : current);
    }

    private void loadAllReceivables() {
        try {
            String person = filterPersonField.getText().trim();
            String status = (String) filterStatusCombo.getSelectedItem();
            LocalDate from = Validation.validateOptionalDate(filterFromDate.getText(), "From Date");
            LocalDate to = Validation.validateOptionalDate(filterToDate.getText(), "To Date");
            Validation.validateDateRange(from, to);

            List<Receivable> list = receivableDAO.searchReceivables(person, status, from, to);
            displayedReceivables = list;
            allTableModel.setRowCount(0);

            BigDecimal totalRemaining = BigDecimal.ZERO;
            for (Receivable r : list) {
                String notes = formatNotesWithExpense(r);
                allTableModel.addRow(new Object[]{
                        r.getReceivableId(),
                        r.getPersonName(),
                        UITheme.formatCurrency(r.getAmount()),
                        UITheme.formatCurrency(r.getReceivedAmount()),
                        UITheme.formatCurrency(r.getRemainingAmount()),
                        r.getStatus(),
                        Validation.formatDate(r.getLentDate()),
                        r.getDueDate() == null ? "—" : Validation.formatDate(r.getDueDate()),
                        notes
                });
                totalRemaining = totalRemaining.add(r.getRemainingAmount());
            }
            listStatusLabel.setText("Showing " + list.size() + " entry/entries | Remaining: "
                    + UITheme.formatCurrency(totalRemaining));
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Filter", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            allTableModel.setRowCount(0);
            displayedReceivables = new ArrayList<>();
            listStatusLabel.setText(DBConnection.formatSqlError(ex));
        }
    }

    private void loadPeopleList() {
        try {
            peopleList = receivableDAO.getPersonBalances(personSearchField.getText().trim());
            peopleModel.setRowCount(0);
            int selectIdx = -1;
            for (int i = 0; i < peopleList.size(); i++) {
                PersonBalance pb = peopleList.get(i);
                peopleModel.addRow(new Object[]{
                        pb.getPersonName(),
                        UITheme.formatCurrency(pb.getTotalLent()),
                        UITheme.formatCurrency(pb.getTotalReceived()),
                        UITheme.formatCurrency(pb.getRemainingBalance()),
                        pb.getOverallStatus()
                });
                if (selectedPersonName != null && pb.getPersonName().equalsIgnoreCase(selectedPersonName)) {
                    selectIdx = i;
                }
            }
            if (selectIdx >= 0) {
                peopleTable.setRowSelectionInterval(selectIdx, selectIdx);
            }
        } catch (SQLException ex) {
            peopleModel.setRowCount(0);
            peopleList = new ArrayList<>();
        }
    }

    private void loadPersonDetails(String personName) {
        selectedPersonName = personName;
        personHeadingLabel.setText("History with " + personName);
        try {
            personReceivables = receivableDAO.getReceivablesByPerson(personName);
            if (personReceivables.isEmpty()) {
                selectedPersonName = null;
                personHeadingLabel.setText("Select a person to view full history");
                personGivenModel.setRowCount(0);
                personPaymentsModel.setRowCount(0);
                personPayments = new ArrayList<>();
                personLentVal.setText(UITheme.formatCurrency(BigDecimal.ZERO));
                personReceivedVal.setText(UITheme.formatCurrency(BigDecimal.ZERO));
                personRemainingVal.setText(UITheme.formatCurrency(BigDecimal.ZERO));
                personEntriesVal.setText("0");
                return;
            }
            personPayments = receivableDAO.getPaymentsByPerson(personName);

            BigDecimal totalLent = BigDecimal.ZERO;
            BigDecimal totalReceived = BigDecimal.ZERO;
            personGivenModel.setRowCount(0);
            for (Receivable r : personReceivables) {
                totalLent = totalLent.add(r.getAmount());
                totalReceived = totalReceived.add(r.getReceivedAmount());
                personGivenModel.addRow(new Object[]{
                        r.getReceivableId(),
                        Validation.formatDate(r.getLentDate()),
                        UITheme.formatCurrency(r.getAmount()),
                        UITheme.formatCurrency(r.getReceivedAmount()),
                        UITheme.formatCurrency(r.getRemainingAmount()),
                        r.getStatus(),
                        r.getDueDate() == null ? "—" : Validation.formatDate(r.getDueDate()),
                        formatNotesWithExpense(r)
                });
            }

            personPaymentsModel.setRowCount(0);
            for (ReceivablePayment p : personPayments) {
                String context = p.getNote();
                if ((context == null || context.isBlank()) && p.getReceivableDesc() != null) {
                    context = p.getReceivableDesc();
                }
                personPaymentsModel.addRow(new Object[]{
                        p.getPaymentId(),
                        "#" + p.getReceivableId(),
                        UITheme.formatCurrency(p.getPaymentAmount()),
                        Validation.formatDate(p.getPaymentDate()),
                        context == null ? "" : context
                });
            }

            BigDecimal remaining = totalLent.subtract(totalReceived);
            if (remaining.compareTo(BigDecimal.ZERO) < 0) remaining = BigDecimal.ZERO;
            personLentVal.setText(UITheme.formatCurrency(totalLent));
            personReceivedVal.setText(UITheme.formatCurrency(totalReceived));
            personRemainingVal.setText(UITheme.formatCurrency(remaining));
            personEntriesVal.setText(String.valueOf(personReceivables.size()));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------
    private void handleSaveForm() {
        try {
            Object rawPersonObj = personNameCombo.getEditor().getItem();
            String rawPerson = (rawPersonObj == null) ? "" : rawPersonObj.toString();

            Receivable r = Validation.validateReceivable(
                    editingReceivableId,
                    rawPerson,
                    amountField.getText(),
                    lentDateField.getText(),
                    dueDateField.getText(),
                    descriptionArea.getText(),
                    linkedExpenseId
            );

            if (editingReceivableId == 0) {
                int id = receivableDAO.addReceivable(r);
                JOptionPane.showMessageDialog(this,
                        "Receivable #" + id + " saved!\n\n"
                                + "Person: " + r.getPersonName() + "\n"
                                + "Amount: " + UITheme.formatCurrency(r.getAmount()) + "\n"
                                + "Status: Pending",
                        "Saved", JOptionPane.INFORMATION_MESSAGE);
            } else {
                if (receivableDAO.updateReceivable(r)) {
                    JOptionPane.showMessageDialog(this,
                            "Receivable #" + r.getReceivableId() + " updated successfully.",
                            "Updated", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Entry not found; it may have been deleted.",
                            "Update Failed", JOptionPane.WARNING_MESSAGE);
                }
            }

            selectedPersonName = r.getPersonName();
            resetForm();
            mainFrame.refreshAllViews();
            tabs.setSelectedIndex(TAB_ALL);

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Amount", JOptionPane.WARNING_MESSAGE);
            amountField.requestFocusInWindow();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Unexpected error while saving receivable: " + ex.getMessage(),
                    "Unexpected Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadEntryIntoForm(Receivable r) {
        editingReceivableId = r.getReceivableId();
        linkedExpenseId = r.getExpenseId();
        formTitleLabel.setText("Edit Receivable #" + r.getReceivableId());
        saveFormBtn.setText("Update Entry");
        loadPersonSuggestions();
        personNameCombo.getEditor().setItem(r.getPersonName());
        amountField.setText(UITheme.formatPlainAmount(r.getAmount()));
        lentDateField.setText(Validation.formatDate(r.getLentDate()));
        dueDateField.setText(r.getDueDate() == null ? "" : Validation.formatDate(r.getDueDate()));
        descriptionArea.setText(r.getDescription());
        linkedExpenseLabel.setText(r.getExpenseId() == null
                ? "None (Standalone entry)"
                : "Expense #" + r.getExpenseId()
                        + (r.getExpenseTitle() == null ? "" : " - " + r.getExpenseTitle()));
        tabs.setSelectedIndex(TAB_FORM);
    }

    private void resetForm() {
        editingReceivableId = 0;
        linkedExpenseId = null;
        formTitleLabel.setText("Add Money to Receive");
        saveFormBtn.setText("Save Entry");
        personNameCombo.getEditor().setItem("");
        amountField.setText("");
        lentDateField.setText(Validation.formatDate(LocalDate.now()));
        dueDateField.setText("");
        linkedExpenseLabel.setText("None (Standalone entry)");
        descriptionArea.setText("");
    }

    private void recordPaymentForSelected(Receivable r) {
        if (r == null) {
            warnSelectRow("record a payment");
            return;
        }
        if (r.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(this,
                    "This entry is already fully received.",
                    "Already Settled", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RecordPaymentDialog dlg = new RecordPaymentDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), receivableDAO, r);
        dlg.setVisible(true);
        if (dlg.isSaved()) {
            selectedPersonName = r.getPersonName();
            mainFrame.refreshAllViews();
        }
    }

    private void markSelectedFullyReceived(Receivable r) {
        if (r == null) {
            warnSelectRow("mark as received");
            return;
        }
        BigDecimal remaining = r.getRemainingAmount();
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(this, "This entry is already fully received.",
                    "Already Settled", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Mark remaining " + UITheme.formatCurrency(remaining) + " from "
                        + r.getPersonName() + " as fully received today?",
                "Confirm Full Settlement",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            receivableDAO.markFullyReceived(r.getReceivableId(), LocalDate.now(), "Full settlement");
            JOptionPane.showMessageDialog(this,
                    "Marked as Received!", "Updated", JOptionPane.INFORMATION_MESSAGE);
            selectedPersonName = r.getPersonName();
            mainFrame.refreshAllViews();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedReceivable(Receivable r) {
        if (r == null) {
            warnSelectRow("delete");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete Receivable #" + r.getReceivableId() + " for " + r.getPersonName()
                        + " (" + UITheme.formatCurrency(r.getAmount()) + ")?\n"
                        + "Its recorded payment history will also be removed.",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (receivableDAO.deleteReceivable(r.getReceivableId())) {
                JOptionPane.showMessageDialog(this,
                        "Receivable deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                mainFrame.refreshAllViews();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedPayment() {
        int row = personPaymentsTable.getSelectedRow();
        if (row < 0 || row >= personPayments.size()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a payment row to undo.",
                    "No Payment Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ReceivablePayment p = personPayments.get(row);
        int choice = JOptionPane.showConfirmDialog(this,
                "Undo payment #" + p.getPaymentId() + " of "
                        + UITheme.formatCurrency(p.getPaymentAmount())
                        + " (" + Validation.formatDate(p.getPaymentDate()) + ")?\n"
                        + "The remaining balance and status will automatically recalculate.",
                "Confirm Undo Payment",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (receivableDAO.deletePayment(p.getPaymentId())) {
                JOptionPane.showMessageDialog(this,
                        "Payment undone and balance recalculated.", "Updated", JOptionPane.INFORMATION_MESSAGE);
                mainFrame.refreshAllViews();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, DBConnection.formatSqlError(ex),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Receivable getSelectedReceivable(JTable table, List<Receivable> backingList) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= backingList.size()) {
            return null;
        }
        return backingList.get(row);
    }

    private void warnSelectRow(String action) {
        JOptionPane.showMessageDialog(this,
                "Please select a receivable row first to " + action + ".",
                "No Entry Selected", JOptionPane.WARNING_MESSAGE);
    }

    private String formatNotesWithExpense(Receivable r) {
        StringBuilder sb = new StringBuilder();
        if (r.getExpenseId() != null) {
            sb.append("[Exp #").append(r.getExpenseId()).append("] ");
        }
        if (r.getDescription() != null && !r.getDescription().isBlank()) {
            sb.append(r.getDescription());
        } else if (r.getExpenseTitle() != null) {
            sb.append(r.getExpenseTitle());
        }
        return sb.toString().trim();
    }

    /**
     * Color-coded status renderer for Pending / Partial / Received cells.
     */
    private static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(UITheme.FONT_BODY_BOLD);
            String status = (value == null) ? "" : value.toString();
            if (isSelected) {
                c.setBackground(UITheme.TABLE_SELECTION_BG);
                c.setForeground(UITheme.TABLE_SELECTION_FG);
            } else {
                switch (status) {
                    case Receivable.STATUS_RECEIVED -> {
                        c.setBackground(new Color(220, 252, 231));
                        c.setForeground(new Color(22, 101, 52));
                    }
                    case Receivable.STATUS_PARTIAL -> {
                        c.setBackground(new Color(224, 242, 254));
                        c.setForeground(new Color(7, 89, 133));
                    }
                    case Receivable.STATUS_PENDING -> {
                        c.setBackground(new Color(254, 243, 199));
                        c.setForeground(new Color(146, 64, 14));
                    }
                    default -> {
                        c.setBackground((row % 2 == 0) ? Color.WHITE : UITheme.TABLE_ALT_ROW);
                        c.setForeground(UITheme.TEXT_PRIMARY);
                    }
                }
            }
            return c;
        }
    }

    /**
     * Highlights overdue due dates in bold red for unsettled receivables.
     */
    private static class DueDateCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final int statusColumnIndex;

        DueDateCellRenderer(int statusColumnIndex) {
            this.statusColumnIndex = statusColumnIndex;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

            boolean overdue = false;
            String dateStr = (value == null) ? "" : value.toString().trim();
            Object statusObj = table.getValueAt(row, statusColumnIndex);
            String status = (statusObj == null) ? "" : statusObj.toString();
            if (!Receivable.STATUS_RECEIVED.equals(status) && !dateStr.isEmpty() && !"—".equals(dateStr)) {
                try {
                    LocalDate due = Validation.validateDate(dateStr);
                    overdue = due.isBefore(LocalDate.now());
                } catch (RuntimeException ignored) {
                    overdue = false;
                }
            }

            if (isSelected) {
                c.setBackground(UITheme.TABLE_SELECTION_BG);
                c.setForeground(overdue ? UITheme.DANGER : UITheme.TABLE_SELECTION_FG);
                setFont(overdue ? UITheme.FONT_BODY_BOLD : UITheme.FONT_BODY);
            } else if (overdue) {
                c.setBackground(new Color(254, 242, 242));
                c.setForeground(UITheme.DANGER);
                setFont(UITheme.FONT_BODY_BOLD);
                setText(dateStr + " (!)");
            } else {
                c.setBackground((row % 2 == 0) ? Color.WHITE : UITheme.TABLE_ALT_ROW);
                c.setForeground(UITheme.TEXT_PRIMARY);
                setFont(UITheme.FONT_BODY);
            }
            return c;
        }
    }
}
