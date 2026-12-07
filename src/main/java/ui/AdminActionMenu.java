package ui;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntFunction;

final class AdminActionMenu {
    static final String OPEN_ACTION_ROW_PROPERTY = "adminActionMenu.openRow";

    private static final Color MENU_BORDER = new Color(209, 213, 219);
    private static final Color REMOVE_TEXT = new Color(185, 28, 28);
    private static final Color REMOVE_HOVER_BG = new Color(254, 242, 242);
    private static final int MENU_WIDTH = 210;

    private AdminActionMenu() {
    }

    static JPopupMenu createPopup() {
        JPopupMenu popup = new JPopupMenu();
        stylePopup(popup, MENU_WIDTH);
        return popup;
    }

    static JMenu createSubmenu(String title, Icon icon) {
        JMenu submenu = new StyledMenu(title, false);
        submenu.setIcon(icon);
        submenu.setIconTextGap(12);
        styleMenuItem(submenu, false);
        stylePopup(submenu.getPopupMenu(), 200);
        return submenu;
    }

    static JMenuItem createItem(String title, Icon icon) {
        return new StyledMenuItem(title, icon);
    }

    static Icon editIcon() {
        return new MenuIcon(IconKind.EDIT, false);
    }

    static Icon statusIcon() {
        return new MenuIcon(IconKind.STATUS, false);
    }

    static Icon trashIcon() {
        return new MenuIcon(IconKind.TRASH, true);
    }

    static JRadioButtonMenuItem createStatusItem(String title, boolean selected) {
        JRadioButtonMenuItem item = new StyledRadioMenuItem(title, selected);
        item.setIcon(selected ? new MenuIcon(IconKind.CHECK, false) : new MenuIcon(IconKind.SPACER, false));
        styleMenuItem(item, false);
        item.setPreferredSize(new Dimension(200, 44));
        return item;
    }

    static void addItem(JPopupMenu popup, JMenuItem item, boolean destructive) {
        styleMenuItem(item, destructive);
        item.setIconTextGap(12);
        item.setPreferredSize(new Dimension(MENU_WIDTH - 12, 44));
        popup.add(item);
    }

    static void addStatusItem(JMenu submenu, JMenuItem item) {
        styleMenuItem(item, false);
        item.setIconTextGap(12);
        item.setPreferredSize(new Dimension(200, 44));
        submenu.add(item);
    }

    static void addSeparator(JPopupMenu popup) {
        JSeparator separator = new JSeparator();
        separator.setForeground(new Color(229, 231, 235));
        separator.setPreferredSize(new Dimension(MENU_WIDTH - 24, 1));
        popup.add(separator);
    }

    private static void stylePopup(JPopupMenu popup, int width) {
        popup.setBackground(Color.WHITE);
        popup.setOpaque(false);
        popup.setBorder(new RoundedPopupBorder());
        popup.putClientProperty("adminActionMenu.width", width);
        popup.addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent event) {
                sizePopup(popup);
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent event) {
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent event) {
            }
        });
    }

    private static void sizePopup(JPopupMenu popup) {
        Object widthProperty = popup.getClientProperty("adminActionMenu.width");
        int width = widthProperty instanceof Integer value ? value : MENU_WIDTH;
        Dimension preferred = popup.getPreferredSize();
        popup.setPopupSize(width, Math.max(preferred.height, 12));
    }

    private static void styleMenuItem(JMenuItem item, boolean destructive) {
        item.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        item.setForeground(destructive ? REMOVE_TEXT : UiStyles.TEXT_PRIMARY);
        item.setBackground(Color.WHITE);
        item.setOpaque(false);
        item.setFocusPainted(false);
        item.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        item.setHorizontalAlignment(SwingConstants.LEFT);
        item.setRolloverEnabled(true);
        if (item.getIcon() == null) {
            IconKind kind = destructive ? IconKind.TRASH : IconKind.EDIT;
            item.setIcon(new MenuIcon(kind, destructive));
        }
        item.putClientProperty("adminActionMenu.destructive", destructive);
        item.addChangeListener(event -> {
            ButtonModel model = item.getModel();
            boolean highlighted = model.isArmed() || model.isSelected() || model.isRollover();
            if (highlighted) {
                item.setForeground(destructive ? REMOVE_TEXT : UiStyles.ACCENT_BLUE_HOVER);
            } else {
                item.setForeground(destructive ? REMOVE_TEXT : UiStyles.TEXT_PRIMARY);
            }
        });
    }

    static void showAligned(JPopupMenu popup, JTable table, Rectangle anchor, int viewRow) {
        sizePopup(popup);
        Dimension size = popup.getPreferredSize();
        Point belowRight = new Point(anchor.x + anchor.width, anchor.y + anchor.height);
        SwingUtilities.convertPointToScreen(belowRight, table);
        Rectangle screen = table.getGraphicsConfiguration().getBounds();
        int x = belowRight.x - size.width;
        int y = belowRight.y;
        if (y + size.height > screen.y + screen.height) {
            y = belowRight.y - anchor.height - size.height;
        }
        x = Math.max(screen.x, Math.min(x, screen.x + screen.width - size.width));
        y = Math.max(screen.y, Math.min(y, screen.y + screen.height - size.height));
        Point location = new Point(x, y);
        SwingUtilities.convertPointFromScreen(location, table);

        table.putClientProperty(OPEN_ACTION_ROW_PROPERTY, viewRow);
        table.repaint();
        popup.addPopupMenuListener(new PopupMenuListener() {
            private void clearOpenState() {
                Object activeRow = table.getClientProperty(OPEN_ACTION_ROW_PROPERTY);
                if (activeRow instanceof Integer openRow && openRow == viewRow) {
                    table.putClientProperty(OPEN_ACTION_ROW_PROPERTY, null);
                    table.repaint();
                }
            }

            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent event) {
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent event) {
                clearOpenState();
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent event) {
                clearOpenState();
            }
        });
        popup.show(table, location.x, location.y);
    }

    static boolean isRowOpen(JTable table, int viewRow) {
        Object openRow = table.getClientProperty(OPEN_ACTION_ROW_PROPERTY);
        return openRow instanceof Integer row && row == viewRow;
    }

    static Icon actionButtonIcon(boolean highlighted) {
        return new MenuIcon(IconKind.MENU, highlighted);
    }

    private static final class StyledMenu extends JMenu {
        private StyledMenu(String text, boolean destructive) {
            super(text);
            putClientProperty("adminActionMenu.destructive", destructive);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintHighlight(graphics, this);
            super.paintComponent(graphics);
        }
    }

    private static final class StyledMenuItem extends JMenuItem {
        private StyledMenuItem(String text, Icon icon) {
            super(text, icon);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintHighlight(graphics, this);
            super.paintComponent(graphics);
        }
    }

    private static final class StyledRadioMenuItem extends JRadioButtonMenuItem {
        private StyledRadioMenuItem(String text, boolean selected) {
            super(text, selected);
            setSelected(selected);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintHighlight(graphics, this);
            super.paintComponent(graphics);
        }
    }

    private static void paintHighlight(Graphics graphics, JMenuItem item) {
        ButtonModel model = item.getModel();
        if (!model.isArmed() && !model.isSelected() && !model.isRollover()) {
            return;
        }
        boolean destructive = Boolean.TRUE.equals(item.getClientProperty("adminActionMenu.destructive"));
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(destructive ? REMOVE_HOVER_BG : new Color(239, 246, 255));
        g2.fill(new RoundRectangle2D.Float(4, 2, item.getWidth() - 8, item.getHeight() - 4, 8, 8));
        g2.dispose();
    }

    private static final class RoundedPopupBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int layer = 4; layer > 0; layer--) {
                g2.setColor(new Color(15, 23, 42, 8 + (4 - layer) * 3));
                g2.draw(new RoundRectangle2D.Float(
                        x + layer,
                        y + layer,
                        width - layer * 2 - 1,
                        height - layer * 2 - 1,
                        12,
                        12
                ));
            }
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(x + 4, y + 4, width - 9, height - 9, 12, 12));
            g2.setColor(MENU_BORDER);
            g2.draw(new RoundRectangle2D.Float(x + 4.5f, y + 4.5f, width - 10, height - 10, 12, 12));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(6, 6, 6, 6);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(6, 6, 6, 6);
            return insets;
        }
    }

    private enum IconKind {
        MENU,
        EDIT,
        STATUS,
        TRASH,
        CHECK,
        SPACER
    }

    private static final class MenuIcon implements Icon {
        private final IconKind kind;
        private final boolean destructive;

        private MenuIcon(IconKind kind, boolean destructive) {
            this.kind = kind;
            this.destructive = destructive;
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            if (kind == IconKind.SPACER) {
                return;
            }
            boolean highlighted = component instanceof AbstractButton button
                    && (button.getModel().isArmed() || button.getModel().isSelected() || button.getModel().isRollover());
            Color color = kind == IconKind.CHECK ? new Color(22, 163, 74)
                    : destructive ? REMOVE_TEXT
                    : highlighted ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.TEXT_SECONDARY;
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (kind) {
                case MENU -> {
                    g2.drawLine(x + 4, y + 5, x + 14, y + 5);
                    g2.drawLine(x + 4, y + 9, x + 14, y + 9);
                    g2.drawLine(x + 4, y + 13, x + 14, y + 13);
                }
                case EDIT -> {
                    g2.drawLine(x + 5, y + 13, x + 13, y + 5);
                    g2.drawLine(x + 4, y + 14, x + 7, y + 14);
                    g2.drawLine(x + 12, y + 4, x + 14, y + 6);
                    g2.drawLine(x + 4, y + 14, x + 5, y + 11);
                    g2.drawRect(x + 3, y + 3, 11, 11);
                }
                case STATUS -> {
                    g2.drawRoundRect(x + 3, y + 3, 12, 12, 3, 3);
                    g2.drawLine(x + 6, y + 6, x + 12, y + 6);
                    g2.drawLine(x + 6, y + 9, x + 12, y + 9);
                    g2.drawLine(x + 6, y + 12, x + 10, y + 12);
                }
                case TRASH -> {
                    g2.drawLine(x + 4, y + 5, x + 14, y + 5);
                    g2.drawLine(x + 7, y + 3, x + 11, y + 3);
                    g2.drawRoundRect(x + 5, y + 6, 8, 9, 1, 1);
                    g2.drawLine(x + 8, y + 8, x + 8, y + 13);
                    g2.drawLine(x + 10, y + 8, x + 10, y + 13);
                }
                case CHECK -> {
                    g2.drawLine(x + 4, y + 9, x + 8, y + 13);
                    g2.drawLine(x + 8, y + 13, x + 15, y + 5);
                }
                case SPACER -> {
                }
            }
            g2.dispose();
        }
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
                showForRow(table, viewRow, clickedViewColumn, actionModelColumn, menuFactory);
            }
        });
        String showAction = "show-row-actions";
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke("SPACE"), showAction);
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke("ENTER"), showAction);
        table.getActionMap().put(showAction, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                int viewRow = table.getSelectedRow();
                if (viewRow >= 0) {
                    showForRow(table, viewRow, viewColumn, actionModelColumn, menuFactory);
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

    private static void showForRow(
            JTable table,
            int viewRow,
            int viewColumn,
            int modelColumn,
            IntFunction<JPopupMenu> menuFactory
    ) {
        table.setRowSelectionInterval(viewRow, viewRow);
        int modelRow = table.convertRowIndexToModel(viewRow);
        JPopupMenu menu = menuFactory.apply(modelRow);
        if (menu != null) {
            Rectangle cell = table.getCellRect(viewRow, viewColumn, true);
            showAligned(menu, table, cell, viewRow);
        }
    }

    private static final class ActionButtonRenderer extends JButton implements TableCellRenderer {
        private ActionButtonRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setFocusPainted(false);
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
            setPreferredSize(Boolean.TRUE.equals(table.getClientProperty("adminItemsTable"))
                    ? new Dimension(44, 44) : null);
            Object itemName = table.getColumnCount() > 1 ? table.getValueAt(row, 1) : null;
            String accessibleName = "Actions for " + (itemName == null ? "item" : itemName.toString());
            setToolTipText(accessibleName);
            getAccessibleContext().setAccessibleName(accessibleName);
            Point pointer = table.getMousePosition();
            boolean hovered = pointer != null
                    && table.rowAtPoint(pointer) == row
                    && table.columnAtPoint(pointer) == column;
            boolean open = isRowOpen(table, row);
            boolean itemTable = Boolean.TRUE.equals(table.getClientProperty("adminItemsTable"));
            boolean itemRowHovered = pointer != null && table.rowAtPoint(pointer) == row;
            setBackground(itemTable
                    ? isSelected ? UiStyles.ROW_SELECTED
                    : itemRowHovered ? new Color(249, 250, 251) : UiStyles.CARD_BG
                    : open || hovered ? new Color(239, 246, 255)
                    : isSelected ? UiStyles.ROW_SELECTED : UiStyles.CARD_BG);
            setForeground(open || hovered ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.TEXT_PRIMARY);
            setIcon(actionButtonIcon(open || hovered));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(
                            open ? UiStyles.CHIP_BORDER : hovered ? UiStyles.ACCENT_BLUE : UiStyles.BORDER_SUBTLE,
                            1,
                            true
                    ),
                    BorderFactory.createEmptyBorder(1, 4, 1, 4)
            ));
            return this;
        }
    }
}
