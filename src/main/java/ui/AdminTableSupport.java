package ui;

import model.BorrowRequest;
import model.Item;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

final class AdminTableSupport {
    private static final String PAGE_PROPERTY = "adminTablePage";

    private AdminTableSupport() {
    }

    static JTable makeStyledTable(
            String[] cols,
            boolean isItemsTable,
            List<BorrowRequest> backingRequests,
            List<Item> backingItems
    ) {
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model) {
            @Override
            public String getToolTipText(MouseEvent event) {
                int viewRow = rowAtPoint(event.getPoint());
                if (viewRow < 0) {
                    return super.getToolTipText(event);
                }
                int modelRow = backingRow(this, convertRowIndexToModel(viewRow));
                if (backingRequests != null && modelRow >= 0 && modelRow < backingRequests.size()) {
                    return backingRequests.get(modelRow).getDueTooltip();
                }
                if (backingItems != null && modelRow >= 0 && modelRow < backingItems.size()) {
                    Item item = backingItems.get(modelRow);
                    return "Condition: " + item.getConditionLabel() + " | Notes: "
                            + item.getConditionNoteDisplay() + " | Status: " + item.getAdminStatusLabel();
                }
                return super.getToolTipText(event);
            }

            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component component = super.prepareRenderer(renderer, row, column);
                boolean selected = isRowSelected(row);
                int modelRow = backingRow(this, convertRowIndexToModel(row));
                BorrowRequest request = backingRequests != null && modelRow >= 0 && modelRow < backingRequests.size()
                        ? backingRequests.get(modelRow)
                        : null;
                Item item = isItemsTable && backingItems != null && modelRow >= 0 && modelRow < backingItems.size()
                        ? backingItems.get(modelRow)
                        : null;
                boolean overdue = request != null && request.isOverdue();
                boolean dueToday = request != null && request.isDueToday();
                boolean damaged = item != null && item.getCondition() == Item.Condition.DAMAGED;
                boolean needsCheck = item != null && item.getCondition() == Item.Condition.NEEDS_CHECK;

                if (!selected) {
                    if (overdue || damaged) {
                        component.setBackground(UiStyles.ERROR_BG);
                    } else if (dueToday || needsCheck) {
                        component.setBackground(UiStyles.WARN_BG);
                    } else {
                        component.setBackground(row % 2 == 0 ? UiStyles.CARD_BG : UiStyles.ROW_ALT);
                    }
                    component.setForeground(UiStyles.TEXT_PRIMARY);
                } else {
                    component.setBackground(UiStyles.ROW_SELECTED);
                    component.setForeground(UiStyles.TEXT_PRIMARY);
                }

                if (!(component instanceof StatusPillRenderer)
                        && item != null && "Status".equals(getColumnName(column))) {
                    component.setForeground(item.getAdminStatus() == Item.AdminStatus.UNDER_REPAIR
                            ? UiStyles.WARN_FG : UiStyles.SUCCESS_FG);
                } else if (!(component instanceof StatusPillRenderer)
                        && !selected && item != null && "Condition".equals(getColumnName(column))) {
                    if (damaged) {
                        component.setForeground(UiStyles.ERROR_FG);
                    } else if (needsCheck) {
                        component.setForeground(UiStyles.WARN_FG);
                    } else {
                        component.setForeground(UiStyles.SUCCESS_FG);
                    }
                } else if (!selected && request != null && "Return Date".equals(getColumnName(column))) {
                    if (overdue) {
                        component.setForeground(UiStyles.ERROR_FG);
                    } else if (dueToday) {
                        component.setForeground(UiStyles.WARN_FG);
                    }
                } else if (!selected && request != null && "Status".equals(getColumnName(column))) {
                    component.setForeground(switch (request.getStatus()) {
                        case APPROVED, RETURNED -> UiStyles.SUCCESS_FG;
                        case PENDING -> UiStyles.WARN_FG;
                        case REJECTED -> UiStyles.ERROR_FG;
                    });
                }
                return component;
            }
        };

        table.setFont(UiStyles.FONT_TABLE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(226, 232, 240));
        table.getTableHeader().setFont(UiStyles.FONT_BOLD.deriveFont(10f));
        table.getTableHeader().setBackground(UiStyles.TABLE_HEADER_BG);
        table.getTableHeader().setForeground(UiStyles.TEXT_SECONDARY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));

        TableColumnModel columns = table.getColumnModel();
        DefaultTableCellRenderer left = new DefaultTableCellRenderer();
        left.setHorizontalAlignment(SwingConstants.LEFT);
        left.setVerticalAlignment(SwingConstants.CENTER);
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        center.setVerticalAlignment(SwingConstants.CENTER);
        for (int viewColumn = 0; viewColumn < columns.getColumnCount(); viewColumn++) {
            String name = table.getColumnName(viewColumn);
            columns.getColumn(viewColumn).setCellRenderer(
                    "ID".equals(name) || "Req #".equals(name) || "Qty".equals(name)
                            || "Available".equals(name) || "Total".equals(name) ? center : left
            );
            if ("ID".equals(name) || "Req #".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(48);
                columns.getColumn(viewColumn).setPreferredWidth(56);
                columns.getColumn(viewColumn).setMaxWidth(72);
            } else if ("Actions".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(52);
                columns.getColumn(viewColumn).setPreferredWidth(56);
                columns.getColumn(viewColumn).setMaxWidth(60);
            } else if ("Name".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(90);
                columns.getColumn(viewColumn).setPreferredWidth(145);
            } else if ("Item".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(90);
                columns.getColumn(viewColumn).setPreferredWidth(130);
            } else if ("Category".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(85);
                columns.getColumn(viewColumn).setPreferredWidth(120);
            } else if ("Condition".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(78);
                columns.getColumn(viewColumn).setPreferredWidth(96);
            } else if ("Item Notes".equals(name) || "Admin Note".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(74);
                columns.getColumn(viewColumn).setPreferredWidth(118);
            } else if ("Status".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(105);
                columns.getColumn(viewColumn).setPreferredWidth(112);
                columns.getColumn(viewColumn).setCellRenderer(new StatusPillRenderer());
            } else if ("Borrower".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(82);
                columns.getColumn(viewColumn).setPreferredWidth(108);
            } else if ("Room / Lab".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(75);
                columns.getColumn(viewColumn).setPreferredWidth(92);
            } else if ("Requested".equals(name) || "Borrow Date".equals(name) || "Return Date".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(76);
                columns.getColumn(viewColumn).setPreferredWidth(88);
            } else if ("Qty".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(42);
                columns.getColumn(viewColumn).setPreferredWidth(48);
            } else if ("Available".equals(name) || "Total".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(58);
                columns.getColumn(viewColumn).setPreferredWidth(68);
            }
        }
        return table;
    }

    static void fill(JTable table, List<Object[]> rows) {
        TablePage page = tablePage(table);
        if (page != null) {
            page.setRows(rows);
        } else {
            replaceRows(table, rows, 0);
        }
    }

    static int selectedId(JTable table, Component parent) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(parent, "Please select a row first.");
            return -1;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return ((Number) table.getModel().getValueAt(modelRow, 0)).intValue();
    }

    static List<Object[]> itemRows(List<Item> items) {
        List<Object[]> rows = new ArrayList<>();
        for (Item item : items) {
            rows.add(new Object[]{
                    item.getId(),
                    item.getName(),
                    item.getCategory(),
                    item.getConditionLabel(),
                    item.getConditionNoteDisplay(),
                    item.getAvailableQuantity(),
                    item.getTotalQuantity(),
                    item.getAdminStatusLabel()
            });
        }
        return rows;
    }

    static List<Object[]> requestRows(List<BorrowRequest> requests) {
        List<Object[]> rows = new ArrayList<>();
        for (BorrowRequest request : requests) {
            rows.add(new Object[]{
                    request.getId(),
                    request.getItem().getName(),
                    request.getQuantity(),
                    request.getBorrower().getFullName(),
                    request.getRoomLabDisplay(),
                    request.getRequestDate(),
                    request.getBorrowDate(),
                    request.getDueIndicator(),
                    request.getAdminNoteDisplay(),
                    request.getStatus()
            });
        }
        return rows;
    }

    static List<Object[]> borrowedRows(List<BorrowRequest> requests) {
        List<Object[]> rows = new ArrayList<>();
        for (BorrowRequest request : requests) {
            rows.add(new Object[]{
                    request.getId(),
                    request.getItem().getName(),
                    request.getQuantity(),
                    request.getBorrower().getFullName(),
                    request.getRoomLabDisplay(),
                    request.getBorrowDate(),
                    request.getDueIndicator(),
                    request.getAdminNoteDisplay(),
                    request.getStatus()
            });
        }
        return rows;
    }

    static JPanel row(Object... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        panel.setBackground(UiStyles.CARD_BG);
        addParts(panel, parts);
        return panel;
    }

    static JPanel actionRow(Object... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        panel.setBackground(UiStyles.CARD_BG);
        addParts(panel, parts);
        return panel;
    }

    private static void addParts(JPanel panel, Object... parts) {
        for (Object part : parts) {
            if (part instanceof String text) {
                JLabel label = new JLabel(text);
                label.setFont(UiStyles.FONT_BOLD);
                label.setForeground(UiStyles.TEXT_PRIMARY);
                panel.add(label);
            } else {
                panel.add((Component) part);
            }
        }
    }

    static JPanel tablePanel(JTable table, JPanel top, JPanel bottom) {
        return tablePanel(table, top, bottom, null);
    }

    static JPanel tablePanel(JTable table, JPanel top, JPanel bottom, JPanel emptyState) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(UiStyles.CARD_BG);
        panel.setBorder(UiStyles.cardBorder());
        if (top != null) {
            panel.add(top, BorderLayout.NORTH);
        }

        TablePage page = new TablePage(table, emptyState);
        table.putClientProperty(PAGE_PROPERTY, page);
        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setBackground(UiStyles.CARD_BG);
        tableContainer.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true));
        tableContainer.add(table.getTableHeader(), BorderLayout.NORTH);
        tableContainer.add(page.rowsPanel, BorderLayout.CENTER);
        panel.add(tableContainer, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(UiStyles.CARD_BG);
        footer.add(page.recordCount, BorderLayout.WEST);
        footer.add(page.navigation, BorderLayout.CENTER);
        if (bottom != null) {
            footer.add(bottom, BorderLayout.EAST);
        }
        panel.add(footer, BorderLayout.SOUTH);
        page.render();
        return panel;
    }

    private static void replaceRows(JTable table, List<Object[]> rows, int offset) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        for (int i = offset; i < rows.size(); i++) {
            model.addRow(rows.get(i));
        }
    }

    private static int backingRow(JTable table, int modelRow) {
        if (modelRow < 0) {
            return -1;
        }
        TablePage page = tablePage(table);
        return page == null ? modelRow : page.offset() + modelRow;
    }

    private static TablePage tablePage(JTable table) {
        Object value = table.getClientProperty(PAGE_PROPERTY);
        return value instanceof TablePage page ? page : null;
    }

    private static final class TablePage {
        private int pageSize;
        private final JTable table;
        private final JLayeredPane rowsPanel = new JLayeredPane() {
            @Override
            public void doLayout() {
                for (Component component : getComponents()) {
                    component.setBounds(0, 0, getWidth(), getHeight());
                }
            }
        };
        private final JPanel navigation = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        private final JLabel recordCount = new JLabel("0 records");
        private final JLabel pageLabel = new JLabel("1 / 1");
        private final JButton previous = new JButton("<");
        private final JButton next = new JButton(">");
        private final JPanel emptyState;
        private List<Object[]> rows = List.of();
        private int page;

        private TablePage(JTable table, JPanel emptyState) {
            this.table = table;
            this.emptyState = emptyState;
            pageSize = table.getModel().getColumnCount() > 9 ? 7 : 10;
            rowsPanel.setBackground(UiStyles.CARD_BG);
            JPanel tableLayer = new JPanel(new BorderLayout());
            tableLayer.setBackground(UiStyles.CARD_BG);
            tableLayer.add(table, BorderLayout.CENTER);
            rowsPanel.add(tableLayer, JLayeredPane.DEFAULT_LAYER);
            if (emptyState != null) {
                rowsPanel.add(emptyState, JLayeredPane.PALETTE_LAYER);
            }
            rowsPanel.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent event) {
                    updatePageSize();
                }
            });
            navigation.setBackground(UiStyles.CARD_BG);
            recordCount.setFont(UiStyles.FONT_SMALL);
            recordCount.setForeground(UiStyles.TEXT_MUTED);
            UiStyles.styleSecondaryButton(previous);
            UiStyles.styleSecondaryButton(next);
            previous.setMargin(new Insets(2, 8, 2, 8));
            next.setMargin(new Insets(2, 8, 2, 8));
            previous.addActionListener(event -> changePage(-1));
            next.addActionListener(event -> changePage(1));
            pageLabel.setFont(UiStyles.FONT_SMALL);
            pageLabel.setForeground(UiStyles.TEXT_SECONDARY);
            navigation.add(previous);
            navigation.add(pageLabel);
            navigation.add(next);
        }

        private void setRows(List<Object[]> rows) {
            this.rows = new ArrayList<>(rows);
            page = Math.min(page, maxPage());
            render();
        }

        private void changePage(int delta) {
            int target = Math.max(0, Math.min(maxPage(), page + delta));
            if (target != page) {
                page = target;
                render();
            }
        }

        private int offset() {
            return page * pageSize;
        }

        private int maxPage() {
            return Math.max(0, (rows.size() - 1) / pageSize);
        }

        private void updatePageSize() {
            int height = rowsPanel.getHeight();
            if (height <= 0) {
                return;
            }
            int availableRows = Math.max(1, height / table.getRowHeight());
            if (availableRows == pageSize) {
                return;
            }
            int firstVisibleRow = page * pageSize;
            pageSize = availableRows;
            page = Math.min(firstVisibleRow / pageSize, maxPage());
            render();
        }

        private void render() {
            int start = offset();
            int end = Math.min(start + pageSize, rows.size());
            DefaultTableModel model = (DefaultTableModel) table.getModel();
            model.setRowCount(0);
            for (int i = start; i < end; i++) {
                model.addRow(rows.get(i));
            }
            recordCount.setText(rows.size() + " records");
            pageLabel.setText((page + 1) + " / " + (maxPage() + 1));
            previous.setEnabled(page > 0);
            next.setEnabled(page < maxPage());
            navigation.setVisible(maxPage() > 0);
            if (emptyState != null) {
                emptyState.setVisible(rows.isEmpty());
            }
            rowsPanel.revalidate();
            rowsPanel.repaint();
        }
    }

    private static final class StatusPillRenderer extends JLabel implements TableCellRenderer {
        private Color pillBackground;

        private StatusPillRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setVerticalAlignment(SwingConstants.CENTER);
            setFont(new Font("SansSerif", Font.BOLD, 10));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean selected,
                boolean hasFocus,
                int row,
                int column
        ) {
            String status = value == null ? "" : value.toString();
            Color background;
            Color foreground;
            if ("AVAILABLE".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status)
                    || "RETURNED".equalsIgnoreCase(status)) {
                background = UiStyles.SUCCESS_BG;
                foreground = UiStyles.SUCCESS_FG;
            } else if ("PENDING".equalsIgnoreCase(status)) {
                background = UiStyles.WARN_BG;
                foreground = UiStyles.WARN_FG;
            } else if ("UNDER REPAIR".equalsIgnoreCase(status)) {
                background = UiStyles.ERROR_BG;
                foreground = UiStyles.ERROR_FG;
            } else {
                background = UiStyles.ERROR_BG;
                foreground = UiStyles.ERROR_FG;
            }
            setText(status);
            setForeground(foreground);
            pillBackground = background;
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int height = Math.min(22, getHeight() - 6);
            int width = Math.min(getWidth() - 8, getFontMetrics(getFont()).stringWidth(getText()) + 18);
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;
            g2.setColor(pillBackground == null ? UiStyles.ERROR_BG : pillBackground);
            g2.fillRoundRect(x, y, width, height, height, height);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }
}
