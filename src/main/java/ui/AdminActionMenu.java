package ui;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntFunction;

final class AdminActionMenu {
    private AdminActionMenu() {
    }

    static void install(JTable table, IntFunction<JPopupMenu> menuFactory) {
        int modelColumn = -1;
        for (int column = 0; column < table.getModel().getColumnCount(); column++) {
            if ("Actions".equals(table.getModel().getColumnName(column))) {
                modelColumn = column;
                break;
            }
        }
        if (modelColumn < 0) {
            throw new IllegalArgumentException("The table must contain an Actions column.");
        }
        final int actionModelColumn = modelColumn;
        int viewColumn = table.convertColumnIndexToView(actionModelColumn);
        if (viewColumn < 0) {
            throw new IllegalStateException("The Actions column is not visible.");
        }
        table.getColumnModel().getColumn(viewColumn).setCellRenderer(new ActionButtonRenderer());
        table.setCursor(Cursor.getDefaultCursor());

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event)) {
                    return;
                }
                int viewRow = table.rowAtPoint(event.getPoint());
                int clickedViewColumn = table.columnAtPoint(event.getPoint());
                if (viewRow < 0 || clickedViewColumn != table.convertColumnIndexToView(actionModelColumn)) {
                    return;
                }
                table.setRowSelectionInterval(viewRow, viewRow);
                int modelRow = table.convertRowIndexToModel(viewRow);
                JPopupMenu menu = menuFactory.apply(modelRow);
                if (menu != null) {
                    Rectangle cell = table.getCellRect(viewRow, clickedViewColumn, true);
                    menu.show(table, cell.x + cell.width - 6, cell.y + cell.height);
                }
            }
        });
        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                int column = table.columnAtPoint(event.getPoint());
                boolean actionCell = row >= 0 && column == table.convertColumnIndexToView(actionModelColumn);
                table.setCursor(Cursor.getPredefinedCursor(actionCell ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                table.repaint();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                table.setCursor(Cursor.getDefaultCursor());
            }
        });
    }

    private static final class ActionButtonRenderer extends JButton implements TableCellRenderer {
        private ActionButtonRenderer() {
            setText("☰");
            setFont(new Font("SansSerif", Font.BOLD, 17));
            setToolTipText("Row actions");
            setHorizontalAlignment(SwingConstants.CENTER);
            setFocusPainted(false);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                    BorderFactory.createEmptyBorder(1, 4, 1, 4)
            ));
            setOpaque(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column
        ) {
            Point pointer = table.getMousePosition();
            boolean hovered = pointer != null
                    && table.rowAtPoint(pointer) == row
                    && table.columnAtPoint(pointer) == column;
            setBackground(hovered ? UiStyles.CHIP_BG : isSelected ? UiStyles.ROW_SELECTED : UiStyles.CARD_BG);
            setForeground(UiStyles.TEXT_PRIMARY);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(
                            hovered ? UiStyles.ACCENT_BLUE : UiStyles.BORDER_SUBTLE,
                            1,
                            true
                    ),
                    BorderFactory.createEmptyBorder(1, 4, 1, 4)
            ));
            return this;
        }
    }
}
