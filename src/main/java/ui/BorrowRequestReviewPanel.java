package ui;

import model.Item;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

final class BorrowRequestReviewPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMMM dd, yyyy");

    private final Runnable onBack;
    private final Runnable onSubmit;
    private final Consumer<Boolean> onConfirmationChanged;
    private final JLabel itemName = valueLabel();
    private final JLabel categoryValue = valueLabel();
    private final JLabel quantityValue = valueLabel();
    private final JLabel requesterValue = valueLabel();
    private final JLabel roomValue = valueLabel();
    private final JLabel borrowDateValue = valueLabel();
    private final JButton submitButton = new JButton("Submit Request");
    private final JCheckBox confirmation = new JCheckBox("I confirm that the information provided is correct.");
    private final JLabel errorLabel = new JLabel();

    BorrowRequestReviewPanel(
            Runnable onBack,
            Runnable onSubmit,
            Consumer<Boolean> onConfirmationChanged
    ) {
        super(new GridBagLayout());
        this.onBack = onBack;
        this.onSubmit = onSubmit;
        this.onConfirmationChanged = onConfirmationChanged;
        setBackground(UiStyles.APP_BG);

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, UiStyles.BORDER_SUBTLE, 18),
                BorderFactory.createEmptyBorder(11, 16, 10, 16)
        ));
        card.add(buildHeader(), BorderLayout.NORTH);
        card.add(buildReviewContent(), BorderLayout.CENTER);
        card.add(buildActions(), BorderLayout.SOUTH);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTH;
        add(card, c);

        confirmation.addActionListener(e -> {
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
        errorLabel.setText(message);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(UiStyles.CARD_BG);

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        JLabel title = new JLabel("Equipment Borrowing Request");
        title.setFont(UiStyles.FONT_SECTION.deriveFont(17f));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        JLabel badge = new JLabel("Step 3 of 3");
        badge.setFont(UiStyles.FONT_BOLD);
        badge.setForeground(UiStyles.ACCENT_BLUE_HOVER);
        badge.setOpaque(false);
        badge.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(UiStyles.CHIP_BG, UiStyles.CHIP_BORDER, 20),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(badge, BorderLayout.EAST);

        JPanel progress = new JPanel(new GridLayout(1, 3, 7, 0));
        progress.setOpaque(false);
        progress.add(progressSegment(UiStyles.STATUS_APPROVED_ICON));
        progress.add(progressSegment(UiStyles.STATUS_APPROVED_ICON));
        progress.add(progressSegment(UiStyles.ACCENT_BLUE));

        JLabel reviewTitle = new JLabel("Review your request");
        reviewTitle.setFont(UiStyles.FONT_SECTION.deriveFont(17f));
        reviewTitle.setForeground(UiStyles.TEXT_PRIMARY);
        reviewTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel(
                "Please verify the information below before submitting your equipment borrowing request."
        );
        subtitle.setFont(UiStyles.FONT_SMALL);
        subtitle.setForeground(UiStyles.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JSeparator divider = new JSeparator();
        divider.setForeground(UiStyles.BORDER_SUBTLE);
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        titleRow.setOpaque(false);
        progress.setAlignmentX(Component.LEFT_ALIGNMENT);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
        header.add(titleRow);
        header.add(Box.createVerticalStrut(7));
        header.add(progress);
        header.add(Box.createVerticalStrut(7));
        header.add(reviewTitle);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);
        header.add(Box.createVerticalStrut(6));
        header.add(divider);
        return header;
    }

    private JPanel progressSegment(Color color) {
        JPanel segment = new JPanel();
        segment.setOpaque(true);
        segment.setBackground(color);
        segment.setPreferredSize(new Dimension(1, 4));
        return segment;
    }

    private JPanel buildReviewContent() {
        JPanel content = new JPanel(new GridLayout(2, 2, 9, 8));
        content.setOpaque(false);
        content.add(buildEquipmentCard());
        content.add(buildBorrowerCard());
        content.add(buildScheduleCard());
        content.add(buildReminder());
        return content;
    }

    private JPanel buildEquipmentCard() {
        JPanel card = reviewCard();
        JPanel details = new JPanel(new BorderLayout(9, 5));
        details.setOpaque(false);
        JPanel itemHead = new JPanel(new BorderLayout(8, 0));
        itemHead.setOpaque(false);
        itemHead.add(new HardwareIcon(), BorderLayout.WEST);
        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 2));
        labels.setOpaque(false);
        itemName.setFont(UiStyles.FONT_BOLD);
        itemName.setForeground(UiStyles.TEXT_PRIMARY);
        categoryValue.setFont(UiStyles.FONT_SMALL);
        categoryValue.setForeground(UiStyles.TEXT_SECONDARY);
        labels.add(itemName);
        labels.add(categoryValue);
        itemHead.add(labels, BorderLayout.CENTER);
        itemHead.add(pill("Selected item", UiStyles.SUCCESS_BG, UiStyles.SUCCESS_FG), BorderLayout.EAST);

        JPanel quantityRow = new JPanel(new BorderLayout());
        quantityRow.setOpaque(false);
        JLabel label = fieldLabel("Quantity");
        quantityValue.setFont(UiStyles.FONT_BOLD);
        quantityValue.setHorizontalAlignment(SwingConstants.RIGHT);
        quantityRow.add(label, BorderLayout.WEST);
        quantityRow.add(quantityValue, BorderLayout.EAST);
        details.add(itemHead, BorderLayout.NORTH);
        details.add(quantityRow, BorderLayout.SOUTH);
        card.add(sectionTitle("Equipment Information"), BorderLayout.NORTH);
        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBorrowerCard() {
        JPanel card = reviewCard();
        JPanel rows = new JPanel(new GridLayout(2, 1, 0, 6));
        rows.setOpaque(false);
        rows.add(valueRow("Requester", requesterValue));
        rows.add(valueRow("Room / Laboratory", roomValue));
        card.add(sectionTitle("Borrower Information"), BorderLayout.NORTH);
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildScheduleCard() {
        JPanel card = reviewCard();
        JPanel rows = new JPanel(new GridLayout(2, 1, 0, 6));
        rows.setOpaque(false);

        JPanel borrowDateRow = new JPanel(new BorderLayout(7, 0));
        borrowDateRow.setOpaque(false);
        JLabel dateLabel = fieldLabel("BORROW DATE");
        dateLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        JPanel dateValue = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        dateValue.setOpaque(false);
        dateValue.add(new CalendarIcon());
        borrowDateValue.setFont(UiStyles.FONT_BOLD);
        dateValue.add(borrowDateValue);
        borrowDateRow.add(dateLabel, BorderLayout.WEST);
        borrowDateRow.add(dateValue, BorderLayout.EAST);

        JPanel returnDateRow = new JPanel(new BorderLayout(7, 0));
        returnDateRow.setOpaque(false);
        JLabel returnLabel = fieldLabel("RETURN DATE");
        returnLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        JPanel returnValue = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        returnValue.setOpaque(false);
        JLabel toBeAssigned = valueLabel();
        toBeAssigned.setText("To be assigned");
        toBeAssigned.setFont(UiStyles.FONT_BOLD);
        returnValue.add(toBeAssigned);
        returnValue.add(pill("Admin approval", UiStyles.CHIP_BG, UiStyles.ACCENT_BLUE_HOVER));
        returnDateRow.add(returnLabel, BorderLayout.WEST);
        returnDateRow.add(returnValue, BorderLayout.EAST);
        rows.add(borrowDateRow);
        rows.add(returnDateRow);

        card.add(sectionTitle("Borrowing Schedule"), BorderLayout.NORTH);
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildReminder() {
        JPanel reminder = new JPanel(new BorderLayout(8, 5));
        reminder.setBackground(UiStyles.CHIP_BG);
        reminder.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(UiStyles.CHIP_BG, UiStyles.CHIP_BORDER, 14),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JPanel title = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        title.setOpaque(false);
        title.add(new InfoIcon());
        JLabel heading = sectionTitle("Important Reminder");
        title.add(heading);
        JTextArea message = new JTextArea(
                "Your request will be reviewed by the administrator. The return date will be assigned after approval."
        );
        message.setRows(2);
        message.setColumns(35);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setEditable(false);
        message.setFocusable(false);
        message.setOpaque(false);
        message.setBorder(BorderFactory.createEmptyBorder());
        message.setFont(UiStyles.FONT_SMALL);
        message.setForeground(UiStyles.TEXT_SECONDARY);
        reminder.add(title, BorderLayout.NORTH);
        reminder.add(message, BorderLayout.CENTER);
        return reminder;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiStyles.BORDER_SUBTLE));

        JPanel confirmRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        confirmRow.setOpaque(false);
        confirmation.setOpaque(false);
        confirmation.setFont(UiStyles.FONT_SMALL);
        confirmation.setForeground(UiStyles.TEXT_PRIMARY);
        confirmation.setIcon(new ConfirmationIcon(false));
        confirmation.setSelectedIcon(new ConfirmationIcon(true));
        confirmation.setFocusPainted(false);
        confirmRow.add(confirmation);

        JPanel navigation = new JPanel(new BorderLayout());
        navigation.setOpaque(false);
        JButton backButton = new JButton("<- Back");
        UiStyles.styleSecondaryButton(backButton);
        backButton.addActionListener(e -> onBack.run());
        UiStyles.stylePrimaryButton(submitButton);
        submitButton.setEnabled(false);
        submitButton.addActionListener(e -> {
            if (confirmation.isSelected()) {
                onSubmit.run();
            }
        });
        navigation.add(backButton, BorderLayout.WEST);
        navigation.add(submitButton, BorderLayout.EAST);

        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setOpaque(false);
        errorLabel.setFont(UiStyles.FONT_SMALL);
        errorLabel.setForeground(UiStyles.ERROR_FG);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        confirmRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.add(errorLabel);
        footer.add(confirmRow);
        footer.add(navigation);
        actions.add(footer, BorderLayout.CENTER);
        return actions;
    }

    private JPanel reviewCard() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, UiStyles.BORDER_SUBTLE, 14),
                BorderFactory.createEmptyBorder(9, 11, 9, 11)
        ));
        return card;
    }

    private JPanel valueRow(String labelText, JLabel value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        JLabel label = fieldLabel(labelText);
        value.setFont(UiStyles.FONT_BOLD);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(label, BorderLayout.WEST);
        row.add(value, BorderLayout.CENTER);
        return row;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyles.FONT_BOLD);
        label.setForeground(UiStyles.TEXT_PRIMARY);
        return label;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyles.FONT_SMALL);
        label.setForeground(UiStyles.TEXT_SECONDARY);
        return label;
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel();
        label.setFont(UiStyles.FONT_BOLD);
        label.setForeground(UiStyles.TEXT_PRIMARY);
        label.setToolTipText(null);
        return label;
    }

    private JLabel pill(String text, Color background, Color foreground) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 9));
        label.setForeground(foreground);
        label.setOpaque(false);
        label.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(background, background, 18),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)
        ));
        return label;
    }

    private static final class HardwareIcon extends JComponent {
        private HardwareIcon() {
            setPreferredSize(new Dimension(34, 34));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.CHIP_BG);
            g2.fillRoundRect(0, 0, 34, 34, 9, 9);
            g2.setColor(UiStyles.ACCENT_BLUE_HOVER);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(9, 9, 16, 16, 3, 3);
            for (int i = 0; i < 4; i++) {
                int offset = 11 + i * 4;
                g2.drawLine(offset, 5, offset, 9);
                g2.drawLine(offset, 25, offset, 29);
                g2.drawLine(5, offset, 9, offset);
                g2.drawLine(25, offset, 29, offset);
            }
            g2.dispose();
        }
    }

    private static final class CalendarIcon extends JComponent {
        private CalendarIcon() {
            setPreferredSize(new Dimension(16, 16));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.ACCENT_BLUE_HOVER);
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(2, 3, 12, 11, 3, 3);
            g2.drawLine(2, 6, 14, 6);
            g2.drawLine(5, 1, 5, 4);
            g2.drawLine(11, 1, 11, 4);
            g2.dispose();
        }
    }

    private static final class InfoIcon extends JComponent {
        private InfoIcon() {
            setPreferredSize(new Dimension(19, 19));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.ACCENT_BLUE);
            g2.fillOval(1, 1, 17, 17);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            FontMetrics metrics = g2.getFontMetrics();
            String glyph = "i";
            g2.drawString(glyph, (getWidth() - metrics.stringWidth(glyph)) / 2,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g2.dispose();
        }
    }

    private static final class ConfirmationIcon implements Icon {
        private final boolean checked;

        private ConfirmationIcon(boolean checked) {
            this.checked = checked;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (checked) {
                g2.setColor(UiStyles.STATUS_APPROVED_ICON);
                g2.fillOval(x + 2, y + 2, 16, 16);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D check = new Path2D.Float();
                check.moveTo(x + 5, y + 10);
                check.lineTo(x + 8, y + 13);
                check.lineTo(x + 15, y + 6);
                g2.draw(check);
            } else {
                g2.setColor(UiStyles.BORDER_SUBTLE);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawOval(x + 2, y + 2, 16, 16);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 20;
        }
    }
}
