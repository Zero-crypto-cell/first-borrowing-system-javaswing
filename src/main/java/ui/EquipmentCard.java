package ui;

import model.Item;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

final class EquipmentCard extends JToggleButton {
    private static final Color BLUE = new Color(0x1D4ED8);
    private static final Color PALE_BLUE = new Color(0xEFF6FF);
    private static final Color BORDER = new Color(0xE5E7EB);
    private static final Color AMBER = new Color(0xB45309);
    private static final Color RED = new Color(0xB91C1C);

    private final Item item;
    private final boolean selectable;
    private final JLabel selectedCheck = new JLabel(new CheckIcon());

    EquipmentCard(Item item, boolean selected, Consumer<Item> onSelect, Consumer<String> moveFocus) {
        this.item = item;
        int available = item.getCondition() == Item.Condition.GOOD ? item.getAvailableQuantity() : 0;
        selectable = available > 0;

        setLayout(new BorderLayout());
        setOpaque(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));
        setPreferredSize(new Dimension(250, 96));
        setMinimumSize(new Dimension(250, 96));
        setCursor(Cursor.getPredefinedCursor(selectable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        setSelected(selected);
        setEnabled(selectable);
        setFocusable(selectable);
        getAccessibleContext().setAccessibleName(item.getName());
        getAccessibleContext().setAccessibleDescription(accessibleDescription(item, available));

        JPanel content = new JPanel(new BorderLayout(0, 9));
        content.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(10, 0));
        titleRow.setOpaque(false);
        JLabel itemIcon = new JLabel(new EquipmentIcon());
        itemIcon.setPreferredSize(new Dimension(36, 36));
        JLabel name = new JLabel(item.getName());
        name.setFont(new Font("SansSerif", Font.BOLD, 15));
        name.setForeground(selectable ? new Color(0x111827) : new Color(0x6B7280));
        name.setToolTipText(item.getName());
        titleRow.add(itemIcon, BorderLayout.WEST);
        titleRow.add(name, BorderLayout.CENTER);
        selectedCheck.setPreferredSize(new Dimension(18, 18));
        selectedCheck.setVisible(selected);
        titleRow.add(selectedCheck, BorderLayout.EAST);

        JPanel metadata = new JPanel(new BorderLayout(8, 0));
        metadata.setOpaque(false);
        JLabel category = new JLabel(item.getCategory() == null ? "" : item.getCategory());
        category.setFont(new Font("SansSerif", Font.PLAIN, 13));
        category.setForeground(new Color(0x6B7280));
        metadata.add(category, BorderLayout.WEST);

        JLabel stock = new JLabel();
        stock.setFont(new Font("SansSerif", Font.PLAIN, 13));
        if (available == 0) {
            stock.setText("Unavailable");
            stock.setFont(new Font("SansSerif", Font.BOLD, 13));
            stock.setForeground(RED);
        } else if (available <= 2) {
            stock.setText("Only " + available + " left");
            stock.setFont(new Font("SansSerif", Font.BOLD, 13));
            stock.setForeground(AMBER);
        } else {
            stock.setText(available + " in stock");
            stock.setForeground(new Color(0x6B7280));
        }
        metadata.add(stock, BorderLayout.EAST);
        content.add(titleRow, BorderLayout.CENTER);
        content.add(metadata, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        addActionListener(e -> onSelect.accept(item));
        installMouseForwarding(this);
        installArrowBindings(moveFocus);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "select-item");
        getActionMap().put("select-item", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                doClick();
            }
        });
    }

    Item item() {
        return item;
    }

    boolean isSelectable() {
        return selectable;
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);
        selectedCheck.setVisible(selected);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color background = !selectable ? new Color(0xF9FAFB) : isSelected() ? PALE_BLUE : Color.WHITE;
        g.setColor(background);
        g.fill(new RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3, 12, 12));
        g.dispose();
        super.paintComponent(graphics);
    }

    @Override
    protected void paintBorder(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean selected = isSelected();
        g.setColor(selected ? BLUE : BORDER);
        g.setStroke(new BasicStroke(selected ? 2f : 1f));
        float inset = selected ? 1.5f : 1f;
        g.draw(new RoundRectangle2D.Float(
                inset, inset, getWidth() - inset * 2 - 1, getHeight() - inset * 2 - 1, 12, 12
        ));
        if (hasFocus()) {
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(
                    0.75f, 0.75f, getWidth() - 2.5f, getHeight() - 2.5f, 13, 13
            ));
        }
        g.dispose();
    }

    private void installArrowBindings(Consumer<String> moveFocus) {
        bindArrow("LEFT", moveFocus);
        bindArrow("RIGHT", moveFocus);
        bindArrow("UP", moveFocus);
        bindArrow("DOWN", moveFocus);
    }

    private void bindArrow(String key, Consumer<String> moveFocus) {
        String actionKey = "move-" + key.toLowerCase();
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("pressed " + key), actionKey);
        getActionMap().put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                moveFocus.accept(key);
            }
        });
    }

    private void installMouseForwarding(Component component) {
        for (Component child : ((Container) component).getComponents()) {
            child.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    if (isEnabled()) {
                        doClick();
                    }
                }
            });
            if (child instanceof Container container) {
                installMouseForwarding(container);
            }
        }
    }

    private static String accessibleDescription(Item item, int available) {
        String category = item.getCategory() == null ? "" : item.getCategory() + ", ";
        return category + (available == 0 ? "Unavailable" : available + " in stock");
    }

    private static final class EquipmentIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 36;
        }

        @Override
        public int getIconHeight() {
            return 36;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xDBEAFE));
            g.fillRoundRect(x, y, 36, 36, 9, 9);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = x + 9;
            int right = x + 27;
            int top = y + 13;
            int peak = y + 8;
            int bottom = y + 24;
            int center = x + 18;
            g.drawLine(center, peak, right, top);
            g.drawLine(right, top, right, bottom);
            g.drawLine(right, bottom, center, y + 29);
            g.drawLine(center, y + 29, left, bottom);
            g.drawLine(left, bottom, left, top);
            g.drawLine(left, top, center, peak);
            g.drawLine(center, peak, center, y + 19);
            g.dispose();
        }
    }

    private static final class CheckIcon implements Icon {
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
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x + 3, y + 9, x + 7, y + 13);
            g.drawLine(x + 7, y + 13, x + 15, y + 4);
            g.dispose();
        }
    }
}
