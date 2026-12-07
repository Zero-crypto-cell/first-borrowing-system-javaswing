package ui;

import model.BorrowRequest;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

final class BorrowedRecordsPanel extends JPanel {
    private static final String[] COLUMNS = {
            "Req #", "Item", "Qty", "Borrower", "Room", "Borrowed", "Return by", "Status", "Actions"
    };
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 8;
        }
    };
    private final JTable table = new JTable(model) {
        @Override
        public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
            Component component = super.prepareRenderer(renderer, row, column);
            if (row >= 0 && row < getRowCount()
                    && !(renderer instanceof RowRenderer)
                    && !(renderer instanceof ActionsRenderer)) {
                int modelRow = convertRowIndexToModel(row);
                int id = ((Number) getModel().getValueAt(modelRow, 0)).intValue();
                BorrowRequest request = find(id).orElse(null);
                component.setBackground(isRowSelected(row) ? UiStyles.ROW_SELECTED : rowBackground(request));
                component.setForeground(UiStyles.TEXT_PRIMARY);
            }
            return component;
        }
    };
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = new JTextField(18);
    private final JLabel recordCount = new JLabel("0 records");
    private final JLabel pageCount = new JLabel("1 / 1");
    private final JButton previous = new JButton("‹");
    private final JButton next = new JButton("›");
    private final List<BorrowRequest> requests = new ArrayList<>();
    private final List<BorrowRequest> filtered = new ArrayList<>();
    private final JPanel tableArea = new JPanel(new BorderLayout());
    private final IntConsumer onReturn;
    private final IntConsumer onExtend;
    private final Runnable onExport;
    private final Runnable onBackup;
    private String dueFilter = "All";
    private int pageSize = 5;
    private int page;

    BorrowedRecordsPanel(IntConsumer onReturn, IntConsumer onExtend, Runnable onExport, Runnable onBackup) {
        super(new BorderLayout(0, 8));
        this.onReturn = onReturn;
        this.onExtend = onExtend;
        this.onExport = onExport;
        this.onBackup = onBackup;
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, new Color(229, 231, 235), 12),
                BorderFactory.createEmptyBorder(
                        UiStyles.SPACE_12, UiStyles.PAGE_PADDING,
                        UiStyles.SPACE_12, UiStyles.PAGE_PADDING
                )
        ));
        add(buildToolbar(), BorderLayout.NORTH);
        configureTable();
        tableArea.setBackground(Color.WHITE);
        tableArea.add(table.getTableHeader(), BorderLayout.NORTH);
        tableArea.add(table, BorderLayout.CENTER);
        tableArea.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                updatePageSize();
                updateColumnWidths();
            }
        });
        add(tableArea, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        applyFilters();
    }

    void setRequests(List<BorrowRequest> activeRequests) {
        requests.clear();
        requests.addAll(activeRequests);
        page = 0;
        applyFilters();
    }

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setBackground(Color.WHITE);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        controls.setBackground(Color.WHITE);
        UiStyles.styleInput(search);
        search.setToolTipText("Search by item, borrower, or room");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyFilters();
            }
        });
        controls.add(search);
        ButtonGroup filters = new ButtonGroup();
        for (String value : List.of("All", "Due today", "Overdue")) {
            JToggleButton button = new JToggleButton(value);
            button.setSelected("All".equals(value));
            UiStyles.styleChipButton(button);
            button.addActionListener(event -> {
                dueFilter = value;
                page = 0;
                applyFilters();
            });
            filters.add(button);
            controls.add(button);
        }
        JPanel fileActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        fileActions.setBackground(Color.WHITE);
        JButton export = new JButton("Export CSV");
        JButton backup = new JButton("Backup");
        UiStyles.styleSecondaryButton(export);
        UiStyles.styleSecondaryButton(backup);
        export.setPreferredSize(new Dimension(112, 44));
        backup.setPreferredSize(new Dimension(92, 44));
        export.addActionListener(event -> onExport.run());
        backup.addActionListener(event -> onBackup.run());
        fileActions.add(export);
        fileActions.add(backup);
        toolbar.add(controls, BorderLayout.WEST);
        toolbar.add(fileActions, BorderLayout.EAST);
        return toolbar;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        recordCount.setFont(UiStyles.FONT_SMALL);
        recordCount.setForeground(UiStyles.TEXT_MUTED);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        navigation.setBackground(Color.WHITE);
        UiStyles.styleSecondaryButton(previous);
        UiStyles.styleSecondaryButton(next);
        previous.setPreferredSize(new Dimension(38, 34));
        next.setPreferredSize(new Dimension(38, 34));
        pageCount.setFont(UiStyles.FONT_SMALL);
        pageCount.setForeground(UiStyles.TEXT_SECONDARY);
        previous.addActionListener(event -> movePage(-1));
        next.addActionListener(event -> movePage(1));
        navigation.add(previous);
        navigation.add(pageCount);
        navigation.add(next);
        footer.add(recordCount, BorderLayout.WEST);
        footer.add(navigation, BorderLayout.CENTER);
        return footer;
    }

    private void configureTable() {
        table.setRowSorter(sorter);
        sorter.setSortsOnUpdates(true);
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(RowFilter.Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                int id = ((Number) entry.getValue(0)).intValue();
                return find(id).map(BorrowedRecordsPanel.this::matches).orElse(false);
            }
        });
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        table.setRowHeight(56);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(229, 231, 235));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        table.getTableHeader().setBackground(new Color(249, 250, 251));
        table.getTableHeader().setForeground(UiStyles.TEXT_SECONDARY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 44));
        table.getTableHeader().setDefaultRenderer((header, value, selected, focused, row, column) -> {
            JLabel label = new JLabel(String.valueOf(value).toUpperCase(Locale.ROOT));
            label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            label.setForeground(UiStyles.TEXT_SECONDARY);
            label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 4));
            label.setOpaque(true);
            label.setBackground(new Color(249, 250, 251));
            return label;
        });
        int[] minimumWidths = {56, 130, 48, 110, 75, 80, 120, 105, 154};
        for (int column = 0; column < minimumWidths.length; column++) {
            table.getColumnModel().getColumn(column).setMinWidth(minimumWidths[column]);
        }
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            {
                setHorizontalAlignment(SwingConstants.CENTER);
            }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new DueDateRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(new ActionsRenderer());
        table.getColumnModel().getColumn(8).setCellEditor(new ActionsEditor());
    }

    private void updateColumnWidths() {
        int availableWidth = tableArea.getWidth();
        if (availableWidth <= 0) {
            return;
        }

        int[] minimumWidths = {56, 130, 48, 110, 75, 80, 120, 105, 154};
        double[] weights = {1, 4, 0.7, 3, 2, 2, 3.2, 2.1, 2.5};
        int minimumTotal = 0;
        for (int width : minimumWidths) {
            minimumTotal += width;
        }

        int[] widths = new int[minimumWidths.length];
        if (availableWidth < minimumTotal) {
            double scale = availableWidth / (double) minimumTotal;
            int allocated = 0;
            for (int i = 0; i < widths.length; i++) {
                widths[i] = Math.max(1, (int) Math.floor(minimumWidths[i] * scale));
                allocated += widths[i];
            }
            widths[widths.length - 1] += availableWidth - allocated;
        } else {
            int extraWidth = availableWidth - minimumTotal;
            double totalWeight = 0;
            for (double weight : weights) {
                totalWeight += weight;
            }
            int allocated = 0;
            for (int i = 0; i < widths.length; i++) {
                int extra = (int) Math.floor(extraWidth * weights[i] / totalWeight);
                widths[i] = minimumWidths[i] + extra;
                allocated += extra;
            }
            widths[widths.length - 1] += extraWidth - allocated;
        }

        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
            table.getColumnModel().getColumn(column).setWidth(widths[column]);
        }
    }

    private void applyFilters() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        filtered.clear();
        for (BorrowRequest request : requests) {
            if (matches(request, query)) {
                filtered.add(request);
            }
        }
        page = Math.min(page, maxPage());
        renderPage();
    }

    private boolean matches(BorrowRequest request) {
        return matches(request, search.getText().trim().toLowerCase(Locale.ROOT));
    }

    private boolean matches(BorrowRequest request, String query) {
        if ("Due today".equals(dueFilter) && !request.isDueToday()) {
            return false;
        }
        if ("Overdue".equals(dueFilter) && !request.isOverdue()) {
            return false;
        }
        return query.isEmpty()
                || request.getItem().getName().toLowerCase(Locale.ROOT).contains(query)
                || request.getBorrower().getFullName().toLowerCase(Locale.ROOT).contains(query)
                || request.getRoomLabDisplay().toLowerCase(Locale.ROOT).contains(query);
    }

    private void renderPage() {
        model.setRowCount(0);
        int start = page * pageSize;
        int end = Math.min(start + pageSize, filtered.size());
        for (int index = start; index < end; index++) {
            BorrowRequest request = filtered.get(index);
            model.addRow(new Object[]{
                    request.getId(),
                    request.getItem().getName(),
                    request.getQuantity(),
                    request.getBorrower().getFullName(),
                    request.getRoomLabDisplay(),
                    request.getBorrowDate() == null ? "" : request.getBorrowDate().format(DateTimeFormatter.ofPattern("MMM d")),
                    request.getDueDate(),
                    request.getStatus(),
                    request.getId()
            });
        }
        recordCount.setText(filtered.size() + " records");
        pageCount.setText((page + 1) + " / " + (maxPage() + 1));
        previous.setEnabled(page > 0);
        next.setEnabled(page < maxPage());
        boolean hasPages = maxPage() > 0;
        previous.setVisible(hasPages);
        next.setVisible(hasPages);
        pageCount.setVisible(hasPages);
        tableArea.revalidate();
        tableArea.repaint();
    }

    private void updatePageSize() {
        int height = tableArea.getHeight() - table.getTableHeader().getHeight();
        if (height <= 0) {
            return;
        }
        int availableRows = Math.max(1, height / table.getRowHeight());
        if (availableRows != pageSize) {
            int firstRow = page * pageSize;
            pageSize = availableRows;
            page = Math.min(firstRow / pageSize, maxPage());
            renderPage();
        }
    }

    private void movePage(int delta) {
        int destination = Math.max(0, Math.min(maxPage(), page + delta));
        if (destination != page) {
            page = destination;
            renderPage();
        }
    }

    private int maxPage() {
        return Math.max(0, (filtered.size() - 1) / pageSize);
    }

    private int requestIdAt(int viewRow) {
        int modelRow = table.convertRowIndexToModel(viewRow);
        return ((Number) model.getValueAt(modelRow, 0)).intValue();
    }

    private java.util.Optional<BorrowRequest> find(int id) {
        return requests.stream().filter(request -> request.getId() == id).findFirst();
    }

    private abstract class RowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column
        ) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            int id = ((Number) source.getValueAt(row, 0)).intValue();
            BorrowRequest request = find(id).orElse(null);
            setOpaque(true);
            setVerticalAlignment(SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            setBackground(selected ? UiStyles.ROW_SELECTED : rowBackground(request));
            setForeground(UiStyles.TEXT_PRIMARY);
            return this;
        }
    }

    private class DueDateRenderer extends RowRenderer {
        private DueDateRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column
        ) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            if (value instanceof LocalDate dueDate) {
                long offset = ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
                String relative = offset < 0
                        ? Math.abs(offset) + (offset == -1 ? " day overdue" : " days overdue")
                        : offset == 0 ? "Due today" : offset + (offset == 1 ? " day" : " days");
                label.setText(dueDate.format(DateTimeFormatter.ofPattern("MMM d")) + " · " + relative);
                label.setForeground(offset < 0 ? UiStyles.ERROR_FG
                        : offset == 0 ? UiStyles.WARN_FG : UiStyles.TEXT_SECONDARY);
            } else {
                label.setText("Not set");
                label.setForeground(UiStyles.TEXT_MUTED);
            }
            return label;
        }
    }

    private final class StatusRenderer extends RowRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column
        ) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            label.setText("APPROVED");
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setForeground(UiStyles.SUCCESS_FG);
            label.setBackground(UiStyles.STATUS_APPROVED_BG);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiStyles.STATUS_APPROVED_BORDER, 1, true),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)
            ));
            return label;
        }
    }

    private final class ActionsRenderer extends JPanel implements TableCellRenderer {
        private ActionsRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, 4, 6));
            setOpaque(true);
            add(makeActionButton("Return", true));
            add(makeActionButton("Extend", false));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column
        ) {
            int id = ((Number) source.getValueAt(row, 0)).intValue();
            setBackground(selected ? UiStyles.ROW_SELECTED : find(id).map(BorrowedRecordsPanel::rowBackground).orElse(Color.WHITE));
            return this;
        }
    }

    private final class ActionsEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
        private final JButton returnButton = makeActionButton("Return", true);
        private final JButton extendButton = makeActionButton("Extend", false);
        private int requestId;

        private ActionsEditor() {
            actions.setOpaque(true);
            actions.add(returnButton);
            actions.add(extendButton);
            returnButton.addActionListener(event -> {
                int id = requestId;
                fireEditingStopped();
                onReturn.accept(id);
            });
            extendButton.addActionListener(event -> {
                int id = requestId;
                fireEditingStopped();
                onExtend.accept(id);
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable source, Object value, boolean selected, int row, int column
        ) {
            requestId = requestIdAt(row);
            actions.setBackground(selected ? UiStyles.ROW_SELECTED : Color.WHITE);
            return actions;
        }

        @Override
        public Object getCellEditorValue() {
            return requestId;
        }
    }

    private JButton makeActionButton(String text, boolean primary) {
        JButton button = new JButton(text);
        if (primary) {
            UiStyles.stylePrimaryButton(button);
        } else {
            UiStyles.styleSecondaryButton(button);
        }
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        button.setPreferredSize(new Dimension(70, 44));
        button.setMargin(new Insets(3, 5, 3, 5));
        return button;
    }

    private static Color rowBackground(BorrowRequest request) {
        if (request == null) {
            return Color.WHITE;
        }
        if (request.isOverdue()) {
            return new Color(254, 242, 242);
        }
        return request.isDueToday() ? new Color(255, 251, 235) : Color.WHITE;
    }
}
