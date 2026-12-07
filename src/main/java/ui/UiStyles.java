package ui;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

public final class UiStyles {
    public static final int SPACE_4 = 4;
    public static final int SPACE_8 = 8;
    public static final int SPACE_12 = 12;
    public static final int PAGE_PADDING = 16;
    public static final int CARD_PADDING = 20;
    public static final int DIALOG_PADDING = 24;

    public static final Color APP_BG = new Color(241, 245, 249);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color HEADER_NAVY = new Color(15, 23, 42);
    public static final Color SUBHEADER_SLATE = new Color(51, 65, 85);
    public static final Color ROW_ALT = new Color(248, 250, 252);
    public static final Color ROW_SELECTED = new Color(219, 234, 254);
    public static final Color TABLE_HEADER_BG = new Color(241, 245, 249);
    public static final Color BORDER_SUBTLE = new Color(203, 213, 225);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Color ACCENT_BLUE = new Color(37, 99, 235);
    public static final Color ACCENT_BLUE_HOVER = new Color(29, 78, 216);
    public static final Color CHIP_BG = new Color(239, 246, 255);
    public static final Color CHIP_BORDER = new Color(147, 197, 253);

    public static final Color SUCCESS_BG = new Color(220, 252, 231);
    public static final Color SUCCESS_FG = new Color(22, 101, 52);
    public static final Color WARN_BG = new Color(254, 249, 195);
    public static final Color WARN_FG = new Color(133, 77, 14);
    public static final Color ERROR_BG = new Color(254, 226, 226);
    public static final Color ERROR_FG = new Color(153, 27, 27);
    public static final Color STATUS_PENDING_BG = new Color(250, 243, 234);
    public static final Color STATUS_PENDING_BORDER = new Color(242, 194, 126);
    public static final Color STATUS_PENDING_ICON = new Color(146, 86, 13);
    public static final Color STATUS_APPROVED_BG = new Color(234, 247, 238);
    public static final Color STATUS_APPROVED_BORDER = new Color(140, 211, 167);
    public static final Color STATUS_APPROVED_ICON = new Color(22, 163, 74);
    public static final Color STATUS_REJECTED_BG = new Color(253, 238, 238);
    public static final Color STATUS_REJECTED_BORDER = new Color(242, 155, 155);
    public static final Color STATUS_REJECTED_ICON = new Color(220, 38, 38);
    public static final Color STEP_UPCOMING_BG = new Color(226, 232, 240);
    public static final Color ITEM_GRID_BG = new Color(243, 246, 251);

    public static final Font FONT_BANNER_TITLE = new Font("SansSerif", Font.BOLD, 18);
    public static final Font FONT_BANNER_SUB = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_LABEL = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_TABLE = new Font("SansSerif", Font.PLAIN, 12);

    private UiStyles() {
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        );
    }

    public static Border roundedStatusCardBorder(Color fill, Color outline) {
        return roundedCardBorder(fill, outline, 18);
    }

    public static Border roundedCardBorder(Color fill, Color outline, int radius) {
        return new AbstractBorder() {
            @Override
            public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                RoundRectangle2D shape = new RoundRectangle2D.Float(
                        x + 0.6f,
                        y + 0.6f,
                        Math.max(0, width - 1.2f),
                        Math.max(0, height - 1.2f),
                        radius,
                        radius
                );
                g2.setColor(fill);
                g2.fill(shape);
                g2.setColor(outline);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
                g2.dispose();
            }

            @Override
            public Insets getBorderInsets(Component component) {
                return new Insets(1, 1, 1, 1);
            }

            @Override
            public Insets getBorderInsets(Component component, Insets insets) {
                insets.set(1, 1, 1, 1);
                return insets;
            }
        };
    }

    public static Border roundedOutlineBorder(Color outline, int radius) {
        return new AbstractBorder() {
            @Override
            public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setColor(outline);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(
                        x + 0.6f,
                        y + 0.6f,
                        Math.max(0, width - 1.2f),
                        Math.max(0, height - 1.2f),
                        radius,
                        radius
                ));
                g2.dispose();
            }

            @Override
            public Insets getBorderInsets(Component component) {
                return new Insets(1, 1, 1, 1);
            }

            @Override
            public Insets getBorderInsets(Component component, Insets insets) {
                insets.set(1, 1, 1, 1);
                return insets;
            }
        };
    }

    public static Border titledCardBorder(String title) {
        Border line = BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true);
        Border titled = BorderFactory.createTitledBorder(
                line,
                title,
                TitledBorder.LEFT,
                TitledBorder.TOP,
                FONT_BOLD,
                TEXT_PRIMARY
        );
        return BorderFactory.createCompoundBorder(titled, BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static void styleInput(JTextField field) {
        field.setFont(FONT_LABEL);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(CARD_BG);
        field.setCaretColor(ACCENT_BLUE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));
    }

    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(FONT_LABEL);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBackground(CARD_BG);
    }

    public static void stylePrimaryButton(JButton button) {
        button.setFont(FONT_BOLD);
        button.setBackground(ACCENT_BLUE);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT_BLUE_HOVER, 1, true),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)
        ));
        enableButtonHover(button, ACCENT_BLUE, ACCENT_BLUE_HOVER);
    }

    public static void styleSecondaryButton(JButton button) {
        button.setFont(FONT_BOLD);
        button.setBackground(CARD_BG);
        button.setForeground(TEXT_PRIMARY);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
        enableButtonHover(button, CARD_BG, CHIP_BG);
    }

    public static void styleChipButton(AbstractButton button) {
        button.setFont(FONT_SMALL);
        button.setBackground(button.isSelected() ? CHIP_BG : CARD_BG);
        button.setForeground(button.isSelected() ? ACCENT_BLUE_HOVER : TEXT_SECONDARY);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CHIP_BORDER, 1, true),
                BorderFactory.createEmptyBorder(4, 9, 4, 9)
        ));
        button.setRolloverEnabled(true);
        button.getModel().addChangeListener(e -> {
            button.setBackground(button.getModel().isRollover()
                    ? ROW_SELECTED
                    : button.isSelected() ? CHIP_BG : CARD_BG);
            button.setForeground(button.isSelected() ? ACCENT_BLUE_HOVER : TEXT_SECONDARY);
        });
    }

    private static void enableButtonHover(AbstractButton button, Color normal, Color hover) {
        button.setRolloverEnabled(true);
        button.getModel().addChangeListener(e -> button.setBackground(
                button.isEnabled() && button.getModel().isRollover() ? hover : normal
        ));
    }

    public static JTable createItemsTable() {
        int[] hoveredRow = {-1};
        String[] cols = {"ID", "Item Name", "Category", "Available", "Total", "Status"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component comp = super.prepareRenderer(renderer, row, column);
                boolean selected = isRowSelected(row);
                if (!selected) {
                    comp.setBackground(row == hoveredRow[0]
                            ? CHIP_BG
                            : row % 2 == 0 ? CARD_BG : ROW_ALT);
                    comp.setForeground(TEXT_PRIMARY);
                } else {
                    comp.setBackground(ROW_SELECTED);
                    comp.setForeground(TEXT_PRIMARY);
                }

                if (column == 5 && !selected) {
                    String val = String.valueOf(getValueAt(row, column));
                    comp.setForeground("AVAILABLE".equalsIgnoreCase(val) ? SUCCESS_FG : ERROR_FG);
                }
                return comp;
            }
        };

        configureTable(table, 32);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        DefaultTableCellRenderer leftRenderer = new DefaultTableCellRenderer();
        leftRenderer.setHorizontalAlignment(SwingConstants.LEFT);

        TableColumnModel cm = table.getColumnModel();
        cm.getColumn(0).setPreferredWidth(45);
        cm.getColumn(0).setMaxWidth(55);
        cm.getColumn(0).setCellRenderer(centerRenderer);

        cm.getColumn(1).setPreferredWidth(185);
        cm.getColumn(1).setCellRenderer(leftRenderer);

        cm.getColumn(2).setPreferredWidth(135);
        cm.getColumn(2).setCellRenderer(leftRenderer);

        cm.getColumn(3).setPreferredWidth(85);
        cm.getColumn(3).setMinWidth(80);
        cm.getColumn(3).setCellRenderer(centerRenderer);

        cm.getColumn(4).setPreferredWidth(60);
        cm.getColumn(4).setMinWidth(55);
        cm.getColumn(4).setCellRenderer(centerRenderer);

        cm.getColumn(5).setPreferredWidth(105);
        cm.getColumn(5).setMinWidth(95);
        cm.getColumn(5).setCellRenderer(centerRenderer);

        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (hoveredRow[0] != row) {
                    hoveredRow[0] = row;
                    table.repaint();
                }
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredRow[0] != -1) {
                    hoveredRow[0] = -1;
                    table.repaint();
                }
            }
        });

        return table;
    }

    public static JTable createRequestsLogTable() {
        String[] cols = {"#", "Borrower", "Item", "Qty", "Expected Return", "Status"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component comp = super.prepareRenderer(renderer, row, column);
                boolean selected = isRowSelected(row);
                if (!selected) {
                    comp.setBackground(row % 2 == 0 ? CARD_BG : ROW_ALT);
                    comp.setForeground(TEXT_PRIMARY);
                } else {
                    comp.setBackground(ROW_SELECTED);
                    comp.setForeground(TEXT_PRIMARY);
                }

                if (column == 5 && !selected) {
                    String status = String.valueOf(getValueAt(row, column));
                    if ("APPROVED".equalsIgnoreCase(status) || "RETURNED".equalsIgnoreCase(status)) {
                        comp.setForeground(SUCCESS_FG);
                    } else if ("PENDING".equalsIgnoreCase(status)) {
                        comp.setForeground(WARN_FG);
                    } else if ("REJECTED".equalsIgnoreCase(status)) {
                        comp.setForeground(ERROR_FG);
                    }
                }
                return comp;
            }
        };

        configureTable(table, 30);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

        DefaultTableCellRenderer leftRenderer = new DefaultTableCellRenderer();
        leftRenderer.setHorizontalAlignment(SwingConstants.LEFT);

        TableColumnModel cm = table.getColumnModel();
        cm.getColumn(0).setPreferredWidth(42);
        cm.getColumn(0).setMaxWidth(52);
        cm.getColumn(0).setCellRenderer(centerRenderer);

        cm.getColumn(1).setPreferredWidth(135);
        cm.getColumn(1).setCellRenderer(leftRenderer);

        cm.getColumn(2).setPreferredWidth(155);
        cm.getColumn(2).setCellRenderer(leftRenderer);

        cm.getColumn(3).setPreferredWidth(45);
        cm.getColumn(3).setMaxWidth(60);
        cm.getColumn(3).setCellRenderer(centerRenderer);

        cm.getColumn(4).setPreferredWidth(110);
        cm.getColumn(4).setCellRenderer(centerRenderer);

        cm.getColumn(5).setPreferredWidth(95);
        cm.getColumn(5).setCellRenderer(centerRenderer);

        return table;
    }

    private static void configureTable(JTable table, int headerHeight) {
        table.setFont(FONT_TABLE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.setIntercellSpacing(new Dimension(8, 2));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(226, 232, 240));

        table.getTableHeader().setFont(FONT_BOLD);
        table.getTableHeader().setBackground(TABLE_HEADER_BG);
        table.getTableHeader().setForeground(TEXT_SECONDARY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, headerHeight));
    }

    public static void fillTable(JTable table, List<Object[]> rows) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        for (Object[] row : rows) {
            model.addRow(row);
        }
    }
}