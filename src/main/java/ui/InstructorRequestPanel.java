package ui;

import model.BorrowRequest;
import model.Item;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class InstructorRequestPanel extends JPanel {
    private final BorrowingSystem system;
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
    private JSpinner qtySpinner;

    public InstructorRequestPanel(BorrowingSystem system) {
        super(new BorderLayout(16, 16));
        this.system = system;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
        buildUI();
        refreshItems();
        refreshHistory();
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

        UiStyles.fillTable(historyTable, toHistoryRows(filtered));
        if (historyCountBadge != null) {
            historyCountBadge.setText(filtered.size() + " record(s)");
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

        historyTable = UiStyles.createRequestsLogTable();
        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.getViewport().setBackground(UiStyles.CARD_BG);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true));

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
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

        qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        qtySpinner.setFont(UiStyles.FONT_LABEL);
        JComponent editor = qtySpinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor spinnerEditor) {
            spinnerEditor.getTextField().setColumns(5);
            UiStyles.styleInput(spinnerEditor.getTextField());
        }

        JLabel adminAuthorityNote = new JLabel("Expected return date is set by the admin.");
        adminAuthorityNote.setFont(UiStyles.FONT_SMALL);
        adminAuthorityNote.setForeground(UiStyles.TEXT_MUTED);

        c.gridx = 0; c.gridy = 0; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(fieldLabel("Instructor Name"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        formGrid.add(instructorNameField, c);

        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(fieldLabel("Quantity"), c);
        c.gridx = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        formGrid.add(qtySpinner, c);

        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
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

        JButton submitBtn = new JButton("Submit Borrow Request");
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

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiStyles.FONT_BOLD);
        lbl.setForeground(UiStyles.TEXT_SECONDARY);
        return lbl;
    }

    private void syncSelectionDetails() {
        int row = itemsTable.getSelectedRow();
        if (row < 0) {
            selectedItemTitle.setText("No item selected");
            selectedStockHint.setText("Select an item from the catalog to borrow.");
            selectedStockHint.setForeground(UiStyles.TEXT_MUTED);
            return;
        }
        Object id = itemsTable.getValueAt(row, 0);
        Object name = itemsTable.getValueAt(row, 1);
        Object category = itemsTable.getValueAt(row, 2);
        int avail = Integer.parseInt(String.valueOf(itemsTable.getValueAt(row, 3)));

        selectedItemTitle.setText("#" + id + "  " + name);
        selectedStockHint.setText(category + "  •  " + avail + " unit(s) available");
        selectedStockHint.setForeground(UiStyles.SUCCESS_FG);

        SpinnerNumberModel model = (SpinnerNumberModel) qtySpinner.getModel();
        model.setMaximum(Math.max(1, avail));
        if ((Integer) qtySpinner.getValue() > Math.max(1, avail)) {
            qtySpinner.setValue(1);
        }
    }

    private void setFeedback(String message, Color bg, Color fg) {
        feedbackBanner.setText(message);
        feedbackBanner.setBackground(bg);
        feedbackBanner.setForeground(fg);
    }

    private void submitRequest() {
        int selectedRow = itemsTable.getSelectedRow();
        if (selectedRow < 0) {
            setFeedback("Please select an item from the catalog first.", UiStyles.WARN_BG, UiStyles.WARN_FG);
            return;
        }
        int itemId = (Integer) itemsTable.getValueAt(selectedRow, 0);

        try {
            BorrowRequest req = system.requestBorrow(
                    instructorNameField.getText(),
                    itemId,
                    (Integer) qtySpinner.getValue()
            );
            setFeedback(
                    "Submitted Request #" + req.getId() + " for " + req.getBorrower().getFullName() + " (PENDING).",
                    UiStyles.SUCCESS_BG,
                    UiStyles.SUCCESS_FG
            );
            instructorNameField.setText("");
            qtySpinner.setValue(1);
            refreshItems();
            refreshHistory();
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
                    req.getDueDate() == null ? "-" : req.getDueDate().toString(),
                    req.getStatus().name()
            });
        }
        return rows;
    }
}