package ui;

import model.BorrowRequest;
import model.Item;
import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseEvent;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AdminDashboardPanel extends JPanel {
    private final BorrowingSystem system;
    private final User admin;
    private final Runnable onLogout;
    private final List<Runnable> allRefreshers = new ArrayList<>();
    private JTabbedPane adminTabs;
    private JLabel kpiAvailableValue;
    private JLabel kpiPendingValue;
    private JLabel kpiActiveValue;
    private JLabel kpiOverdueValue;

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
        super(new BorderLayout(0, 12));
        this.system = system;
        this.admin = admin;
        this.onLogout = onLogout;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        buildUI();
        refreshAllTabs();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshAllTabs();
            }
        });
    }

    public void refreshAllTabs() {
        for (Runnable r : allRefreshers) {
            r.run();
        }
        if (adminTabs != null && adminTabs.getSelectedIndex() >= 0 && adminTabs.getSelectedIndex() < allRefreshers.size()) {
            allRefreshers.get(adminTabs.getSelectedIndex()).run();
        }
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

    private void buildUI() {
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setBackground(UiStyles.HEADER_NAVY);
        top.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel welcome = new JLabel("Welcome, " + admin.getFullName());
        welcome.setFont(UiStyles.FONT_BANNER_TITLE);
        welcome.setForeground(Color.WHITE);

        JLabel roleSub = new JLabel("Administrator Console  •  " + admin.getUsername());
        roleSub.setFont(UiStyles.FONT_BANNER_SUB);
        roleSub.setForeground(new Color(148, 163, 184));

        JPanel left = new JPanel(new BorderLayout(0, 2));
        left.setBackground(UiStyles.HEADER_NAVY);
        left.add(welcome, BorderLayout.NORTH);
        left.add(roleSub, BorderLayout.SOUTH);

        JButton logoutBtn = new JButton("Log out");
        UiStyles.styleSecondaryButton(logoutBtn);
        logoutBtn.addActionListener(e -> {
            refreshAllTabs();
            onLogout.run();
        });

        top.add(left, BorderLayout.WEST);
        top.add(logoutBtn, BorderLayout.EAST);

        JPanel northStack = new JPanel(new BorderLayout(0, 10));
        northStack.setBackground(UiStyles.APP_BG);
        northStack.add(top, BorderLayout.NORTH);
        northStack.add(buildKpiStrip(), BorderLayout.SOUTH);

        adminTabs = buildAdminTabs();
        adminTabs.setFont(UiStyles.FONT_BOLD);
        adminTabs.setBackground(UiStyles.APP_BG);
        adminTabs.setForeground(UiStyles.TEXT_PRIMARY);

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

    private JTabbedPane buildAdminTabs() {
        JTabbedPane tabs = new JTabbedPane();
        allRefreshers.clear();

        List<Item> itemsCache = new ArrayList<>();
        JTable itemsT = makeStyledTable(
                new String[]{"ID", "Name", "Category", "Condition", "Item Notes", "Available", "Total", "Status"},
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
        JButton updBtn = new JButton("Update Item");
        JButton delBtn = new JButton("Remove Item");
        JButton seedSamplesBtn = new JButton("Restore Sample Items");
        JButton demoResetBtn = new JButton("Clean Demo Reset");
        UiStyles.styleSecondaryButton(searchBtn);
        UiStyles.stylePrimaryButton(addBtn);
        UiStyles.styleSecondaryButton(updBtn);
        UiStyles.styleSecondaryButton(delBtn);
        UiStyles.styleSecondaryButton(seedSamplesBtn);
        UiStyles.styleSecondaryButton(demoResetBtn);

        Runnable refreshItems = () -> {
            String k = search.getText().trim().toLowerCase();
            List<Item> list = new ArrayList<>();
            for (Item i : system.getAllItems()) {
                boolean match = i.getName().toLowerCase().contains(k)
                        || i.getCategory().toLowerCase().contains(k)
                        || i.getConditionLabel().toLowerCase().contains(k)
                        || i.getConditionNoteDisplay().toLowerCase().contains(k);
                if (match && (!onlyAvail.isSelected() || i.isAvailable())) {
                    list.add(i);
                }
            }
            itemsCache.clear();
            itemsCache.addAll(list);
            fill(itemsT, itemRows(list));
            refreshKpiStrip();
        };
        allRefreshers.add(refreshItems);
        searchBtn.addActionListener(e -> refreshItems.run());
        search.addActionListener(e -> refreshItems.run());
        onlyAvail.addActionListener(e -> refreshItems.run());

        addBtn.addActionListener(e -> {
            ItemFormData f = itemForm("Add Item", "", "", 1, Item.Condition.GOOD, "");
            if (f == null) return;
            attempt(() -> {
                system.addItem(f.name, f.category, f.quantity, f.condition, f.note);
                refreshItems.run();
            });
        });

        updBtn.addActionListener(e -> {
            int id = selectedId(itemsT);
            if (id < 0) return;
            attempt(() -> {
                Item it = system.findItem(id);
                ItemFormData f = itemForm(
                        "Update Item",
                        it.getName(),
                        it.getCategory(),
                        it.getTotalQuantity(),
                        it.getCondition(),
                        it.getConditionNote()
                );
                if (f == null) return;
                system.updateItem(id, f.name, f.category, f.quantity, f.condition, f.note);
                refreshItems.run();
            });
        });

        delBtn.addActionListener(e -> {
            int id = selectedId(itemsT);
            if (id < 0) return;
            int confirm = JOptionPane.showConfirmDialog(this, "Remove this item?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                attempt(() -> {
                    system.removeItem(id);
                    refreshItems.run();
                });
            }
        });

        seedSamplesBtn.addActionListener(e -> attempt(() -> {
            system.ensureDefaultAdminExists();
            int added = system.seedSampleItemsIfEmpty();
            refreshItems.run();
            JOptionPane.showMessageDialog(
                    this,
                    added > 0
                            ? "Restored " + added + " missing sample CCS item(s) and verified default admin (admin / admin123)."
                            : "Default admin (admin / admin123) and sample CCS items are already present.",
                    "Sample Seed Data",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }));

        demoResetBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Reset all borrow requests and inventory back to the clean CCS demo state?\n"
                            + "Default admin (admin / admin123) and sample items (HDMI Cable (2m), Arduino Uno R3 Kit, Logitech Presenter) will be restored.",
                    "Confirm Clean Demo Reset",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm == JOptionPane.YES_OPTION) {
                attempt(() -> {
                    system.resetToCleanDemoState();
                    refreshAllTabs();
                    JOptionPane.showMessageDialog(
                            this,
                            "Demo state restored with default admin and sample CCS items.",
                            "Demo Reset Complete",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                });
            }
        });

        tabs.addTab(
                "Items",
                tablePanel(itemsT, row("Search:", search, onlyAvail, searchBtn), row(addBtn, updBtn, delBtn, seedSamplesBtn, demoResetBtn))
        );

        String[] reqCols = {"Req #", "Item", "Qty", "Borrower", "Room / Lab", "Requested", "Return Window", "Returned", "Admin Note", "Status"};
        List<BorrowRequest> pendingCache = new ArrayList<>();
        JTable reqT = makeStyledTable(reqCols, false, pendingCache, null);
        JButton setDuePendingBtn = new JButton("Set Return Date");
        JButton approveBtn = new JButton("Approve");
        JButton rejectBtn = new JButton("Reject");
        UiStyles.styleSecondaryButton(setDuePendingBtn);
        UiStyles.stylePrimaryButton(approveBtn);
        UiStyles.styleSecondaryButton(rejectBtn);

        Runnable refreshReq = () -> {
            pendingCache.clear();
            pendingCache.addAll(system.getPendingRequests());
            fill(reqT, requestRows(pendingCache));
            refreshKpiStrip();
        };
        allRefreshers.add(refreshReq);

        setDuePendingBtn.addActionListener(e -> {
            int id = selectedId(reqT);
            if (id < 0) return;
            attempt(() -> {
                LocalDate initial = extractDueDate(reqT, reqT.getSelectedRow(), 6);
                LocalDate picked = CalendarDatePicker.pickDate(this, initial, LocalDate.now());
                if (picked != null) {
                    system.setDueDate(id, picked);
                    refreshReq.run();
                }
            });
        });

        approveBtn.addActionListener(e -> {
            int id = selectedId(reqT);
            if (id < 0) return;
            attempt(() -> {
                LocalDate currentDue = extractExistingDueDate(reqT, reqT.getSelectedRow(), 6);
                if (currentDue == null) {
                    LocalDate picked = CalendarDatePicker.pickDate(this, LocalDate.now().plusDays(7), LocalDate.now());
                    if (picked == null) return;
                    system.setDueDate(id, picked);
                }
                system.approve(id);
                refreshReq.run();
                refreshItems.run();
            });
        });

        rejectBtn.addActionListener(e -> {
            int id = selectedId(reqT);
            if (id < 0) return;
            String note = promptAdminNote(
                    "Reject Request #" + id,
                    "Rejection Reason / Admin Note (optional):",
                    "e.g., Out of stock for lab exam"
            );
            if (note == null) return;
            attempt(() -> {
                system.reject(id, note);
                refreshReq.run();
                refreshItems.run();
            });
        });
        tabs.addTab("Pending Requests", tablePanel(reqT, null, row(setDuePendingBtn, approveBtn, rejectBtn)));

        List<BorrowRequest> borrowedCache = new ArrayList<>();
        JTable borrowedT = makeStyledTable(reqCols, false, borrowedCache, null);
        JButton setDueBorrowedBtn = new JButton("Change Return Date");
        JButton returnBtn = new JButton("Record Return");
        UiStyles.styleSecondaryButton(setDueBorrowedBtn);
        UiStyles.stylePrimaryButton(returnBtn);

        Runnable refreshBorrowed = () -> {
            borrowedCache.clear();
            borrowedCache.addAll(system.getBorrowedRecords());
            fill(borrowedT, requestRows(borrowedCache));
            refreshKpiStrip();
        };
        allRefreshers.add(refreshBorrowed);

        setDueBorrowedBtn.addActionListener(e -> {
            int id = selectedId(borrowedT);
            if (id < 0) return;
            attempt(() -> {
                LocalDate initial = extractDueDate(borrowedT, borrowedT.getSelectedRow(), 6);
                LocalDate picked = CalendarDatePicker.pickDate(this, initial, LocalDate.now());
                if (picked != null) {
                    system.setDueDate(id, picked);
                    refreshBorrowed.run();
                }
            });
        });

        returnBtn.addActionListener(e -> {
            int id = selectedId(borrowedT);
            if (id < 0) return;
            String note = promptAdminNote(
                    "Record Return for Request #" + id,
                    "Return / Condition Note (optional):",
                    "e.g., Cable tip slightly bent"
            );
            if (note == null) return;
            attempt(() -> {
                system.recordReturn(id, note);
                refreshBorrowed.run();
                refreshItems.run();
            });
        });
        tabs.addTab("Borrowed Items", tablePanel(borrowedT, null, row(setDueBorrowedBtn, returnBtn)));

        List<BorrowRequest> historyCache = new ArrayList<>();
        JTable histT = makeStyledTable(reqCols, false, historyCache, null);
        JButton exportCsvBtn = new JButton("Export CSV");
        JButton backupDbBtn = new JButton("Backup DB");
        JButton clearHistoryBtn = new JButton("Clear History");
        UiStyles.stylePrimaryButton(exportCsvBtn);
        UiStyles.styleSecondaryButton(backupDbBtn);
        UiStyles.styleSecondaryButton(clearHistoryBtn);

        Runnable refreshHist = () -> {
            historyCache.clear();
            historyCache.addAll(system.getHistory());
            fill(histT, requestRows(historyCache));
            refreshKpiStrip();
        };
        allRefreshers.add(refreshHist);

        exportCsvBtn.addActionListener(e -> exportHistoryToCsv(historyCache));

        backupDbBtn.addActionListener(e -> promptAndSaveBackup());

        clearHistoryBtn.addActionListener(e -> {
            Object[] options = {"Backup DB First & Clear", "Clear Without Backup", "Cancel"};
            int choice = JOptionPane.showOptionDialog(
                    this,
                    "Clear all borrowers and request history? This will also reset healthy item stock to full.\n"
                            + "Exporting a database backup first preserves past logs safely.",
                    "Confirm Clear History",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE,
                    null,
                    options,
                    options[0]
            );
            if (choice == JOptionPane.YES_OPTION) {
                boolean backedUp = promptAndSaveBackup();
                if (!backedUp) {
                    return;
                }
                attempt(() -> {
                    system.clearBorrowHistory();
                    refreshAllTabs();
                });
            } else if (choice == JOptionPane.NO_OPTION) {
                attempt(() -> {
                    system.clearBorrowHistory();
                    refreshAllTabs();
                });
            }
        });
        tabs.addTab("Borrowing History", tablePanel(histT, null, row(exportCsvBtn, backupDbBtn, clearHistoryBtn)));

        tabs.addChangeListener(e -> {
            int idx = tabs.getSelectedIndex();
            if (idx >= 0 && idx < allRefreshers.size()) {
                allRefreshers.get(idx).run();
            }
            refreshKpiStrip();
        });
        return tabs;
    }

    private void exportHistoryToCsv(List<BorrowRequest> records) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Borrowing History to CSV");
        chooser.setSelectedFile(new File("ccs_borrowing_report_" + LocalDate.now() + ".csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        int res = chooser.showSaveDialog(this);
        if (res != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return;
        }

        File selected = chooser.getSelectedFile();
        String fileName = selected.getName().toLowerCase().endsWith(".csv")
                ? selected.getName()
                : selected.getName() + ".csv";
        Path target = selected.toPath().getParent() != null
                ? selected.toPath().getParent().resolve(fileName)
                : Path.of(fileName);

        String[] headers = {
                "Request #", "Item", "Category", "Quantity", "Borrower",
                "Room / Lab", "Requested Date", "Due Date", "Return Date",
                "Admin Note", "Status"
        };

        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write(joinCsvRow(headers));
            writer.newLine();

            for (BorrowRequest r : records) {
                String[] rowVals = {
                        String.valueOf(r.getId()),
                        r.getItem().getName(),
                        r.getItem().getCategory(),
                        String.valueOf(r.getQuantity()),
                        r.getBorrower().getFullName(),
                        r.getRoomLabDisplay(),
                        r.getRequestDate() == null ? "" : r.getRequestDate().toString(),
                        r.getDueDate() == null ? "" : r.getDueDate().toString(),
                        r.getReturnDate() == null ? "" : r.getReturnDate().toString(),
                        r.getAdminNote(),
                        r.getStatus().name()
                };
                writer.write(joinCsvRow(rowVals));
                writer.newLine();
            }

            JOptionPane.showMessageDialog(
                    this,
                    "Exported " + records.size() + " record(s) to:\n" + target.toAbsolutePath(),
                    "CSV Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed exporting CSV: " + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static String joinCsvRow(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escapeCsv(fields[i]));
        }
        return sb.toString();
    }

    private static String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        boolean needsQuotes = safe.indexOf(',') >= 0
                || safe.indexOf('"') >= 0
                || safe.indexOf('\n') >= 0
                || safe.indexOf('\r') >= 0;
        String escaped = safe.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    private boolean promptAndSaveBackup() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save SQLite Database Backup");
        chooser.setSelectedFile(new File("ccs_borrowing_backup_" + LocalDate.now() + ".db"));
        chooser.setFileFilter(new FileNameExtensionFilter("SQLite Database (*.db)", "db"));

        int res = chooser.showSaveDialog(this);
        if (res != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return false;
        }

        File selected = chooser.getSelectedFile();
        String fileName = selected.getName().toLowerCase().endsWith(".db")
                ? selected.getName()
                : selected.getName() + ".db";
        Path target = selected.toPath().getParent() != null
                ? selected.toPath().getParent().resolve(fileName)
                : Path.of(fileName);

        try {
            system.exportDatabaseSnapshot(target);
            JOptionPane.showMessageDialog(
                    this,
                    "Database backup saved to:\n" + target.toAbsolutePath(),
                    "Backup Saved",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return true;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Backup Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        }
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

    private LocalDate extractExistingDueDate(JTable table, int row, int col) {
        if (row < 0) return null;
        Object val = table.getValueAt(row, col);
        if (val == null) {
            return null;
        }
        String raw = val.toString().trim();
        if (raw.isEmpty() || "-".equals(raw)) {
            return null;
        }
        String isoPart = raw.split("\\s+")[0];
        return LocalDate.parse(isoPart);
    }

    private LocalDate extractDueDate(JTable table, int row, int col) {
        LocalDate existing = extractExistingDueDate(table, row, col);
        return existing != null ? existing : LocalDate.now().plusDays(7);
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

    private static JTable makeStyledTable(
            String[] cols,
            boolean isItemsTable,
            List<BorrowRequest> backingRequests,
            List<Item> backingItems
    ) {
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable t = new JTable(m) {
            @Override
            public String getToolTipText(MouseEvent event) {
                int row = rowAtPoint(event.getPoint());
                if (backingRequests != null && row >= 0 && row < backingRequests.size()) {
                    return backingRequests.get(row).getDueTooltip();
                }
                if (backingItems != null && row >= 0 && row < backingItems.size()) {
                    Item it = backingItems.get(row);
                    return "Condition: " + it.getConditionLabel() + " | Notes: " + it.getConditionNoteDisplay();
                }
                return super.getToolTipText(event);
            }

            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component comp = super.prepareRenderer(renderer, row, column);
                boolean selected = isRowSelected(row);
                BorrowRequest req = (!isItemsTable && backingRequests != null && row >= 0 && row < backingRequests.size())
                        ? backingRequests.get(row)
                        : null;
                Item item = (isItemsTable && backingItems != null && row >= 0 && row < backingItems.size())
                        ? backingItems.get(row)
                        : null;

                boolean overdue = req != null && req.isOverdue();
                boolean dueToday = req != null && req.isDueToday();
                boolean damaged = item != null && item.getCondition() == Item.Condition.DAMAGED;
                boolean needsCheck = item != null && item.getCondition() == Item.Condition.NEEDS_CHECK;

                if (!selected) {
                    if (overdue || damaged) {
                        comp.setBackground(UiStyles.ERROR_BG);
                        comp.setForeground(UiStyles.TEXT_PRIMARY);
                    } else if (dueToday || needsCheck) {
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

                if (isItemsTable && column == 3 && !selected) {
                    if (damaged) {
                        comp.setForeground(UiStyles.ERROR_FG);
                    } else if (needsCheck) {
                        comp.setForeground(UiStyles.WARN_FG);
                    } else {
                        comp.setForeground(UiStyles.SUCCESS_FG);
                    }
                }

                if (!isItemsTable && column == 6 && !selected) {
                    if (overdue) {
                        comp.setForeground(UiStyles.ERROR_FG);
                    } else if (dueToday) {
                        comp.setForeground(UiStyles.WARN_FG);
                    }
                }

                int statusCol = cols.length - 1;
                if (column == statusCol && !selected) {
                    String status = String.valueOf(getValueAt(row, column));
                    if (overdue || damaged || "DAMAGED".equalsIgnoreCase(status)) {
                        comp.setForeground(UiStyles.ERROR_FG);
                    } else if ("AVAILABLE".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status) || "RETURNED".equalsIgnoreCase(status)) {
                        comp.setForeground(UiStyles.SUCCESS_FG);
                    } else if ("PENDING".equalsIgnoreCase(status) || dueToday || needsCheck || "NEEDS CHECK".equalsIgnoreCase(status)) {
                        comp.setForeground(UiStyles.WARN_FG);
                    } else {
                        comp.setForeground(UiStyles.ERROR_FG);
                    }
                }
                return comp;
            }
        };

        t.setFont(UiStyles.FONT_TABLE);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setRowHeight(28);
        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(false);
        t.setGridColor(new Color(226, 232, 240));
        t.setFillsViewportHeight(true);
        t.getTableHeader().setFont(UiStyles.FONT_BOLD);
        t.getTableHeader().setBackground(UiStyles.TABLE_HEADER_BG);
        t.getTableHeader().setForeground(UiStyles.TEXT_SECONDARY);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(0, 32));

        TableColumnModel cm = t.getColumnModel();
        if (cm.getColumnCount() > 0) {
            cm.getColumn(0).setPreferredWidth(55);
            cm.getColumn(0).setMaxWidth(70);
        }
        if (isItemsTable && cm.getColumnCount() > 4) {
            cm.getColumn(3).setPreferredWidth(105);
            cm.getColumn(4).setPreferredWidth(150);
        } else if (!isItemsTable && cm.getColumnCount() > 8) {
            cm.getColumn(4).setPreferredWidth(95);
            cm.getColumn(6).setPreferredWidth(165);
            cm.getColumn(8).setPreferredWidth(160);
        }
        return t;
    }

    private static void fill(JTable t, List<Object[]> rows) {
        DefaultTableModel m = (DefaultTableModel) t.getModel();
        m.setRowCount(0);
        for (Object[] r : rows) m.addRow(r);
    }

    private int selectedId(JTable t) {
        int r = t.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Please select a row first.");
            return -1;
        }
        return (Integer) t.getValueAt(r, 0);
    }

    private static List<Object[]> itemRows(List<Item> items) {
        List<Object[]> rows = new ArrayList<>();
        for (Item i : items) {
            rows.add(new Object[]{
                    i.getId(),
                    i.getName(),
                    i.getCategory(),
                    i.getConditionLabel(),
                    i.getConditionNoteDisplay(),
                    i.getAvailableQuantity(),
                    i.getTotalQuantity(),
                    i.getStatus()
            });
        }
        return rows;
    }

    private static List<Object[]> requestRows(List<BorrowRequest> reqs) {
        List<Object[]> rows = new ArrayList<>();
        for (BorrowRequest r : reqs) {
            rows.add(new Object[]{
                    r.getId(),
                    r.getItem().getName(),
                    r.getQuantity(),
                    r.getBorrower().getFullName(),
                    r.getRoomLabDisplay(),
                    r.getRequestDate(),
                    r.getDueIndicator(),
                    r.getReturnDate() == null ? "-" : r.getReturnDate(),
                    r.getAdminNoteDisplay(),
                    r.getStatus()
            });
        }
        return rows;
    }

    private static JPanel row(Object... parts) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        p.setBackground(UiStyles.CARD_BG);
        for (Object o : parts) {
            if (o instanceof String) {
                JLabel lbl = new JLabel((String) o);
                lbl.setFont(UiStyles.FONT_BOLD);
                lbl.setForeground(UiStyles.TEXT_PRIMARY);
                p.add(lbl);
            } else {
                p.add((Component) o);
            }
        }
        return p;
    }

    private static JPanel tablePanel(JTable table, JPanel top, JPanel bottom) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(UiStyles.CARD_BG);
        p.setBorder(UiStyles.cardBorder());
        if (top != null) p.add(top, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(table);
        sp.getViewport().setBackground(UiStyles.CARD_BG);
        sp.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true));
        p.add(sp, BorderLayout.CENTER);

        if (bottom != null) p.add(bottom, BorderLayout.SOUTH);
        return p;
    }
}