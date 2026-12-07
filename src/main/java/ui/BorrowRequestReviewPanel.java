package ui;

import model.Item;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicCheckBoxUI;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

final class BorrowRequestReviewPanel extends JPanel {
    private static final Color BLUE = new Color(0x1D4ED8);
    private static final Color PALE_BLUE = new Color(0xEFF6FF);
    private static final Color BORDER = new Color(0xE5E7EB);
    private static final Color TEXT = new Color(0x111827);
    private static final Color MUTED = new Color(0x4B5563);
    private static final Color RED = new Color(0xB91C1C);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private final Runnable onBack;
    private final Runnable onSubmit;
    private final Consumer<Boolean> onConfirmationChanged;
    private final JLabel itemName = valueLabel();
    private final JLabel categoryValue = valueLabel();
    private final JLabel quantityValue = valueLabel();
    private final JLabel requesterValue = valueLabel();
    private final JLabel roomValue = valueLabel();
    private final JLabel borrowDateValue = valueLabel();
    private final JButton submitButton = new PrimaryButton("Submit request");
    private final JCheckBox confirmation = new JCheckBox();
    private final JLabel errorLabel = new JLabel(" ");

    BorrowRequestReviewPanel(
            Runnable onBack,
            Runnable onSubmit,
            Consumer<Boolean> onConfirmationChanged
    ) {
        super(new GridBagLayout());
        this.onBack = onBack;
        this.onSubmit = onSubmit;
        this.onConfirmationChanged = onConfirmationChanged;
        setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;

        c.gridx = 0;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 0, 20);
        add(buildSummaryCard(), c);

        c.gridx = 1;
        c.weightx = 0;
        c.insets = new Insets(0, 0, 0, 0);
        add(buildConfirmationColumn(), c);

        confirmation.addActionListener(event -> {
            submitButton.setEnabled(confirmation.isSelected());
            this.onConfirmationChanged.accept(confirmation.isSelected());
        });
    }

    void updateSummary(Item item, int quantity, RequestDetails details) {
        itemName.setText(item.getName());
        categoryValue.setText(item.getCategory());
        quantityValue.setText(quantity + (quantity == 1 ? " unit" : " units"));
        requesterValue.setText(details.requesterName());
        roomValue.setText(details.roomLab());
        borrowDateValue.setText(DATE_FORMAT.format(details.borrowDate()));
        errorLabel.setText(" ");
        confirmation.setSelected(false);
        submitButton.setEnabled(false);
        onConfirmationChanged.accept(false);
    }

    boolean isConfirmed() {
        return confirmation.isSelected();
    }

    void showError(String message) {
        errorLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    private JPanel buildSummaryCard() {
        JPanel card = new JPanel();
        card.setOpaque(true);
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new RoundedCardBorder(BORDER, 12, 24));

        JLabel title = new JLabel("Review your request");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(4));

        JLabel subtitle = new JLabel("Check everything below before you submit.");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(16));

        card.add(sectionTitle("Equipment"));
        card.add(buildSummaryRow("Item", itemName));
        card.add(buildSummaryRow("Category", categoryValue));
        card.add(buildSummaryRow("Quantity", quantityValue));
        card.add(Box.createVerticalStrut(12));

        card.add(sectionTitle("Borrower"));
        card.add(buildSummaryRow("Name", requesterValue));
        card.add(buildSummaryRow("Room / laboratory", roomValue));
        card.add(Box.createVerticalStrut(12));

        card.add(sectionTitle("Schedule"));
        card.add(buildSummaryRow("Borrow date", borrowDateValue));
        card.add(buildSummaryRow("Return date", valueLabel("To be set by admin")));
        card.add(Box.createVerticalStrut(4));
        return card;
    }

    private JPanel buildConfirmationColumn() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setMinimumSize(new Dimension(300, 0));
        column.setMaximumSize(new Dimension(340, Integer.MAX_VALUE));

        column.add(buildReminder());
        column.add(Box.createVerticalStrut(16));
        column.add(buildConfirmationCard());
        return column;
    }

    private JPanel buildReminder() {
        JPanel reminder = new JPanel(new BorderLayout(10, 0));
        reminder.setOpaque(true);
        reminder.setBackground(PALE_BLUE);
        reminder.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(PALE_BLUE, 12),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));
        reminder.add(new InfoIcon(), BorderLayout.WEST);

        JLabel message = new JLabel(
                "<html>The administrator will review your request. "
                        + "You will get a return date once it is approved.</html>"
        );
        message.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        message.setForeground(new Color(0x1E3A8A));
        reminder.add(message, BorderLayout.CENTER);
        reminder.setAlignmentX(Component.LEFT_ALIGNMENT);
        return reminder;
    }

    private JPanel buildConfirmationCard() {
        JPanel card = new JPanel();
        card.setOpaque(true);
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new RoundedCardBorder(BORDER, 12, 20));

        confirmation.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        confirmation.setText(
                "<html><div style='width:225px'>I confirm the information beside is correct.</div></html>"
        );
        confirmation.setForeground(TEXT);
        confirmation.setOpaque(false);
        confirmation.setFocusPainted(false);
        confirmation.setUI(new BasicCheckBoxUI() {
            @Override
            protected void paintFocus(
                    Graphics graphics,
                    AbstractButton button,
                    Rectangle viewRect,
                    Rectangle textRect,
                    Rectangle iconRect
            ) {
            }
        });
        confirmation.setIcon(new ConfirmationIcon(false));
        confirmation.setSelectedIcon(new ConfirmationIcon(true));
        confirmation.setBorder(new ConfirmationFocusBorder());
        confirmation.setAlignmentX(Component.LEFT_ALIGNMENT);
        confirmation.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        card.add(confirmation);
        card.add(Box.createVerticalStrut(12));

        errorLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        errorLabel.setForeground(RED);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        card.add(errorLabel);

        submitButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        submitButton.setForeground(Color.WHITE);
        submitButton.setPreferredSize(new Dimension(300, 44));
        submitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        submitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        submitButton.setBorder(new FocusOutlineBorder(new RoundedBorder(BLUE, 8)));
        submitButton.setEnabled(false);
        submitButton.addActionListener(event -> {
            if (confirmation.isSelected()) {
                onSubmit.run();
            }
        });
        card.add(submitButton);
        card.add(Box.createVerticalStrut(12));

        JButton backButton = new JButton("Back");
        backButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        backButton.setForeground(TEXT);
        backButton.setBackground(Color.WHITE);
        backButton.setOpaque(true);
        backButton.setFocusPainted(false);
        backButton.setPreferredSize(new Dimension(300, 44));
        backButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        backButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.setBorder(new FocusOutlineBorder(new RoundedBorder(new Color(0xD1D5DB), 8)));
        backButton.addActionListener(event -> onBack.run());
        card.add(backButton);
        return card;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        label.setForeground(MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return label;
    }

    private JPanel buildSummaryRow(String title, JLabel value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        row.setPreferredSize(new Dimension(500, 42));
        row.setMinimumSize(new Dimension(1, 42));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JLabel label = new JLabel(title);
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        label.setForeground(MUTED);
        value.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        value.setForeground(TEXT);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(label, BorderLayout.WEST);
        row.add(value, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel();
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(TEXT);
        return label;
    }

    private static JLabel valueLabel(String value) {
        JLabel label = valueLabel();
        label.setText(value);
        return label;
    }

    private static final class RoundedCardBorder extends AbstractBorder {
        private final Color color;
        private final int radius;
        private final int padding;

        private RoundedCardBorder(Color color, int radius, int padding) {
            this.color = color;
            this.radius = radius;
            this.padding = padding;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1f, height - 1f, radius, radius));
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(padding, padding, padding, padding);
        }
    }

    private static final class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        private RoundedBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 1f, height - 1f, radius, radius));
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 1, 1, 1);
        }
    }

    private static final class FocusOutlineBorder extends AbstractBorder {
        private final Border delegate;

        private FocusOutlineBorder(Border delegate) {
            this.delegate = delegate;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            delegate.paintBorder(component, graphics, x, y, width, height);
            if (component.hasFocus()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(BLUE);
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(x + 2, y + 2, Math.max(0, width - 5), Math.max(0, height - 5), 8, 8);
                g.dispose();
            }
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return delegate.getBorderInsets(component);
        }
    }

    private static final class ConfirmationFocusBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            if (!component.hasFocus()) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(x + 1, y + 1, Math.max(0, width - 3), Math.max(0, height - 3), 8, 8);
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(5, 6, 5, 6);
        }
    }

    private static final class PrimaryButton extends JButton {
        private PrimaryButton(String text) {
            super(text);
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(isEnabled() ? BLUE : new Color(0x8FA8EA));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class InfoIcon extends JComponent {
        private InfoIcon() {
            setPreferredSize(new Dimension(20, 20));
            setMinimumSize(new Dimension(20, 20));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(2, 2, 16, 16);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString("i", (getWidth() - metrics.stringWidth("i")) / 2,
                    (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
            g.dispose();
        }
    }

    private static final class ConfirmationIcon implements Icon {
        private final boolean checked;

        private ConfirmationIcon(boolean checked) {
            this.checked = checked;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(checked ? BLUE : new Color(0x9CA3AF));
            g.setStroke(new BasicStroke(1.4f));
            g.drawRoundRect(x + 2, y + 2, 18, 18, 3, 3);
            if (checked) {
                g.setColor(BLUE);
                g.fillRoundRect(x + 3, y + 3, 16, 16, 3, 3);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 6, y + 11, x + 9, y + 14);
                g.drawLine(x + 9, y + 14, x + 16, y + 7);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }
    }
}
