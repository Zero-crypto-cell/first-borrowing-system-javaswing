package ui;

import model.BorrowRequest;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

final class AdminReturnedRecordsPanel extends JPanel {
    private static final DateTimeFormatter RETURNED_AT_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a").withZone(ZoneId.systemDefault());
    private final BorrowingSystem system;
    private final JTable table;

    AdminReturnedRecordsPanel(BorrowingSystem system) {
        super(new BorderLayout());
        this.system = system;
        table = AdminTableSupport.makeStyledTable(
                new String[]{"Req #", "Item", "Qty", "Borrower", "Room / Lab", "Returned", "Condition", "Note"},
                false,
                null,
                null
        );
        int conditionColumn = table.getColumnModel().getColumnIndex("Condition");
        table.getColumnModel().getColumn(conditionColumn).setCellRenderer(new ConditionBadgeRenderer());
        add(AdminTableSupport.tablePanel(table, null, null), BorderLayout.CENTER);
        refresh();
    }

    void refresh() {
        List<Object[]> rows = new ArrayList<>();
        for (BorrowRequest request : system.getReturnedRecords()) {
            String returnedAt = request.getReturnTimestamp() == null
                    ? (request.getReturnDate() == null ? "-" : request.getReturnDate().toString())
                    : RETURNED_AT_FORMAT.format(Instant.parse(request.getReturnTimestamp()));
            rows.add(new Object[]{
                    request.getId(),
                    request.getItem().getName(),
                    request.getQuantity(),
                    request.getBorrower().getFullName(),
                    request.getRoomLabDisplay(),
                    returnedAt,
                    request.getReturnConditionLabel(),
                    request.getReturnNoteDisplay()
            });
        }
        AdminTableSupport.fill(table, rows);
    }

    private static final class ConditionBadgeRenderer extends DefaultTableCellRenderer {
        private ConditionBadgeRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column
        ) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            String condition = value == null ? "-" : value.toString();
            setText(condition);
            setFont(UiStyles.FONT_SMALL.deriveFont(Font.BOLD));
            if (selected) {
                setBackground(UiStyles.ROW_SELECTED);
                setForeground(UiStyles.TEXT_PRIMARY);
            } else if ("Good".equals(condition)) {
                setBackground(UiStyles.STATUS_APPROVED_BG);
                setForeground(UiStyles.SUCCESS_FG);
            } else if ("Damaged".equals(condition) || "Missing parts".equals(condition)) {
                setBackground(UiStyles.ERROR_BG);
                setForeground(UiStyles.ERROR_FG);
            } else {
                setBackground(UiStyles.ROW_ALT);
                setForeground(UiStyles.TEXT_SECONDARY);
            }
            return this;
        }
    }
}
