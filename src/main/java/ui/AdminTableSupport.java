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
import java.awt.event.MouseMotionAdapter;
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
        int[] hoveredRow = {-1};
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
                int viewColumn = columnAtPoint(event.getPoint());
                if (isItemsTable && backingItems != null) {
                    Item item = findItemById(backingItems, this, viewRow);
                    if (item != null && viewColumn >= 0 && "Notes".equals(getColumnName(viewColumn))) {
                        return item.getConditionNoteDisplay();
                    }
                    if (item != null) {
                        return "Condition: " + item.getConditionLabel() + " | Notes: "
                                + item.getConditionNoteDisplay() + " | Status: " + item.getAdminStatusLabel();
                    }
                }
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
                    if (isItemsTable) {
                        component.setBackground(row == hoveredRow[0]
                                ? new Color(249, 250, 251)
                                : Color.WHITE);
                    } else if (overdue || damaged) {
                        component.setBackground(UiStyles.ERROR_BG);
                        component.setForeground(UiStyles.TEXT_PRIMARY);
                    } else if (dueToday || needsCheck) {
                        component.setBackground(UiStyles.WARN_BG);
                        component.setForeground(UiStyles.TEXT_PRIMARY);
                    } else {
                        component.setBackground(row % 2 == 0 ? UiStyles.CARD_BG : UiStyles.ROW_ALT);
                        component.setForeground(UiStyles.TEXT_PRIMARY);
                    }
                } else {
                    component.setBackground(UiStyles.ROW_SELECTED);
                    if (!isItemsTable) {
                        component.setForeground(UiStyles.TEXT_PRIMARY);
                    }
                }
                if (AdminActionMenu.isRowOpen(this, row)) {
                    component.setBackground(new Color(239, 246, 255));
                    component.setForeground(UiStyles.TEXT_PRIMARY);
                }

                if (!isItemsTable && !(component instanceof StatusPillRenderer)
                        && item != null && "Status".equals(getColumnName(column))) {
                    component.setForeground(item.getAdminStatus() == Item.AdminStatus.UNDER_REPAIR
                            ? UiStyles.WARN_FG : UiStyles.SUCCESS_FG);
                } else if (!isItemsTable && !(component instanceof StatusPillRenderer)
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
        table.setRowHeight(isItemsTable ? 52 : 30);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(isItemsTable ? new Color(229, 231, 235) : new Color(226, 232, 240));
        table.getTableHeader().setFont(UiStyles.FONT_BOLD.deriveFont(10f));
        table.getTableHeader().setBackground(isItemsTable ? new Color(249, 250, 251) : UiStyles.TABLE_HEADER_BG);
        table.getTableHeader().setForeground(isItemsTable ? new Color(75, 85, 99) : UiStyles.TEXT_SECONDARY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, isItemsTable ? 44 : 34));
        if (isItemsTable) {
            table.putClientProperty("adminItemsTable", true);
            table.getTableHeader().setDefaultRenderer((headerTable, value, selected, focused, row, column) -> {
                JLabel label = new JLabel(value == null ? "" : value.toString().toUpperCase());
                label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
                label.setForeground(new Color(75, 85, 99));
                label.setBackground(new Color(249, 250, 251));
                label.setOpaque(true);
                label.setBorder(BorderFactory.createEmptyBorder(0,
                        "ACTIONS".equalsIgnoreCase(String.valueOf(value)) ? 4 : 10,
                        0, "ACTIONS".equalsIgnoreCase(String.valueOf(value)) ? 4 : 10));
                return label;
            });
            table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            table.addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent event) {
                    int row = table.rowAtPoint(event.getPoint());
                    if (hoveredRow[0] != row) {
                        hoveredRow[0] = row;
                        table.repaint();
                    }
                }
            });
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent event) {
                    hoveredRow[0] = -1;
                    table.repaint();
                }
            });
            table.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent event) {
                    updateItemColumnWidths(table);
                }
            });
        }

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
            if (isItemsTable && "ID".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(52);
                columns.getColumn(viewColumn).setCellRenderer(new ItemIdRenderer());
            } else if (isItemsTable && "Name".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(130);
                columns.getColumn(viewColumn).setCellRenderer(new ItemNameRenderer());
            } else if (isItemsTable && "Category".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(100);
            } else if (isItemsTable && "Condition".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(120);
                columns.getColumn(viewColumn).setCellRenderer(new ItemConditionRenderer(backingItems));
            } else if (isItemsTable && "Notes".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(120);
                columns.getColumn(viewColumn).setCellRenderer(new ItemNotesRenderer());
            } else if (isItemsTable && "Availability".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(170);
                columns.getColumn(viewColumn).setCellRenderer(new ItemAvailabilityRenderer(backingItems));
            } else if (isItemsTable && "Status".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(120);
                columns.getColumn(viewColumn).setCellRenderer(new ItemStatusRenderer(backingItems));
            } else if ("ID".equals(name) || "Req #".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(48);
                columns.getColumn(viewColumn).setPreferredWidth(56);
                columns.getColumn(viewColumn).setMaxWidth(72);
            } else if ("Actions".equals(name)) {
                columns.getColumn(viewColumn).setMinWidth(isItemsTable ? 80 : 52);
                columns.getColumn(viewColumn).setPreferredWidth(isItemsTable ? 84 : 56);
                columns.getColumn(viewColumn).setMaxWidth(isItemsTable ? 100 : 60);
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
        if (isItemsTable) {
            updateItemColumnWidths(table);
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
                    item.getAdminStatusLabel(),
                    item.getId()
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
        return tablePanel(table, top, bottom, null, false);
    }

    static JPanel tablePanel(JTable table, JPanel top, JPanel bottom, JPanel emptyState) {
        return tablePanel(table, top, bottom, emptyState, false);
    }

    static JPanel itemsTablePanel(JTable table, JPanel toolbarAndCategories) {
        return tablePanel(table, toolbarAndCategories, null, null, true);
    }

    private static JPanel tablePanel(
            JTable table,
            JPanel top,
            JPanel bottom,
            JPanel emptyState,
            boolean itemTable
    ) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(UiStyles.CARD_BG);
        panel.setBorder(itemTable
                ? BorderFactory.createCompoundBorder(
                        UiStyles.roundedCardBorder(Color.WHITE, new Color(229, 231, 235), 12),
                        BorderFactory.createEmptyBorder(16, 16, 12, 16))
                : UiStyles.cardBorder());
        if (top != null) {
            panel.add(top, BorderLayout.NORTH);
        }

        TablePage page = new TablePage(table, emptyState, itemTable);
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
        footer.add(itemTable ? page.numberedNavigation : page.navigation,
                itemTable ? BorderLayout.EAST : BorderLayout.CENTER);
        if (bottom != null) {
            footer.add(bottom, BorderLayout.EAST);
        }
        panel.add(footer, BorderLayout.SOUTH);
        page.render();
        return panel;
    }

    private static void updateItemColumnWidths(JTable table) {
        if (table.getColumnCount() != 8 || table.getWidth() <= 0) {
            return;
        }
        int[] minimum = {52, 130, 100, 120, 120, 170, 120, 80};
        double[] weights = {0.6, 2.0, 1.2, 1.1, 1.7, 1.8, 1.1, 0.6};
        int minTotal = 0;
        double weightTotal = 0;
        for (int value : minimum) minTotal += value;
        for (double value : weights) weightTotal += value;
        int width = table.getWidth();
        int[] widths = new int[minimum.length];
        int allocated = 0;
        if (width >= minTotal) {
            int extra = width - minTotal;
            int distributed = 0;
            for (int i = 0; i < widths.length; i++) {
                int share = (int) Math.floor(extra * weights[i] / weightTotal);
                widths[i] = minimum[i] + share;
                distributed += share;
            }
            widths[widths.length - 1] += extra - distributed;
        } else {
            double scale = width / (double) minTotal;
            for (int i = 0; i < widths.length; i++) {
                widths[i] = Math.max(1, (int) Math.floor(minimum[i] * scale));
                allocated += widths[i];
            }
            widths[widths.length - 1] += width - allocated;
        }
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setWidth(widths[i]);
        }
    }

    private static Item itemAt(JTable table, int viewRow, List<Item> items) {
        return findItemById(items, table, viewRow);
    }

    private static Item findItemById(List<Item> items, JTable table, int viewRow) {
        if (items == null || viewRow < 0 || viewRow >= table.getRowCount()) return null;
        Object value = table.getValueAt(viewRow, 0);
        if (!(value instanceof Number itemId)) return null;
        for (Item item : items) {
            if (item.getId() == itemId.intValue()) return item;
        }
        return null;
    }

    private static final class ItemIdRenderer extends DefaultTableCellRenderer {
        private ItemIdRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setForeground(new Color(107, 114, 128));
            setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column
        ) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            if (!selected) setForeground(new Color(107, 114, 128));
            return this;
        }
    }

    private static final class ItemNameRenderer extends DefaultTableCellRenderer {
        private ItemNameRenderer() {
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        }
    }

    private static final class ItemNotesRenderer extends DefaultTableCellRenderer {
        private ItemNotesRenderer() {
            setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            setForeground(new Color(75, 85, 99));
            setToolTipText(null);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column
        ) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            String text = value == null ? "" : value.toString();
            int availableWidth = Math.max(0, table.getColumnModel().getColumn(column).getWidth() - 20);
            FontMetrics metrics = getFontMetrics(getFont());
            while (!text.isEmpty() && metrics.stringWidth(text) > availableWidth) {
                text = text.substring(0, text.length() - 1);
            }
            if (!text.equals(value == null ? "" : value.toString())) {
                while (!text.isEmpty() && metrics.stringWidth(text + "\u2026") > availableWidth) {
                    text = text.substring(0, text.length() - 1);
                }
                text += "\u2026";
            }
            setText(text);
            if (!selected) setForeground(new Color(75, 85, 99));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            return this;
        }
    }

    private static final class ItemConditionRenderer extends JPanel implements TableCellRenderer {
        private final List<Item> items;
        private final JLabel text = new JLabel();
        private Color dotColor = new Color(21, 128, 61);

        private ItemConditionRenderer(List<Item> items) {
            super(new FlowLayout(FlowLayout.LEFT, 7, 0));
            this.items = items;
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
            add(new JPanel() {
                {
                    setOpaque(false);
                    setPreferredSize(new Dimension(8, 8));
                }

                @Override
                protected void paintComponent(Graphics graphics) {
                    graphics.setColor(dotColor);
                    graphics.fillOval(0, 0, 8, 8);
                }
            });
            text.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            add(text);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column
        ) {
            Item item = itemAt(table, row, items);
            if (item == null) {
                Object raw = table.getModel().getValueAt(table.convertRowIndexToModel(row), 3);
                String condition = raw == null ? "" : raw.toString();
                text.setText(condition);
                dotColor = condition.equalsIgnoreCase("Good")
                        ? new Color(21, 128, 61) : condition.equalsIgnoreCase("Damaged")
                        ? new Color(185, 28, 28) : new Color(180, 83, 9);
            } else {
                text.setText(item.getConditionLabel());
                boolean missingParts = item.getConditionNote().toLowerCase().contains("missing part");
                dotColor = item.getCondition() == Item.Condition.GOOD
                        ? new Color(21, 128, 61)
                        : item.getCondition() == Item.Condition.DAMAGED || missingParts
                        ? new Color(185, 28, 28) : new Color(180, 83, 9);
            }
            setBackground(selected ? UiStyles.ROW_SELECTED : table.getBackground());
            text.setForeground(selected ? UiStyles.TEXT_PRIMARY : new Color(31, 41, 55));
            return this;
        }
    }

    private static final class ItemAvailabilityRenderer extends JPanel implements TableCellRenderer {
        private final List<Item> items;
        private final JLabel label = new JLabel();
        private final AvailabilityBar bar = new AvailabilityBar();

        private ItemAvailabilityRenderer(List<Item> items) {
            super();
            this.items = items;
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            setOpaque(true);
            label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            bar.setAlignmentX(Component.LEFT_ALIGNMENT);
            bar.setPreferredSize(new Dimension(120, 6));
            bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
            add(label);
            add(Box.createVerticalStrut(5));
            add(bar);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column
        ) {
            Item item = itemAt(table, row, items);
            if (item != null) {
                label.setText("<html><b>" + item.getAvailableQuantity() + "</b> of "
                        + item.getTotalQuantity() + " available</html>");
                label.setForeground(new Color(31, 41, 55));
                bar.setQuantities(item.getAvailableQuantity(), item.getTotalQuantity());
                this.setBackground(selected ? UiStyles.ROW_SELECTED : table.getBackground());
                return this;
            }
            label.setText("");
            return this;
        }

        private static final class AvailabilityBar extends JComponent {
            private int available;
            private int total;

            private AvailabilityBar() {
                setOpaque(false);
            }

            private void setQuantities(int available, int total) {
                this.available = available;
                this.total = total;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth();
                int height = 6;
                int y = Math.max(0, (getHeight() - height) / 2);
                g.setColor(new Color(229, 231, 235));
                g.fillRoundRect(0, y, width, height, height, height);
                Color fill = available == 0 ? new Color(185, 28, 28)
                        : available <= 2 ? new Color(180, 83, 9) : new Color(21, 128, 61);
                int filledWidth = total <= 0 ? 0 : (int) Math.round(width * available / (double) total);
                g.setColor(fill);
                g.fillRoundRect(0, y, filledWidth, height, height, height);
                g.dispose();
            }
        }
    }

    private static final class ItemStatusRenderer extends JLabel implements TableCellRenderer {
        private final List<Item> items;
        private Color pillBackground = new Color(220, 252, 231);

        private ItemStatusRenderer(List<Item> items) {
            this.items = items;
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column
        ) {
            Item item = itemAt(table, row, items);
            String status = value == null ? "" : value.toString();
            if (item != null && (item.getCondition() != Item.Condition.GOOD
                    || item.getAdminStatus() == Item.AdminStatus.UNDER_REPAIR)) {
                status = "Unavailable";
            } else if (item != null && item.getAvailableQuantity() == 0) {
                status = "Out of stock";
            } else if (item != null && item.getAvailableQuantity() <= 2) {
                status = "Low stock";
            } else {
                status = "Available";
            }
            setText(status);
            Color background = status.equals("Available") ? new Color(220, 252, 231)
                    : status.equals("Low stock") ? new Color(254, 243, 199)
                    : status.equals("Out of stock") ? new Color(254, 226, 226)
                    : new Color(243, 244, 246);
            Color foreground = status.equals("Available") ? new Color(22, 101, 52)
                    : status.equals("Low stock") ? new Color(146, 64, 14)
                    : status.equals("Out of stock") ? new Color(153, 27, 27)
                    : new Color(75, 85, 99);
            pillBackground = background;
            setBackground(selected ? UiStyles.ROW_SELECTED : table.getBackground());
            setForeground(foreground);
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            FontMetrics metrics = g.getFontMetrics(getFont());
            int width = Math.min(getWidth() - 8, metrics.stringWidth(getText()) + 20);
            int height = 24;
            int x = (getWidth() - width) / 2;
            int y = (getHeight() - height) / 2;
            g.setColor(pillBackground);
            g.fillRoundRect(x, y, width, height, height, height);
            g.dispose();
            super.paintComponent(graphics);
        }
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

        private final boolean itemTable;
        private final JPanel numberedNavigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        private final JButton itemPrevious = new JButton("Previous");
        private final JButton itemNext = new JButton("Next");
        private final List<JButton> itemPageButtons = new ArrayList<>();

        private TablePage(JTable table, JPanel emptyState, boolean itemTable) {
            this.table = table;
            this.emptyState = emptyState;
            this.itemTable = itemTable;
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
            numberedNavigation.setBackground(UiStyles.CARD_BG);
            recordCount.setFont(itemTable
                    ? new Font(Font.SANS_SERIF, Font.PLAIN, 13)
                    : UiStyles.FONT_SMALL);
            recordCount.setForeground(UiStyles.TEXT_MUTED);
            recordCount.setHorizontalAlignment(SwingConstants.LEFT);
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
            UiStyles.styleSecondaryButton(itemPrevious);
            UiStyles.styleSecondaryButton(itemNext);
            itemPrevious.setPreferredSize(new Dimension(86, 44));
            itemNext.setPreferredSize(new Dimension(70, 44));
            installPagerFocusRing(itemPrevious);
            installPagerFocusRing(itemNext);
            itemPrevious.addActionListener(event -> changePage(-1));
            itemNext.addActionListener(event -> changePage(1));
            numberedNavigation.add(itemPrevious);
            numberedNavigation.add(itemNext);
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
            recordCount.setText(itemTable
                    ? "Showing " + (rows.isEmpty() ? 0 : start + 1) + "\u2013" + end + " of " + rows.size() + " items"
                    : rows.size() + " records");
            pageLabel.setText((page + 1) + " / " + (maxPage() + 1));
            previous.setEnabled(page > 0);
            next.setEnabled(page < maxPage());
            if (itemTable) {
                itemPrevious.setEnabled(page > 0);
                itemNext.setEnabled(page < maxPage());
                if (itemPageButtons.size() != maxPage() + 1) {
                    numberedNavigation.removeAll();
                    itemPageButtons.clear();
                    numberedNavigation.add(itemPrevious);
                    for (int pageIndex = 0; pageIndex <= maxPage(); pageIndex++) {
                        JButton pageButton = new PageNumberButton(Integer.toString(pageIndex + 1));
                        pageButton.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
                        pageButton.setFocusPainted(false);
                        pageButton.setOpaque(false);
                        pageButton.setContentAreaFilled(false);
                        pageButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        pageButton.setPreferredSize(new Dimension(44, 44));
                        pageButton.addFocusListener(new java.awt.event.FocusAdapter() {
                            @Override
                            public void focusGained(java.awt.event.FocusEvent event) {
                                render();
                            }

                            @Override
                            public void focusLost(java.awt.event.FocusEvent event) {
                                render();
                            }
                        });
                        int targetPage = pageIndex;
                        pageButton.addActionListener(event -> {
                            page = targetPage;
                            render();
                        });
                        itemPageButtons.add(pageButton);
                        numberedNavigation.add(pageButton);
                    }
                    numberedNavigation.add(itemNext);
                }
                for (int pageIndex = 0; pageIndex < itemPageButtons.size(); pageIndex++) {
                    JButton pageButton = itemPageButtons.get(pageIndex);
                    boolean currentPage = pageIndex == page;
                    pageButton.setBackground(currentPage ? new Color(29, 78, 216) : Color.WHITE);
                    pageButton.setForeground(currentPage ? Color.WHITE : UiStyles.TEXT_PRIMARY);
                    javax.swing.border.Border pageBorder = BorderFactory.createCompoundBorder(
                            UiStyles.roundedOutlineBorder(currentPage
                                    ? new Color(29, 78, 216) : new Color(209, 213, 219), 8),
                            BorderFactory.createEmptyBorder(7, 12, 7, 12)
                    );
                    pageButton.setBorder(pageButton.hasFocus()
                            ? BorderFactory.createCompoundBorder(
                                    UiStyles.roundedOutlineBorder(new Color(29, 78, 216), 12), pageBorder)
                            : pageBorder);
                }
                navigation.setVisible(false);
                numberedNavigation.setVisible(true);
            } else {
                navigation.setVisible(maxPage() > 0);
                numberedNavigation.setVisible(false);
            }
            if (emptyState != null) {
                emptyState.setVisible(rows.isEmpty());
            }
            rowsPanel.revalidate();
            rowsPanel.repaint();
        }
    }

    private static void installPagerFocusRing(JButton button) {
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                button.setBorder(BorderFactory.createCompoundBorder(
                        UiStyles.roundedOutlineBorder(new Color(29, 78, 216), 8),
                        BorderFactory.createEmptyBorder(7, 12, 7, 12)
                ));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                button.setBorder(BorderFactory.createCompoundBorder(
                        UiStyles.roundedOutlineBorder(new Color(203, 213, 225), 8),
                        BorderFactory.createEmptyBorder(7, 12, 7, 12)
                ));
            }
        });
    }

    private static final class PageNumberButton extends JButton {
        private PageNumberButton(String text) {
            super(text);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int radius = Math.max(8, getHeight() / 2);
            g.setColor(getBackground());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.dispose();
            super.paintComponent(graphics);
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
