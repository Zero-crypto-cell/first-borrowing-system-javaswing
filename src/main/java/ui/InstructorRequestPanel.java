package ui;

import model.BorrowRequest;
import model.Item;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class InstructorRequestPanel extends JPanel {
    private final BorrowingSystem system;
    private final List<BorrowRequest> displayedHistory = new ArrayList<>();
    private JTable itemsTable;
    private JTable historyTable;
    private JTextField searchField;
    private JComboBox<String> categoryFilter;
    private JComboBox<String> statusFilter;
    private JLabel summaryBadge;
    private JLabel historyCountBadge;
    private JLabel selectedItemTitle;
    private JLabel selectedStockHint;
    private JLabel feedbackBanner;
    private JTextField instructorNameField;
    private JTextField roomLabField;
    private JTextField qtyField;
    private JButton minusBtn;
    private JButton plusBtn;
    private JButton submitBtn;
    private JLabel kpiAvailableValue;
    private JLabel kpiPendingValue;
    private JLabel kpiActiveValue;
    private JLabel kpiOverdueValue;
    private boolean updatingQtyField = false;

    public InstructorRequestPanel(BorrowingSystem system) {
        super(new BorderLayout(16, 16));
        this.system = system;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
        buildUI();
        installLifecycleRefreshListeners();
        refreshAll();
    }

    public void refreshAll() {
        refreshItems();
        refreshHistory();
        refreshKpiStrip();
    }

    private void refreshKpiStrip() {
        if (kpiAvailableValue == null || kpiPendingValue == null || kpiActiveValue == null || kpiOverdueValue == null) {
            return;
        }
        BorrowingSystem.KpiSummary kpi = system.getKpiSummary();
        kpiAvailableValue.setText(String.valueOf(kpi.availableUnits));
        kpiPendingValue.setText(String.valueOf(kpi.pendingRequests));
        kpiActiveValue.setText(String.valueOf(kpi.activeBorrows));
        kpiOverdueValue.setText(String.valueOf(kpi.overdueItems));
        kpiOverdueValue.setForeground(kpi.overdueItems > 0 ? UiStyles.ERROR_FG : UiStyles.TEXT_PRIMARY);
    }

    public void refreshItems() {
        String previousCategory = categoryFilter != null && categoryFilter.getSelectedItem() != null
                ? categoryFilter.getSelectedItem().toString()
                : "All Categories";

        List<Item> allAvailable = system.searchAvailable("");
        rebuildCategoryOptions(allAvailable, previousCategory);

        String keyword = searchField == null ? "" : searchField.getText().trim().toLowerCase();
        String selectedCategory = categoryFilter.getSelectedItem() != null
                ? categoryFilter.getSelectedItem().toString()
                : "All Categories";

        List<Item> filtered = new ArrayList<>();
        for (Item item : allAvailable) {
            boolean matchesCategory = "All Categories".equals(selectedCategory)
                    || item.getCategory().equalsIgnoreCase(selectedCategory);
            boolean matchesKeyword = keyword.isEmpty()
                    || item.getName().toLowerCase().contains(keyword)
                    || item.getCategory().toLowerCase().contains(keyword)
                    || String.valueOf(item.getId()).equals(keyword);
            if (matchesCategory && matchesKeyword) {
                filtered.add(item);
            }
        }

        UiStyles.fillTable(itemsTable, toItemRows(filtered));
        summaryBadge.setText(filtered.size() + " available item(s)");
        if (!filtered.isEmpty() && itemsTable.getSelectedRow() < 0) {
            itemsTable.setRowSelectionInterval(0, 0);
        }
        syncSelectionDetails();
        refreshKpiStrip();
    }

    public void refreshHistory() {
        if (historyTable == null) {
            return;
        }
        String selectedStatus = statusFilter != null && statusFilter.getSelectedItem() != null
                ? statusFilter.getSelectedItem().toString()
                : "All Statuses";

        List<BorrowRequest> all = system.getHistory();
        List<BorrowRequest> filtered = new ArrayList<>();
        for (BorrowRequest req : all) {
            if ("All Statuses".equals(selectedStatus) || req.getStatus().name().equalsIgnoreCase(selectedStatus)) {
                filtered.add(req);
            }
        }

        displayedHistory.clear();
        displayedHistory.addAll(filtered);
        UiStyles.fillTable(historyTable, toHistoryRows(filtered));
        if (historyCountBadge != null) {
            historyCountBadge.setText(filtered.size() + " record(s)");
        }
        refreshKpiStrip();
    }

    private void installLifecycleRefreshListeners() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshAll();
            }
        });

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                refreshAll();
            }
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.PARENT_CHANGED) != 0) {
                attachTabListeners(this);
            }
        });
    }

    private void attachTabListeners(Component start) {
        Container current = start.getParent();
        while (current != null) {
            if (current instanceof JTabbedPane pane) {
                boolean alreadyAttached = false;
                for (ChangeListener cl : pane.getChangeListeners()) {
                    if (cl instanceof PanelTabRefreshListener) {
                        alreadyAttached = true;
                        break;
                    }
                }
                if (!alreadyAttached) {
                    pane.addChangeListener(new PanelTabRefreshListener(pane));
                }
            }
            current = current.getParent();
        }
    }

    private final class PanelTabRefreshListener implements ChangeListener {
        private final JTabbedPane pane;

        PanelTabRefreshListener(JTabbedPane pane) {
            this.pane = pane;
        }

        @Override
        public void stateChanged(ChangeEvent e) {
            Component selected = pane.getSelectedComponent();
            if (selected == InstructorRequestPanel.this || SwingUtilities.isDescendingFrom(InstructorRequestPanel.this, selected)) {
                refreshAll();
            }
        }
    }

    private void rebuildCategoryOptions(List<Item> items, String preferred) {
        Set<String> categories = new LinkedHashSet<>();
        categories.add("All Categories");
        for (Item item : items) {
            if (item.getCategory() != null && !item.getCategory().isBlank()) {
                categories.add(item.getCategory().trim());
            }
        }

        ActionListener[] listeners = categoryFilter.getActionListeners();
        for (ActionListener l : listeners) {
            categoryFilter.removeActionListener(l);
        }

        categoryFilter.removeAllItems();
        for (String cat : categories) {
            categoryFilter.addItem(cat);
        }
        categoryFilter.setSelectedItem(categories.contains(preferred) ? preferred : "All Categories");

        for (ActionListener l : listeners) {
            categoryFilter.addActionListener(l);
        }
    }

    private void buildUI() {
        add(buildKpiStrip(), BorderLayout.NORTH);

        JSplitPane horizontalSplit = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildLeftColumn(),
                buildRequestCard()
        );
        horizontalSplit.setResizeWeight(0.62);
        horizontalSplit.setDividerSize(8);
        horizontalSplit.setBorder(null);
        horizontalSplit.setBackground(UiStyles.APP_BG);
        add(horizontalSplit, BorderLayout.CENTER);
    }

    private JPanel buildKpiStrip() {
        JPanel strip = new JPanel(new GridLayout(1, 4, 12, 0));
        strip.setBackground(UiStyles.APP_BG);

        kpiAvailableValue = new JLabel("0");
        kpiPendingValue = new JLabel("0");
        kpiActiveValue = new JLabel("0");
        kpiOverdueValue = new JLabel("0");

        strip.add(createKpiCard("Available Units", kpiAvailableValue, UiStyles.SUCCESS_FG));
        strip.add(createKpiCard("Pending Requests", kpiPendingValue, UiStyles.WARN_FG));
        strip.add(createKpiCard("Active Borrows", kpiActiveValue, UiStyles.TEXT_PRIMARY));
        strip.add(createKpiCard("Overdue Items", kpiOverdueValue, UiStyles.ERROR_FG));
        return strip;
    }

    private static JPanel createKpiCard(String titleText, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JLabel title = new JLabel(titleText);
        title.setFont(UiStyles.FONT_SMALL);
        title.setForeground(UiStyles.TEXT_MUTED);

        valueLabel.setFont(UiStyles.FONT_SECTION);
        valueLabel.setForeground(accentColor);

        card.add(title, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JSplitPane buildLeftColumn() {
        JSplitPane verticalSplit = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                buildCatalogCard(),
                buildBorrowersLogCard()
        );
        verticalSplit.setResizeWeight(0.55);
        verticalSplit.setDividerSize(8);
        verticalSplit.setBorder(null);
        verticalSplit.setBackground(UiStyles.APP_BG);
        return verticalSplit;
    }

    private JPanel buildCatalogCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(UiStyles.cardBorder());

        JPanel topHeader = new JPanel(new BorderLayout(8, 6));
        topHeader.setBackground(UiStyles.CARD_BG);

        JPanel titleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleGroup.setBackground(UiStyles.CARD_BG);
        JLabel title = new JLabel("Equipment Catalog");
        title.setFont(UiStyles.FONT_SECTION);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        summaryBadge = new JLabel("0 available item(s)");
        summaryBadge.setFont(UiStyles.FONT_SMALL);
        summaryBadge.setForeground(UiStyles.TEXT_MUTED);

        titleGroup.add(title);
        titleGroup.add(summaryBadge);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterBar.setBackground(UiStyles.CARD_BG);

        searchField = new JTextField(16);
        UiStyles.styleInput(searchField);
        searchField.setToolTipText("Search by item name, category, or ID");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshItems(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshItems(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshItems(); }
        });

        categoryFilter = new JComboBox<>(new String[]{"All Categories"});
        UiStyles.styleComboBox(categoryFilter);
        categoryFilter.addActionListener(e -> refreshItems());

        JButton clearBtn = new JButton("Reset");
        UiStyles.styleSecondaryButton(clearBtn);
        clearBtn.addActionListener(e -> {
            searchField.setText("");
            categoryFilter.setSelectedItem("All Categories");
            refreshItems();
        });

        filterBar.add(searchField);
        filterBar.add(categoryFilter);
        filterBar.add(clearBtn);

        topHeader.add(titleGroup, BorderLayout.NORTH);
        topHeader.add(filterBar, BorderLayout.SOUTH);

        itemsTable = UiStyles.createItemsTable();
        itemsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                syncSelectionDetails();
            }
        });

        JScrollPane scrollPane = new JScrollPane(itemsTable);
        scrollPane.getViewport().setBackground(UiStyles.CARD_BG);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true));

        card.add(topHeader, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBorrowersLogCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(UiStyles.cardBorder());

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setBackground(UiStyles.CARD_BG);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setBackground(UiStyles.CARD_BG);

        JLabel title = new JLabel("Borrowers & Requests History");
        title.setFont(UiStyles.FONT_SECTION);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        historyCountBadge = new JLabel("0 record(s)");
        historyCountBadge.setFont(UiStyles.FONT_SMALL);
        historyCountBadge.setForeground(UiStyles.TEXT_MUTED);

        left.add(title);
        left.add(historyCountBadge);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setBackground(UiStyles.CARD_BG);

        statusFilter = new JComboBox<>(new String[]{
                "All Statuses", "PENDING", "APPROVED", "REJECTED", "RETURNED"
        });
        UiStyles.styleComboBox(statusFilter);
        statusFilter.addActionListener(e -> refreshHistory());

        JButton refreshLogBtn = new JButton("Refresh");
        UiStyles.styleSecondaryButton(refreshLogBtn);
        refreshLogBtn.addActionListener(e -> refreshHistory());

        right.add(statusFilter);
        right.add(refreshLogBtn);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        historyTable = createHistoryLogTable();
        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.getViewport().setBackground(UiStyles.CARD_BG);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true));

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JTable createHistoryLogTable() {
        String[] cols = {"#", "Borrower", "Item", "Qty", "Room / Lab", "Expected Return", "Admin Note", "Status"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model) {
            @Override
            public String getToolTipText(MouseEvent event) {
                int row = rowAtPoint(event.getPoint());
                if (row >= 0 && row < displayedHistory.size()) {
                    return displayedHistory.get(row).getDueTooltip();
                }
                return super.getToolTipText(event);
            }

            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component comp = super.prepareRenderer(renderer, row, column);
                boolean selected = isRowSelected(row);
                BorrowRequest req = (row >= 0 && row < displayedHistory.size())
                        ? displayedHistory.get(row)
                        : null;
                boolean overdue = req != null && req.isOverdue();
                boolean dueToday = req != null && req.isDueToday();

                if (!selected) {
                    if (overdue) {
                        comp.setBackground(UiStyles.ERROR_BG);
                        comp.setForeground(UiStyles.TEXT_PRIMARY);
                    } else if (dueToday) {
                        comp.setBackground(UiStyles.WARN_BG);
                        comp.setForeground(UiStyles.TEXT_PRIMARY);
                    } else {
                        comp.setBackground(row % 2 == 0 ? UiStyles.CARD_BG : UiStyles.ROW_ALT);
                        comp.setForeground(UiStyles.TEXT_PRIMARY);
                    }
                } else {
                    comp.setBackground(UiStyles.ROW_SELECTED);
                    comp.setForeground(UiStyles.TEXT_PRIMARY);
                }

                if (column == 5 && !selected) {
                    if (overdue) {
                        comp.setForeground(UiStyles.ERROR_FG);
                    } else if (dueToday) {
                        comp.setForeground(UiStyles.WARN_FG);
                    }
                }

                if (column == 7 && !selected) {
                    String status = String.valueOf(getValueAt(row, column));
                    if (overdue) {
                        comp.setForeground(UiStyles.ERROR_FG);
                    } else if ("APPROVED".equalsIgnoreCase(status) || "RETURNED".equalsIgnoreCase(status)) {
                        comp.setForeground(UiStyles.SUCCESS_FG);
                    } else if ("PENDING".equalsIgnoreCase(status) || dueToday) {
                        comp.setForeground(UiStyles.WARN_FG);
                    } else if ("REJECTED".equalsIgnoreCase(status)) {
                        comp.setForeground(UiStyles.ERROR_FG);
                    }
                }
                return comp;
            }
        };

        table.setFont(UiStyles.FONT_TABLE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.setIntercellSpacing(new Dimension(8, 2));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(226, 232, 240));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(UiStyles.FONT_BOLD);
        table.getTableHeader().setBackground(UiStyles.TABLE_HEADER_BG);
        table.getTableHeader().setForeground(UiStyles.TEXT_SECONDARY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 30));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        DefaultTableCellRenderer leftRenderer = new DefaultTableCellRenderer();
        leftRenderer.setHorizontalAlignment(SwingConstants.LEFT);

        TableColumnModel cm = table.getColumnModel();
        cm.getColumn(0).setPreferredWidth(40);
        cm.getColumn(0).setMaxWidth(50);
        cm.getColumn(0).setCellRenderer(centerRenderer);

        cm.getColumn(1).setPreferredWidth(115);
        cm.getColumn(1).setCellRenderer(leftRenderer);

        cm.getColumn(2).setPreferredWidth(135);
        cm.getColumn(2).setCellRenderer(leftRenderer);

        cm.getColumn(3).setPreferredWidth(42);
        cm.getColumn(3).setMaxWidth(55);
        cm.getColumn(3).setCellRenderer(centerRenderer);

        cm.getColumn(4).setPreferredWidth(80);
        cm.getColumn(4).setCellRenderer(centerRenderer);

        cm.getColumn(5).setPreferredWidth(145);
        cm.getColumn(5).setCellRenderer(centerRenderer);

        cm.getColumn(6).setPreferredWidth(140);
        cm.getColumn(6).setCellRenderer(leftRenderer);

        cm.getColumn(7).setPreferredWidth(85);
        cm.getColumn(7).setCellRenderer(centerRenderer);

        return table;
    }

    private JPanel buildRequestCard() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(UiStyles.cardBorder());

        JPanel selectedBox = new JPanel(new BorderLayout(0, 3));
        selectedBox.setBackground(UiStyles.ROW_ALT);
        selectedBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        selectedItemTitle = new JLabel("No item selected");
        selectedItemTitle.setFont(UiStyles.FONT_BOLD);
        selectedItemTitle.setForeground(UiStyles.TEXT_PRIMARY);

        selectedStockHint = new JLabel("Select an item from the catalog to borrow.");
        selectedStockHint.setFont(UiStyles.FONT_SMALL);
        selectedStockHint.setForeground(UiStyles.TEXT_MUTED);

        selectedBox.add(selectedItemTitle, BorderLayout.NORTH);
        selectedBox.add(selectedStockHint, BorderLayout.SOUTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setBackground(UiStyles.CARD_BG);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 4, 8, 4);
        c.anchor = GridBagConstraints.WEST;

        instructorNameField = new JTextField(16);
        UiStyles.styleInput(instructorNameField);
        instructorNameField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                clearWarningBannerIfValid();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                clearWarningBannerIfValid();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                clearWarningBannerIfValid();
            }
        });

        roomLabField = new JTextField(16);
        UiStyles.styleInput(roomLabField);
        roomLabField.setToolTipText("Optional: Room or lab location (e.g., LB402, CIT-U Lab)");

        qtyField = new JTextField("1", 5);
        UiStyles.styleInput(qtyField);
        qtyField.setHorizontalAlignment(SwingConstants.CENTER);
        installQuantityTypingFilter(qtyField);

        minusBtn = new JButton("-");
        UiStyles.styleSecondaryButton(minusBtn);
        minusBtn.addActionListener(e -> stepQuantity(-1));

        plusBtn = new JButton("+");
        UiStyles.styleSecondaryButton(plusBtn);
        plusBtn.addActionListener(e -> stepQuantity(1));

        JPanel qtyControl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        qtyControl.setBackground(UiStyles.CARD_BG);
        qtyControl.add(minusBtn);
        qtyControl.add(qtyField);
        qtyControl.add(plusBtn);

        JLabel adminAuthorityNote = new JLabel("Expected return date is set by the admin.");
        adminAuthorityNote.setFont(UiStyles.FONT_SMALL);
        adminAuthorityNote.setForeground(UiStyles.TEXT_MUTED);

        c.gridx = 0; c.gridy = 0; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(fieldLabel("Instructor Name"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formGrid.add(instructorNameField, c);

        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(fieldLabel("Room / Lab"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formGrid.add(roomLabField, c);

        c.gridx = 0; c.gridy = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(fieldLabel("Quantity"), c);
        c.gridx = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(qtyControl, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 4, 4, 4);
        formGrid.add(adminAuthorityNote, c);

        JPanel bottomStack = new JPanel(new BorderLayout(0, 10));
        bottomStack.setBackground(UiStyles.CARD_BG);

        feedbackBanner = new JLabel(" ");
        feedbackBanner.setFont(UiStyles.FONT_SMALL);
        feedbackBanner.setOpaque(true);
        feedbackBanner.setBackground(UiStyles.CARD_BG);
        feedbackBanner.setForeground(UiStyles.TEXT_MUTED);
        feedbackBanner.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        submitBtn = new JButton("Submit Borrow Request");
        UiStyles.stylePrimaryButton(submitBtn);
        submitBtn.addActionListener(e -> submitRequest());

        bottomStack.add(feedbackBanner, BorderLayout.NORTH);
        bottomStack.add(submitBtn, BorderLayout.SOUTH);

        JPanel centerStack = new JPanel(new BorderLayout(0, 10));
        centerStack.setBackground(UiStyles.CARD_BG);
        centerStack.add(selectedBox, BorderLayout.NORTH);
        centerStack.add(formGrid, BorderLayout.CENTER);

        JLabel formTitle = new JLabel("Borrow Request Form");
        formTitle.setFont(UiStyles.FONT_SECTION);
        formTitle.setForeground(UiStyles.TEXT_PRIMARY);

        card.add(formTitle, BorderLayout.NORTH);
        card.add(centerStack, BorderLayout.CENTER);
        card.add(bottomStack, BorderLayout.SOUTH);
        return card;
    }

    private void clearWarningBannerIfValid() {
        if (feedbackBanner == null || instructorNameField == null) {
            return;
        }
        String name = instructorNameField.getText().trim();
        if (!name.isEmpty() && UiStyles.WARN_BG.equals(feedbackBanner.getBackground())) {
            resetFeedbackBanner();
        }
    }

    private void resetFeedbackBanner() {
        if (feedbackBanner == null) {
            return;
        }
        feedbackBanner.setText(" ");
        feedbackBanner.setBackground(UiStyles.CARD_BG);
        feedbackBanner.setForeground(UiStyles.TEXT_MUTED);
    }

    private void installQuantityTypingFilter(JTextField textField) {
        if (!(textField.getDocument() instanceof AbstractDocument doc)) {
            return;
        }
        doc.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (updatingQtyField || string == null) {
                    super.insertString(fb, offset, string, attr);
                    return;
                }
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = new StringBuilder(current).insert(offset, string).toString();
                if (isAllowedCandidate(next)) {
                    super.insertString(fb, offset, string, attr);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (updatingQtyField) {
                    super.replace(fb, offset, length, text, attrs);
                    return;
                }
                String replacement = text == null ? "" : text;
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = new StringBuilder(current).replace(offset, offset + length, replacement).toString();
                if (isAllowedCandidate(next)) {
                    super.replace(fb, offset, length, text, attrs);
                }
            }

            @Override
            public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
                if (updatingQtyField) {
                    super.remove(fb, offset, length);
                    return;
                }
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = new StringBuilder(current).delete(offset, offset + length).toString();
                if (next.isEmpty() || isAllowedCandidate(next)) {
                    super.remove(fb, offset, length);
                }
            }

            private boolean isAllowedCandidate(String candidate) {
                int avail = getSelectedAvailableQuantity();
                if (avail <= 0) {
                    setFeedback(
                            "Warning: No units available for this item.",
                            UiStyles.WARN_BG,
                            UiStyles.WARN_FG
                    );
                    return false;
                }
                if (candidate.isEmpty()) {
                    return true;
                }
                if (!candidate.matches("\\d+")) {
                    setFeedback(
                            "Warning: Enter numbers only (max " + avail + ").",
                            UiStyles.WARN_BG,
                            UiStyles.WARN_FG
                    );
                    return false;
                }
                try {
                    long value = Long.parseLong(candidate);
                    if (value > avail) {
                        setFeedback(
                                "Warning: Quantity cannot exceed available stock (" + avail + ").",
                                UiStyles.WARN_BG,
                                UiStyles.WARN_FG
                        );
                        return false;
                    }
                    if (UiStyles.WARN_BG.equals(feedbackBanner.getBackground())) {
                        resetFeedbackBanner();
                    }
                    return true;
                } catch (NumberFormatException ex) {
                    setFeedback(
                            "Warning: Quantity cannot exceed available stock (" + avail + ").",
                            UiStyles.WARN_BG,
                            UiStyles.WARN_FG
                    );
                    return false;
                }
            }
        });
    }

    private void stepQuantity(int delta) {
        int avail = getSelectedAvailableQuantity();
        if (avail <= 0) {
            return;
        }
        int current = parseCurrentQuantity(1);
        int next = Math.max(1, Math.min(avail, current + delta));
        if (current + delta > avail) {
            setFeedback(
                    "Warning: Quantity cannot exceed available stock (" + avail + ").",
                    UiStyles.WARN_BG,
                    UiStyles.WARN_FG
            );
        } else if (UiStyles.WARN_BG.equals(feedbackBanner.getBackground())) {
            resetFeedbackBanner();
        }
        setQuantityText(String.valueOf(next));
    }

    private int parseCurrentQuantity(int fallback) {
        String raw = qtyField.getText().trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private void setQuantityText(String text) {
        updatingQtyField = true;
        try {
            qtyField.setText(text);
        } finally {
            updatingQtyField = false;
        }
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiStyles.FONT_BOLD);
        lbl.setForeground(UiStyles.TEXT_SECONDARY);
        return lbl;
    }

    private int getSelectedAvailableQuantity() {
        int row = itemsTable.getSelectedRow();
        if (row < 0) {
            return 0;
        }
        return Integer.parseInt(String.valueOf(itemsTable.getValueAt(row, 3)));
    }

    private void syncSelectionDetails() {
        int row = itemsTable.getSelectedRow();
        if (row < 0) {
            selectedItemTitle.setText("No item selected");
            selectedStockHint.setText("Select an item from the catalog to borrow.");
            selectedStockHint.setForeground(UiStyles.TEXT_MUTED);
            setQuantityText("0");
            qtyField.setEnabled(false);
            minusBtn.setEnabled(false);
            plusBtn.setEnabled(false);
            submitBtn.setEnabled(false);
            return;
        }

        Object id = itemsTable.getValueAt(row, 0);
        Object name = itemsTable.getValueAt(row, 1);
        Object category = itemsTable.getValueAt(row, 2);
        int avail = Integer.parseInt(String.valueOf(itemsTable.getValueAt(row, 3)));

        selectedItemTitle.setText("#" + id + "  " + name);
        selectedStockHint.setText(category + "  •  " + avail + " unit(s) available");
        selectedStockHint.setForeground(avail > 0 ? UiStyles.SUCCESS_FG : UiStyles.ERROR_FG);

        if (avail <= 0) {
            setQuantityText("0");
            qtyField.setEnabled(false);
            minusBtn.setEnabled(false);
            plusBtn.setEnabled(false);
            submitBtn.setEnabled(false);
            setFeedback(
                    "Warning: No units available for this item.",
                    UiStyles.WARN_BG,
                    UiStyles.WARN_FG
            );
            return;
        }

        qtyField.setEnabled(true);
        minusBtn.setEnabled(true);
        plusBtn.setEnabled(true);
        submitBtn.setEnabled(true);

        int current = parseCurrentQuantity(1);
        if (current < 1) {
            setQuantityText("1");
        } else if (current > avail) {
            setQuantityText(String.valueOf(avail));
            setFeedback(
                    "Warning: Quantity adjusted to available stock (" + avail + ").",
                    UiStyles.WARN_BG,
                    UiStyles.WARN_FG
            );
        }
    }

    private void setFeedback(String message, Color bg, Color fg) {
        feedbackBanner.setText(message);
        feedbackBanner.setBackground(bg);
        feedbackBanner.setForeground(fg);
    }

    private void submitRequest() {
        String trimmedName = instructorNameField.getText().trim();
        instructorNameField.setText(trimmedName);

        if (trimmedName.isEmpty()) {
            setFeedback(
                    "Warning: Instructor name is required before submitting a request.",
                    UiStyles.WARN_BG,
                    UiStyles.WARN_FG
            );
            instructorNameField.requestFocusInWindow();
            return;
        }

        int selectedRow = itemsTable.getSelectedRow();
        if (selectedRow < 0) {
            setFeedback("Please select an item from the catalog first.", UiStyles.WARN_BG, UiStyles.WARN_FG);
            return;
        }

        int avail = getSelectedAvailableQuantity();
        if (avail <= 0) {
            setFeedback("Warning: No units available for this item.", UiStyles.WARN_BG, UiStyles.WARN_FG);
            return;
        }

        String rawQty = qtyField.getText().trim();
        if (rawQty.isEmpty()) {
            setFeedback("Please enter a quantity between 1 and " + avail + ".", UiStyles.WARN_BG, UiStyles.WARN_FG);
            return;
        }

        int requested = parseCurrentQuantity(-1);
        if (requested < 1) {
            setFeedback("Quantity must be at least 1.", UiStyles.WARN_BG, UiStyles.WARN_FG);
            return;
        }
        if (requested > avail) {
            setQuantityText(String.valueOf(avail));
            setFeedback(
                    "Warning: Quantity cannot exceed available stock (" + avail + ").",
                    UiStyles.WARN_BG,
                    UiStyles.WARN_FG
            );
            return;
        }

        int itemId = (Integer) itemsTable.getValueAt(selectedRow, 0);
        String roomLab = roomLabField.getText().trim();

        try {
            BorrowRequest req = system.requestBorrow(
                    trimmedName,
                    itemId,
                    requested,
                    roomLab
            );
            String locSuffix = roomLab.isEmpty() ? "" : " for " + roomLab;
            setFeedback(
                    "Submitted Request #" + req.getId() + " for " + req.getBorrower().getFullName()
                            + locSuffix + " (PENDING).",
                    UiStyles.SUCCESS_BG,
                    UiStyles.SUCCESS_FG
            );
            instructorNameField.setText("");
            roomLabField.setText("");
            setQuantityText("1");
            refreshAll();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            setFeedback(ex.getMessage(), UiStyles.ERROR_BG, UiStyles.ERROR_FG);
        }
    }

    private static List<Object[]> toItemRows(List<Item> items) {
        List<Object[]> rows = new ArrayList<>();
        for (Item item : items) {
            rows.add(new Object[]{
                    item.getId(),
                    item.getName(),
                    item.getCategory(),
                    item.getAvailableQuantity(),
                    item.getTotalQuantity(),
                    item.getStatus()
            });
        }
        return rows;
    }

    private static List<Object[]> toHistoryRows(List<BorrowRequest> requests) {
        List<Object[]> rows = new ArrayList<>();
        for (BorrowRequest req : requests) {
            rows.add(new Object[]{
                    req.getId(),
                    req.getBorrower().getFullName(),
                    req.getItem().getName(),
                    req.getQuantity(),
                    req.getRoomLabDisplay(),
                    req.getDueIndicator(),
                    req.getAdminNoteDisplay(),
                    req.getStatus().name()
            });
        }
        return rows;
    }
}