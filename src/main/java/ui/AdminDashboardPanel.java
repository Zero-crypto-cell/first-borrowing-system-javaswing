package ui;

import model.BorrowRequest;
import model.Item;
import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Path2D;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AdminDashboardPanel extends JPanel {
    private final BorrowingSystem system;
    private final User admin;
    private final Runnable onLogout;
    private final Runnable onRequestStatusChange;
    private final List<Runnable> allRefreshers = new ArrayList<>();
    private final Timer liveRefreshTimer = new Timer(3000, event -> refreshAllTabs());
    private JPanel adminTabs;
    private JLabel kpiAvailableValue;
    private JLabel kpiPendingValue;
    private JLabel kpiActiveValue;
    private JLabel kpiOverdueValue;
    private JButton pendingTabButton;
    private JButton borrowedTabButton;
    private AdminOverviewChartsPanel overviewCharts;
    private BorrowedRecordsPanel borrowedRecordsPanel;
    private final List<BorrowRequest> borrowedCache = new ArrayList<>();

    private static class ItemFormData {
        final String name;
        final String category;
        final int quantity;
        final Item.Condition condition;
        final String note;

        ItemFormData(String name, String category, int quantity, Item.Condition condition, String note) {
            this.name = name;
            this.category = category;
            this.quantity = quantity;
            this.condition = condition;
            this.note = note;
        }
    }

    public AdminDashboardPanel(BorrowingSystem system, User admin, Runnable onLogout) {
        this(system, admin, onLogout, () -> {
        });
    }

    public AdminDashboardPanel(
            BorrowingSystem system,
            User admin,
            Runnable onLogout,
            Runnable onRequestStatusChange
    ) {
        super(new BorderLayout(0, 12));
        this.system = system;
        this.admin = admin;
        this.onLogout = onLogout;
        this.onRequestStatusChange = onRequestStatusChange;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));
        buildUI();
        refreshAllTabs();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                Window window = SwingUtilities.getWindowAncestor(AdminDashboardPanel.this);
                if (window instanceof JFrame frame) {
                    frame.setExtendedState(frame.getExtendedState() | JFrame.MAXIMIZED_BOTH);
                }
                refreshAllTabs();
                liveRefreshTimer.start();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                liveRefreshTimer.stop();
            }
        });
    }

    public void refreshAllTabs() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshAllTabs);
            return;
        }
        for (Runnable refresh : allRefreshers) {
            refresh.run();
        }
        refreshKpiStrip();
    }

    private void refreshAfterDataChange() {
        refreshAllTabs();
        onRequestStatusChange.run();
    }

    private void refreshBorrowedChart() {
        borrowedCache.clear();
        borrowedCache.addAll(system.getBorrowedRecords());
        if (borrowedRecordsPanel != null) {
            borrowedRecordsPanel.setRequests(borrowedCache);
        }
        if (overviewCharts != null) {
            overviewCharts.setData(borrowedCache);
        }
        if (borrowedTabButton != null) {
            borrowedTabButton.setText(tabLabel("Borrowed", borrowedCache.size()));
            borrowedTabButton.setToolTipText(borrowedCache.size() + " active borrows");
        }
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

    private void buildUI() {
        Color consoleNavy = new Color(11, 19, 43);
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setBackground(consoleNavy);
        top.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel welcome = new JLabel("CCS Item Borrowing System");
        welcome.setFont(UiStyles.FONT_BANNER_TITLE);
        welcome.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("College of Computer Studies · Lab & Classroom Equipment");
        subtitle.setFont(UiStyles.FONT_BANNER_SUB);
        subtitle.setForeground(new Color(148, 163, 184));

        JPanel text = new JPanel(new BorderLayout(0, 3));
        text.setOpaque(false);
        text.add(welcome, BorderLayout.NORTH);
        text.add(subtitle, BorderLayout.SOUTH);

        JPanel brand = new JPanel(new BorderLayout(13, 0));
        brand.setOpaque(false);
        brand.add(new ItemBorrowingGUI.MonitorBadge(), BorderLayout.WEST);
        brand.add(text, BorderLayout.CENTER);

        top.setOpaque(false);
        top.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(consoleNavy, consoleNavy, 12),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        JButton logoutBtn = new JButton("Log out");
        UiStyles.styleSecondaryButton(logoutBtn);
        logoutBtn.setPreferredSize(new Dimension(100, 40));
        logoutBtn.addActionListener(e -> {
            refreshAllTabs();
            onLogout.run();
        });

        JLabel portalTag = new JLabel("EQUIPMENT PORTAL");
        portalTag.setFont(UiStyles.FONT_SMALL);
        portalTag.setForeground(new Color(147, 197, 253));
        portalTag.setToolTipText("Administrator · " + admin.getUsername());

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        headerActions.setOpaque(false);
        headerActions.add(portalTag);
        headerActions.add(logoutBtn);

        top.add(brand, BorderLayout.WEST);
        top.add(headerActions, BorderLayout.EAST);

        JPanel northStack = new JPanel(new GridBagLayout());
        northStack.setBackground(UiStyles.APP_BG);
        GridBagConstraints stackRow = new GridBagConstraints();
        stackRow.gridx = 0;
        stackRow.weightx = 1;
        stackRow.fill = GridBagConstraints.HORIZONTAL;
        stackRow.anchor = GridBagConstraints.FIRST_LINE_START;
        stackRow.insets = new Insets(0, 0, 0, 0);
        northStack.add(top, stackRow);

        stackRow.gridy = 1;
        stackRow.insets = new Insets(10, 0, 0, 0);
        northStack.add(buildKpiStrip(), stackRow);

        overviewCharts = new AdminOverviewChartsPanel();
        overviewCharts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        stackRow.gridy = 2;
        northStack.add(overviewCharts, stackRow);

        adminTabs = buildAdminTabs();

        add(northStack, BorderLayout.NORTH);
        add(adminTabs, BorderLayout.CENTER);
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
                UiStyles.roundedCardBorder(Color.WHITE, new Color(229, 231, 235), 12),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JLabel title = new JLabel(titleText);
        title.setFont(UiStyles.FONT_SMALL);
        title.setForeground(UiStyles.TEXT_MUTED);

        valueLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        valueLabel.setForeground(accentColor);

        card.add(title, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildAdminTabs() {
        allRefreshers.clear();
        JPanel tabs = new JPanel(new BorderLayout(0, 8));
        tabs.setOpaque(false);
        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabBar.setBackground(UiStyles.APP_BG);
        tabBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(229, 231, 235)));
        JPanel tabCards = new JPanel(new CardLayout());
        tabCards.setOpaque(false);

        List<Item> itemsCache = new ArrayList<>();
        JTable itemsT = AdminTableSupport.makeStyledTable(
                new String[]{"ID", "Name", "Category", "Condition", "Item Notes", "Available", "Total", "Status", "Actions"},
                true,
                null,
                itemsCache
        );
        JTextField search = new JTextField(16);
        UiStyles.styleInput(search);

        JCheckBox onlyAvail = new JCheckBox("Available only");
        onlyAvail.setFont(UiStyles.FONT_LABEL);
        onlyAvail.setBackground(UiStyles.CARD_BG);
        onlyAvail.setForeground(UiStyles.TEXT_PRIMARY);

        JButton searchBtn = new JButton("Search");
        JButton addBtn = new JButton("Add Item");
        UiStyles.styleSecondaryButton(searchBtn);
        UiStyles.stylePrimaryButton(addBtn);

        Runnable refreshItems = () -> {
            String k = search.getText().trim().toLowerCase();
            List<Item> list = new ArrayList<>();
            for (Item i : system.getAllItems()) {
                boolean match = i.getName().toLowerCase().contains(k)
                        || i.getCategory().toLowerCase().contains(k)
                        || i.getConditionLabel().toLowerCase().contains(k)
                        || i.getConditionNoteDisplay().toLowerCase().contains(k)
                        || i.getAdminStatusLabel().toLowerCase().contains(k);
                boolean availableForAdmin = i.isAvailable()
                        && i.getAdminStatus() == Item.AdminStatus.AVAILABLE;
                if (match && (!onlyAvail.isSelected() || availableForAdmin)) {
                    list.add(i);
                }
            }
            itemsCache.clear();
            itemsCache.addAll(list);
            AdminTableSupport.fill(itemsT, AdminTableSupport.itemRows(list));
            refreshKpiStrip();
        };
        allRefreshers.add(refreshItems);
        searchBtn.addActionListener(e -> refreshItems.run());
        search.addActionListener(e -> refreshItems.run());
        onlyAvail.addActionListener(e -> refreshItems.run());

        AdminActionMenu.install(itemsT, modelRow -> {
            int id = tableRowId(itemsT, modelRow);
            Item item = system.findItem(id);
            JPopupMenu menu = new JPopupMenu();

            JMenuItem update = new JMenuItem("Update Item");
            update.addActionListener(e -> updateItem(id));
            menu.add(update);

            JMenuItem remove = new JMenuItem("Remove Item");
            remove.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "Remove \"" + item.getName() + "\"?\nItems with active borrows or pending requests cannot be removed.",
                        "Confirm Remove Item",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );
                if (confirm == JOptionPane.YES_OPTION) {
                    attempt(() -> {
                        system.removeItem(id);
                        refreshAfterDataChange();
                    });
                }
            });
            menu.add(remove);

            JMenu statusMenu = new JMenu("Set Status");
            JMenuItem available = new JMenuItem(
                    (item.getAdminStatus() == Item.AdminStatus.AVAILABLE ? "✓ " : "  ") + "Available"
            );
            available.addActionListener(e -> setItemStatus(id, Item.AdminStatus.AVAILABLE));
            JMenuItem underRepair = new JMenuItem(
                    (item.getAdminStatus() == Item.AdminStatus.UNDER_REPAIR ? "✓ " : "  ") + "Under Repair"
            );
            underRepair.addActionListener(e -> setItemStatus(id, Item.AdminStatus.UNDER_REPAIR));
            statusMenu.add(available);
            statusMenu.add(underRepair);
            menu.add(statusMenu);
            return menu;
        });

        addBtn.addActionListener(e -> {
            ItemFormData f = itemForm("Add Item", "", "", 1, Item.Condition.GOOD, "");
            if (f == null) return;
            attempt(() -> {
                system.addItem(f.name, f.category, f.quantity, f.condition, f.note);
                refreshAfterDataChange();
            });
        });

        JPanel itemsPanel = AdminTableSupport.tablePanel(itemsT,
                AdminTableSupport.row("Search:", search, onlyAvail, searchBtn),
                AdminTableSupport.actionRow(addBtn));
        tabCards.add(itemsPanel, "Items");

        String[] reqCols = {
                "Req #", "Item", "Qty", "Borrower", "Room / Lab", "Requested",
                "Borrow Date", "Return Date", "Admin Note", "Status", "Actions"
        };
        List<BorrowRequest> pendingCache = new ArrayList<>();
        JTable reqT = AdminTableSupport.makeStyledTable(reqCols, false, pendingCache, null);

        Runnable refreshReq = () -> {
            pendingCache.clear();
            pendingCache.addAll(system.getPendingRequests());
            AdminTableSupport.fill(reqT, AdminTableSupport.requestRows(pendingCache));
            if (pendingTabButton != null) {
                pendingTabButton.setText(tabLabel("Pending", pendingCache.size()));
                pendingTabButton.setToolTipText(pendingCache.size() + " pending requests");
            }
            refreshKpiStrip();
        };
        allRefreshers.add(refreshReq);

        AdminActionMenu.install(reqT, modelRow -> {
            int id = tableRowId(reqT, modelRow);
            JPopupMenu menu = new JPopupMenu();

            JMenuItem setDate = new JMenuItem("Set Return Date");
            setDate.addActionListener(e -> attempt(() -> {
                BorrowRequest request = findRequest(system.getPendingRequests(), id);
                LocalDate picked = pickReturnDate(request, "Set Return Date for Request #" + id);
                if (picked != null) {
                    system.setDueDate(id, picked);
                    refreshAfterDataChange();
                }
            }));
            menu.add(setDate);

            JMenuItem approve = new JMenuItem("Approve");
            approve.addActionListener(e -> attempt(() -> {
                BorrowRequest current = findRequest(system.getPendingRequests(), id);
                if (current.getDueDate() == null) {
                    LocalDate picked = pickReturnDate(current, "Set Return Date Before Approval");
                    if (picked == null) {
                        return;
                    }
                    system.setDueDate(id, picked);
                }
                system.approve(id);
                refreshAfterDataChange();
            }));
            menu.add(approve);

            JMenuItem reject = new JMenuItem("Reject");
            reject.addActionListener(e -> {
                String note = promptAdminNote(
                        "Reject Request #" + id,
                        "Rejection Reason / Admin Note (optional):",
                        "e.g., Out of stock for lab exam"
                );
                if (note == null) {
                    return;
                }
                attempt(() -> {
                    system.reject(id, note);
                    refreshAfterDataChange();
                });
            });
            menu.add(reject);
            return menu;
        });
        JPanel pendingPanel = AdminTableSupport.tablePanel(reqT, null, null, createPendingEmptyState());
        tabCards.add(pendingPanel, "Pending");

        Runnable refreshBorrowed = () -> {
            refreshBorrowedChart();
            refreshKpiStrip();
        };
        allRefreshers.add(refreshBorrowed);

        borrowedRecordsPanel = new BorrowedRecordsPanel(
                this::recordReturn,
                this::changeReturnDate,
                this::exportCsv,
                this::backupDatabase
        );
        JPanel borrowedPanel = new JPanel(new BorderLayout());
        borrowedPanel.setOpaque(false);
        borrowedPanel.add(borrowedRecordsPanel, BorderLayout.CENTER);
        tabCards.add(borrowedPanel, "Borrowed");

        JButton itemsTabButton = createTabButton("Items", true);
        pendingTabButton = createTabButton(tabLabel("Pending", 0), false);
        borrowedTabButton = createTabButton(tabLabel("Borrowed", 0), false);
        tabBar.add(itemsTabButton);
        tabBar.add(pendingTabButton);
        tabBar.add(borrowedTabButton);

        JButton[] tabButtons = {itemsTabButton, pendingTabButton, borrowedTabButton};
        String[] tabNames = {"Items", "Pending", "Borrowed"};
        for (int index = 0; index < tabButtons.length; index++) {
            int selectedIndex = index;
            tabButtons[index].addActionListener(event -> {
                ((CardLayout) tabCards.getLayout()).show(tabCards, tabNames[selectedIndex]);
                for (int buttonIndex = 0; buttonIndex < tabButtons.length; buttonIndex++) {
                    styleTabButton(tabButtons[buttonIndex], buttonIndex == selectedIndex);
                }
                allRefreshers.get(selectedIndex).run();
                refreshKpiStrip();
            });
        }
        tabs.add(tabBar, BorderLayout.NORTH);
        tabs.add(tabCards, BorderLayout.CENTER);
        return tabs;
    }

    private JButton createTabButton(String title, boolean selected) {
        JButton button = new JButton(title);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(10, 16, 8, 16));
        styleTabButton(button, selected);
        return button;
    }

    private String tabLabel(String title, int count) {
        return "<html>" + title + "&nbsp;<span style='background-color:#E5E7EB;color:#0F172A;padding:2px 5px;'>"
                + count + "</span></html>";
    }

    private void styleTabButton(JButton button, boolean selected) {
        button.setFont(selected ? UiStyles.FONT_BOLD : UiStyles.FONT_LABEL);
        button.setForeground(selected ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.TEXT_SECONDARY);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, selected ? UiStyles.ACCENT_BLUE : UiStyles.APP_BG),
                BorderFactory.createEmptyBorder(8, 16, 7, 16)
        ));
    }

    private JPanel createPendingEmptyState() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(Color.WHITE);
        empty.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        EmptyCheckIcon icon = new EmptyCheckIcon();
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        icon.setMaximumSize(new Dimension(48, 48));
        JLabel title = new JLabel("You're all caught up");
        title.setFont(UiStyles.FONT_SECTION.deriveFont(Font.BOLD, 18f));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel subtitle = new JLabel("No pending requests. New borrow requests will appear here.");
        subtitle.setFont(UiStyles.FONT_SMALL);
        subtitle.setForeground(UiStyles.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(icon);
        content.add(Box.createVerticalStrut(8));
        content.add(title);
        content.add(Box.createVerticalStrut(4));
        content.add(subtitle);
        empty.add(content, new GridBagConstraints());
        return empty;
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Inventory and Borrowing Data");
        chooser.setSelectedFile(new File("ccs_borrowing_export.csv"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination = withExtension(chooser.getSelectedFile().toPath(), ".csv");
        if (!confirmOverwrite(destination)) {
            return;
        }
        try {
            AdminDataExport.writeCsv(system, destination);
            JOptionPane.showMessageDialog(
                    this,
                    "CSV export saved to:\n" + destination.toAbsolutePath(),
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException | IllegalStateException ex) {
            showActionError("CSV export failed: " + ex.getMessage());
        }
    }

    private void backupDatabase() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Back Up SQLite Database");
        chooser.setSelectedFile(new File("ccs_borrowing_backup.db"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "SQLite database files (*.db)", "db"
        ));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination = withExtension(chooser.getSelectedFile().toPath(), ".db");
        if (!confirmOverwrite(destination)) {
            return;
        }
        try {
            system.exportDatabaseSnapshot(destination);
            JOptionPane.showMessageDialog(
                    this,
                    "Database backup saved to:\n" + destination.toAbsolutePath(),
                    "Backup Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showActionError("Database backup failed: " + ex.getMessage());
        }
    }

    private boolean confirmOverwrite(Path destination) {
        if (!destination.toFile().exists()) {
            return true;
        }
        return JOptionPane.showConfirmDialog(
                this,
                "Replace the existing file \"" + destination.getFileName() + "\"?",
                "Confirm Overwrite",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        ) == JOptionPane.YES_OPTION;
    }

    private Path withExtension(Path path, String extension) {
        String fileName = path.getFileName().toString();
        if (fileName.toLowerCase(java.util.Locale.ROOT).endsWith(extension)) {
            return path;
        }
        return path.resolveSibling(fileName + extension);
    }

    private void showActionError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private BorrowRequest findRequest(List<BorrowRequest> requests, int id) {
        return requests.stream()
                .filter(request -> request.getId() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Request #" + id + " is no longer available."));
    }

    private void changeReturnDate(int id) {
        attempt(() -> {
            BorrowRequest request = findRequest(system.getBorrowedRecords(), id);
            LocalDate picked = pickReturnDate(request, "Change Return Date for Request #" + id);
            if (picked != null) {
                system.setDueDate(id, picked);
                refreshAfterDataChange();
            }
        });
    }

    private void recordReturn(int id) {
        JCheckBox brokenCheck = new JCheckBox("Item is broken");
        brokenCheck.setFont(UiStyles.FONT_LABEL);
        brokenCheck.setForeground(UiStyles.TEXT_PRIMARY);
        brokenCheck.setBackground(UiStyles.CARD_BG);
        JLabel hint = new JLabel("Leave unchecked if the item is in good condition.");
        hint.setFont(UiStyles.FONT_SMALL);
        hint.setForeground(UiStyles.TEXT_MUTED);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(UiStyles.CARD_BG);
        panel.add(brokenCheck, BorderLayout.NORTH);
        panel.add(hint, BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Record Return for Request #" + id,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        boolean broken = brokenCheck.isSelected();
        attempt(() -> {
            system.recordReturn(id, broken);
            refreshAfterDataChange();
        });
    }

    private String promptAdminNote(String dialogTitle, String promptText, String hintText) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(UiStyles.CARD_BG);

        JLabel label = new JLabel(promptText);
        label.setFont(UiStyles.FONT_BOLD);
        label.setForeground(UiStyles.TEXT_PRIMARY);

        JTextField noteField = new JTextField(26);
        UiStyles.styleInput(noteField);
        noteField.setToolTipText(hintText);

        JLabel hint = new JLabel("Hint: " + hintText);
        hint.setFont(UiStyles.FONT_SMALL);
        hint.setForeground(UiStyles.TEXT_MUTED);

        panel.add(label, BorderLayout.NORTH);
        panel.add(noteField, BorderLayout.CENTER);
        panel.add(hint, BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                dialogTitle,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        return result == JOptionPane.OK_OPTION ? noteField.getText().trim() : null;
    }

    private int tableRowId(JTable table, int modelRow) {
        return ((Number) table.getModel().getValueAt(modelRow, 0)).intValue();
    }

    private void updateItem(int id) {
        attempt(() -> {
            Item item = system.findItem(id);
            ItemFormData data = itemForm(
                    "Update Item",
                    item.getName(),
                    item.getCategory(),
                    item.getTotalQuantity(),
                    item.getCondition(),
                    item.getConditionNote()
            );
            if (data == null) {
                return;
            }
            system.updateItem(id, data.name, data.category, data.quantity, data.condition, data.note);
            refreshAfterDataChange();
        });
    }

    private void setItemStatus(int id, Item.AdminStatus status) {
        attempt(() -> {
            system.setItemAdminStatus(id, status);
            refreshAfterDataChange();
        });
    }

    private LocalDate pickReturnDate(BorrowRequest request, String title) {
        LocalDate minimum = request.getBorrowDate();
        if (minimum == null || minimum.isBefore(LocalDate.now())) {
            minimum = LocalDate.now();
        }
        LocalDate initial = request.getDueDate();
        if (initial == null || initial.isBefore(minimum)) {
            initial = minimum.plusDays(7);
        }
        return CalendarDatePicker.pickDate(this, initial, minimum, title);
    }

    private void attempt(Runnable action) {
        try {
            action.run();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date. Use YYYY-MM-DD.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private ItemFormData itemForm(
            String title,
            String name,
            String category,
            int quantity,
            Item.Condition condition,
            String note
    ) {
        JTextField n = new JTextField(name, 18);
        JTextField c = new JTextField(category, 18);
        JSpinner q = new JSpinner(new SpinnerNumberModel(Math.max(1, quantity), 1, 9999, 1));
        JComboBox<String> condBox = new JComboBox<>(new String[]{"Good", "Needs Check", "Damaged"});
        condBox.setSelectedItem(condition == null ? "Good" : condition.getLabel());
        UiStyles.styleComboBox(condBox);

        JTextField noteField = new JTextField(note == null ? "" : note, 18);
        UiStyles.styleInput(n);
        UiStyles.styleInput(c);
        UiStyles.styleInput(noteField);

        JLabel condHint = new JLabel("Only 'Good' items can be handed out as available stock.");
        condHint.setFont(UiStyles.FONT_SMALL);
        condHint.setForeground(UiStyles.TEXT_MUTED);

        JPanel p = new JPanel(new GridLayout(5, 2, 8, 8));
        p.setBackground(UiStyles.CARD_BG);
        p.add(new JLabel("Name:")); p.add(n);
        p.add(new JLabel("Category:")); p.add(c);
        p.add(new JLabel("Quantity:")); p.add(q);
        p.add(new JLabel("Condition:")); p.add(condBox);
        p.add(new JLabel("Item Notes:")); p.add(noteField);

        JPanel container = new JPanel(new BorderLayout(0, 6));
        container.setBackground(UiStyles.CARD_BG);
        container.add(p, BorderLayout.CENTER);
        container.add(condHint, BorderLayout.SOUTH);

        int r = JOptionPane.showConfirmDialog(this, container, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return null;
        }
        Item.Condition selectedCond = Item.Condition.fromString(String.valueOf(condBox.getSelectedItem()));
        return new ItemFormData(
                n.getText(),
                c.getText(),
                Integer.parseInt(q.getValue().toString()),
                selectedCond,
                noteField.getText().trim()
        );
    }

    private static final class EmptyCheckIcon extends JComponent {
        private EmptyCheckIcon() {
            setPreferredSize(new Dimension(48, 48));
            setMinimumSize(new Dimension(48, 48));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.SUCCESS_BG);
            g2.fillOval(1, 1, 46, 46);
            g2.setColor(UiStyles.STATUS_APPROVED_ICON);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D check = new Path2D.Float();
            check.moveTo(14, 25);
            check.lineTo(21, 32);
            check.lineTo(35, 17);
            g2.draw(check);
            g2.dispose();
        }
    }

}