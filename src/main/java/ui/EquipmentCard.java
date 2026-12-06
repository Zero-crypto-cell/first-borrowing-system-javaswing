package ui;

import model.Item;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

final class EquipmentCard extends JPanel {
    private static final Color AVAILABLE_BG = new Color(220, 252, 231);
    private static final Color AVAILABLE_FG = new Color(21, 128, 61);
    private static final Color POWER_BG = new Color(254, 243, 199);
    private static final Color POWER_FG = new Color(217, 119, 6);

    private final Item item;
    private final Consumer<Item> onSelect;

    EquipmentCard(Item item, boolean selected, Consumer<Item> onSelect) {
        super(new BorderLayout(0, 4));
        this.item = item;
        this.onSelect = onSelect;
        setOpaque(false);
        setBorder(UiStyles.roundedCardBorder(
                UiStyles.CARD_BG,
                selected ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.BORDER_SUBTLE,
                14
        ));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel content = new JPanel(new BorderLayout(0, 2));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

        JLabel name = new JLabel(item.getName());
        name.setFont(UiStyles.FONT_BOLD.deriveFont(12f));
        name.setForeground(UiStyles.TEXT_PRIMARY);
        name.setToolTipText(item.getName());
        content.add(name, BorderLayout.NORTH);

        JPanel categoryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        categoryRow.setOpaque(false);
        categoryRow.add(categoryPill(item.getCategory()));
        content.add(categoryRow, BorderLayout.CENTER);

        JPanel stockRow = new JPanel(new BorderLayout(8, 0));
        stockRow.setOpaque(false);
        JPanel stock = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        stock.setOpaque(false);
        stock.add(new StockIcon());
        JLabel stockText = new JLabel("Stock: " + item.getAvailableQuantity() + " / " + item.getTotalQuantity());
        stockText.setFont(UiStyles.FONT_SMALL);
        stockText.setForeground(UiStyles.TEXT_SECONDARY);
        stock.add(stockText);
        stockRow.add(stock, BorderLayout.WEST);
        stockRow.add(availabilityPill(), BorderLayout.EAST);
        content.add(stockRow, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        installSelectionListeners(this);
        setSelected(selected);
    }

    Item item() {
        return item;
    }

    void setSelected(boolean selected) {
        setBorder(UiStyles.roundedCardBorder(
                UiStyles.CARD_BG,
                selected ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.BORDER_SUBTLE,
                14
        ));
        repaint();
    }

    private JComponent categoryPill(String categoryName) {
        boolean power = "Power".equalsIgnoreCase(categoryName);
        JLabel pill = new JLabel(categoryName);
        pill.setFont(UiStyles.FONT_SMALL.deriveFont(Font.BOLD, 10f));
        pill.setForeground(power ? POWER_FG : UiStyles.ACCENT_BLUE_HOVER);
        pill.setBorder(BorderFactory.createEmptyBorder(1, 8, 1, 8));
        pill.setOpaque(false);
        JPanel wrapper = new PillPanel(power ? POWER_BG : new Color(219, 234, 254));
        wrapper.setLayout(new BorderLayout());
        wrapper.add(pill);
        return wrapper;
    }

    private JPanel availabilityPill() {
        boolean available = item.getCondition() == Item.Condition.GOOD && item.getAvailableQuantity() > 0;
        JPanel pill = new PillPanel(available ? AVAILABLE_BG : new Color(241, 245, 249));
        pill.setLayout(new FlowLayout(FlowLayout.CENTER, 4, 0));
        if (available) {
            pill.add(new AvailabilityIcon());
        }
        JLabel label = new JLabel(available ? "Available" : "Out of Stock");
        label.setFont(new Font("SansSerif", Font.BOLD, 9));
        label.setForeground(available ? AVAILABLE_FG : UiStyles.TEXT_MUTED);
        pill.add(label);
        return pill;
    }

    private void installSelectionListeners(Component component) {
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) {
                    onSelect.accept(item);
                }
            }
        });
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                installSelectionListeners(child);
            }
        }
    }

    private static final class PillPanel extends JPanel {
        private final Color fill;

        private PillPanel(Color fill) {
            this.fill = fill;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class StockIcon extends JComponent {
        private StockIcon() {
            setPreferredSize(new Dimension(15, 15));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.TEXT_SECONDARY);
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D box = new Path2D.Float();
            box.moveTo(2, 5);
            box.lineTo(7.5, 2);
            box.lineTo(13, 5);
            box.lineTo(13, 12);
            box.lineTo(7.5, 15);
            box.lineTo(2, 12);
            box.closePath();
            g2.draw(box);
            g2.draw(new java.awt.geom.Line2D.Float(2, 5, 7.5f, 8));
            g2.draw(new java.awt.geom.Line2D.Float(13, 5, 7.5f, 8));
            g2.draw(new java.awt.geom.Line2D.Float(7.5f, 8, 7.5f, 15));
            g2.dispose();
        }
    }

    private static final class AvailabilityIcon extends JComponent {
        private AvailabilityIcon() {
            setPreferredSize(new Dimension(13, 13));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(AVAILABLE_FG);
            g2.fillOval(0, 0, 13, 13);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new java.awt.geom.Line2D.Float(3, 7, 5.5f, 9.5f));
            g2.draw(new java.awt.geom.Line2D.Float(5.5f, 9.5f, 10, 4));
            g2.dispose();
        }
    }
}
