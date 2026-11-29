package ui;

import model.BorrowRequest;
import model.Item;
import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AdminDashboardPanel extends JPanel {
    private final BorrowingSystem system;
    private final User admin;
    private final Runnable onLogout;

    public AdminDashboardPanel(BorrowingSystem system, User admin, Runnable onLogout) {
        super(new BorderLayout(0, 12));
        this.system = system;
        this.admin = admin;
        this.onLogout = onLogout;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        buildUI();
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
        logoutBtn.addActionListener(e -> onLogout.run());

        top.add(left, BorderLayout.WEST);
        top.add(logoutBtn, BorderLayout.EAST);

        JTabbedPane tabs = buildAdminTabs();
        tabs.setFont(UiStyles.FONT_BOLD);
        tabs.setBackground(UiStyles.APP_BG);
        tabs.setForeground(UiStyles.TEXT_PRIMARY);

        add(top, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
    }

    private JTabbedPane buildAdminTabs() {
        JTabbedPane tabs = new JTabbedPane();
        List<Runnable> refreshers = new ArrayList<>();

        JTable itemsT = makeStyledTable(
                new String[]{"ID", "Name", "Category", "Available", "Total", "Status"},
                true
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
        UiStyles.styleSecondaryButton(searchBtn);
        UiStyles.stylePrimaryButton(addBtn);
        UiStyles.styleSecondaryButton(updBtn);
        UiStyles.styleSecondaryButton(delBtn);

        Runnable refreshItems = () -> {
            String k = search.getText().trim().toLowerCase();
            List<Item> list = new ArrayList<>();
            for (Item i : system.getAllItems()) {
                boolean match = i.getName().toLowerCase().contains(k) || i.getCategory().toLowerCase().contains(k);
                if (match && (!onlyAvail.isSelected() || i.isAvailable())) {
                    list.add(i);
                }
            }
            fill(itemsT, itemRows(list));
        };
        refreshers.add(refreshItems);
        searchBtn.addActionListener(e -> refreshItems.run());
        search.addActionListener(e -> refreshItems.run());
        onlyAvail.addActionListener(e -> refreshItems.run());

        addBtn.addActionListener(e -> {
            String[] f = itemForm("Add Item", "", "", 1);
            if (f == null) return;
            attempt(() -> {
                system.addItem(f[0], f[1], Integer.parseInt(f[2]));
                refreshItems.run();
            });
        });

        updBtn.addActionListener(e -> {
            int id = selectedId(itemsT);
            if (id < 0) return;
            attempt(() -> {
                Item it = system.findItem(id);
                String[] f = itemForm("Update Item", it.getName(), it.getCategory(), it.getTotalQuantity());
                if (f == null) return;
                system.updateItem(id, f[0], f[1], Integer.parseInt(f[2]));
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
        tabs.addTab("Items", tablePanel(itemsT, row("Search:", search, onlyAvail, searchBtn), row(addBtn, updBtn, delBtn)));

        String[] reqCols = {"Req #", "Item", "Qty", "Borrower", "Requested", "Return Date", "Returned", "Status"};
        JTable reqT = makeStyledTable(reqCols, false);
        JButton setDuePendingBtn = new JButton("Set Return Date");
        JButton approveBtn = new JButton("Approve");
        JButton rejectBtn = new JButton("Reject");
        UiStyles.styleSecondaryButton(setDuePendingBtn);
        UiStyles.stylePrimaryButton(approveBtn);
        UiStyles.styleSecondaryButton(rejectBtn);

        Runnable refreshReq = () -> fill(reqT, requestRows(system.getPendingRequests()));
        refreshers.add(refreshReq);

        setDuePendingBtn.addActionListener(e -> {
            int id = selectedId(reqT);
            if (id < 0) return;
            attempt(() -> {
                LocalDate initial = extractDueDate(reqT, reqT.getSelectedRow(), 5);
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
                LocalDate currentDue = extractExistingDueDate(reqT, reqT.getSelectedRow(), 5);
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
            attempt(() -> {
                system.reject(id);
                refreshReq.run();
            });
        });
        tabs.addTab("Pending Requests", tablePanel(reqT, null, row(setDuePendingBtn, approveBtn, rejectBtn)));

        JTable borrowedT = makeStyledTable(reqCols, false);
        JButton setDueBorrowedBtn = new JButton("Change Return Date");
        JButton returnBtn = new JButton("Record Return");
        UiStyles.styleSecondaryButton(setDueBorrowedBtn);
        UiStyles.stylePrimaryButton(returnBtn);

        Runnable refreshBorrowed = () -> fill(borrowedT, requestRows(system.getBorrowedRecords()));
        refreshers.add(refreshBorrowed);

        setDueBorrowedBtn.addActionListener(e -> {
            int id = selectedId(borrowedT);
            if (id < 0) return;
            attempt(() -> {
                LocalDate initial = extractDueDate(borrowedT, borrowedT.getSelectedRow(), 5);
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
            attempt(() -> {
                system.recordReturn(id);
                refreshBorrowed.run();
                refreshItems.run();
            });
        });
        tabs.addTab("Borrowed Items", tablePanel(borrowedT, null, row(setDueBorrowedBtn, returnBtn)));

        JTable histT = makeStyledTable(reqCols, false);
        Runnable refreshHist = () -> fill(histT, requestRows(system.getHistory()));
        refreshers.add(refreshHist);
        tabs.addTab("Borrowing History", tablePanel(histT, null, null));

        for (Runnable r : refreshers) {
            r.run();
        }
        tabs.addChangeListener(e -> refreshers.get(tabs.getSelectedIndex()).run());
        return tabs;
    }

    private LocalDate extractExistingDueDate(JTable table, int row, int col) {
        if (row < 0) return null;
        Object val = table.getValueAt(row, col);
        if (val == null || "-".equals(val.toString())) {
            return null;
        }
        return LocalDate.parse(val.toString());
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

    private String[] itemForm(String title, String name, String category, int quantity) {
        JTextField n = new JTextField(name, 18);
        JTextField c = new JTextField(category, 18);
        JSpinner q = new JSpinner(new SpinnerNumberModel(Math.max(1, quantity), 1, 9999, 1));
        UiStyles.styleInput(n);
        UiStyles.styleInput(c);

        JPanel p = new JPanel(new GridLayout(3, 2, 8, 8));
        p.setBackground(UiStyles.CARD_BG);
        p.add(new JLabel("Name:")); p.add(n);
        p.add(new JLabel("Category:")); p.add(c);
        p.add(new JLabel("Quantity:")); p.add(q);

        int r = JOptionPane.showConfirmDialog(this, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return r == JOptionPane.OK_OPTION ? new String[]{n.getText(), c.getText(), q.getValue().toString()} : null;
    }

    private static JTable makeStyledTable(String[] cols, boolean isItemsTable) {
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable t = new JTable(m) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component comp = super.prepareRenderer(renderer, row, column);
                boolean selected = isRowSelected(row);
                if (!selected) {
                    comp.setBackground(row % 2 == 0 ? UiStyles.CARD_BG : UiStyles.ROW_ALT);
                    comp.setForeground(UiStyles.TEXT_PRIMARY);
                } else {
                    comp.setBackground(UiStyles.ROW_SELECTED);
                    comp.setForeground(UiStyles.TEXT_PRIMARY);
                }

                int statusCol = isItemsTable ? 5 : cols.length - 1;
                if (column == statusCol && !selected) {
                    String status = String.valueOf(getValueAt(row, column));
                    if ("AVAILABLE".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status) || "RETURNED".equalsIgnoreCase(status)) {
                        comp.setForeground(UiStyles.SUCCESS_FG);
                    } else if ("PENDING".equalsIgnoreCase(status)) {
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
            rows.add(new Object[]{i.getId(), i.getName(), i.getCategory(), i.getAvailableQuantity(), i.getTotalQuantity(), i.getStatus()});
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
                    r.getRequestDate(),
                    r.getDueDate() == null ? "-" : r.getDueDate(),
                    r.getReturnDate() == null ? "-" : r.getReturnDate(),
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