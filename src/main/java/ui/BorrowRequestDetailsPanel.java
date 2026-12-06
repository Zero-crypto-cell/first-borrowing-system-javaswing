package ui;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class BorrowRequestDetailsPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final List<String> ROOMS = List.of(
            "Select a room / laboratory",
            "NGE 101",
            "NGE 102",
            "NGE 103",
            "NGE 104",
            "CCS Lab 1",
            "CCS Lab 2",
            "CCS Lab 3",
            "CCS Faculty Room",
            "Multimedia Room",
            "Computer Laboratory"
    );

    private final Runnable onChange;
    private final Runnable onBack;
    private final Runnable onContinue;
    private final JTextField requesterField = new JTextField();
    private final JComboBox<String> roomLabField = new JComboBox<>(ROOMS.toArray(String[]::new));
    private final JTextField borrowDateField = new JTextField();
    private final JButton continueButton = new JButton("Continue to Review ->");
    private LocalDate borrowDate = LocalDate.now();

    BorrowRequestDetailsPanel(Runnable onChange, Runnable onBack, Runnable onContinue) {
        super(new GridBagLayout());
        this.onChange = onChange;
        this.onBack = onBack;
        this.onContinue = onContinue;
        setBackground(UiStyles.APP_BG);

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, UiStyles.BORDER_SUBTLE, 18),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));
        card.add(buildHeader(), BorderLayout.NORTH);
        card.add(buildFormContent(), BorderLayout.CENTER);
        card.add(buildActions(), BorderLayout.SOUTH);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTH;
        add(card, c);

        installListeners();
        updateValidation();
    }

    boolean hasValidDetails() {
        return !requesterField.getText().isBlank()
                && roomLabField.getSelectedIndex() > 0
                && borrowDate != null
                && !borrowDate.isBefore(LocalDate.now());
    }

    RequestDetails getDetails() {
        if (!hasValidDetails()) {
            throw new IllegalStateException("Enter your name, select a room or laboratory, and choose a valid borrow date.");
        }
        return new RequestDetails(
                requesterField.getText().trim(),
                String.valueOf(roomLabField.getSelectedItem()).trim(),
                borrowDate
        );
    }

    void reset() {
        requesterField.setText("");
        roomLabField.setSelectedIndex(0);
        borrowDate = LocalDate.now();
        borrowDateField.setText(DATE_FORMAT.format(borrowDate));
        updateValidation();
        onChange.run();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setBackground(UiStyles.CARD_BG);

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 3));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Request Details");
        title.setFont(UiStyles.FONT_SECTION.deriveFont(18f));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        JLabel subtitle = new JLabel(
                "Provide the information needed to process your equipment borrowing request."
        );
        subtitle.setFont(UiStyles.FONT_LABEL);
        subtitle.setForeground(UiStyles.TEXT_SECONDARY);
        titleBlock.add(title, BorderLayout.NORTH);
        titleBlock.add(subtitle, BorderLayout.CENTER);
        JLabel stepBadge = new JLabel("Step 2 of 3");
        stepBadge.setFont(UiStyles.FONT_BOLD);
        stepBadge.setForeground(UiStyles.ACCENT_BLUE_HOVER);
        stepBadge.setOpaque(true);
        stepBadge.setBackground(UiStyles.CHIP_BG);
        stepBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.CHIP_BORDER, 1, true),
                BorderFactory.createEmptyBorder(5, 11, 5, 11)
        ));
        titleRow.add(titleBlock, BorderLayout.CENTER);
        titleRow.add(stepBadge, BorderLayout.EAST);

        JPanel progress = new JPanel(new GridLayout(1, 3, 8, 0));
        progress.setOpaque(false);
        progress.add(progressSegment(UiStyles.BORDER_SUBTLE));
        progress.add(progressSegment(UiStyles.ACCENT_BLUE));
        progress.add(progressSegment(UiStyles.BORDER_SUBTLE));

        header.add(titleRow, BorderLayout.NORTH);
        header.add(progress, BorderLayout.SOUTH);
        return header;
    }

    private JPanel progressSegment(Color color) {
        JPanel segment = new JPanel();
        segment.setOpaque(true);
        segment.setBackground(color);
        segment.setPreferredSize(new Dimension(1, 5));
        return segment;
    }

    private JPanel buildFormContent() {
        JPanel content = new JPanel();
        content.setBackground(UiStyles.CARD_BG);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JSeparator divider = new JSeparator();
        divider.setForeground(UiStyles.BORDER_SUBTLE);
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        JLabel requesterLabel = fieldLabel("Requester Name *");
        JPanel requesterRow = buildRequesterField();
        JLabel requesterHint = helperLabel("Enter your name so the administrator can identify the borrower.");

        JPanel twoColumns = new JPanel(new GridLayout(1, 2, 18, 0));
        twoColumns.setOpaque(false);
        twoColumns.add(buildRoomField());
        twoColumns.add(buildDateField());
        twoColumns.setAlignmentX(Component.LEFT_ALIGNMENT);
        twoColumns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));

        content.add(divider);
        content.add(Box.createVerticalStrut(8));
        content.add(requesterLabel);
        content.add(Box.createVerticalStrut(4));
        content.add(requesterRow);
        content.add(Box.createVerticalStrut(3));
        content.add(requesterHint);
        content.add(Box.createVerticalStrut(10));
        content.add(twoColumns);
        content.add(Box.createVerticalStrut(10));
        content.add(buildReturnCallout());
        return content;
    }

    private JPanel buildRequesterField() {
        JPanel row = new JPanel(new BorderLayout(9, 0));
        row.setBackground(Color.WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)
        ));
        row.setPreferredSize(new Dimension(400, 40));
        row.setMinimumSize(new Dimension(0, 40));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        requesterField.setFont(UiStyles.FONT_LABEL);
        requesterField.setForeground(UiStyles.TEXT_PRIMARY);
        requesterField.setBackground(Color.WHITE);
        requesterField.setCaretColor(UiStyles.ACCENT_BLUE);
        requesterField.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        requesterField.setPreferredSize(new Dimension(200, 38));
        row.add(new UserIcon(), BorderLayout.WEST);
        row.add(requesterField, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildRoomField() {
        JPanel column = fieldColumn("Room / Laboratory *");
        UiStyles.styleComboBox(roomLabField);
        roomLabField.setBackground(Color.WHITE);
        roomLabField.setPreferredSize(new Dimension(260, 38));
        column.add(roomLabField, BorderLayout.CENTER);
        return column;
    }

    private JPanel buildDateField() {
        JPanel column = fieldColumn("Borrow Date *");
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        borrowDateField.setText(DATE_FORMAT.format(borrowDate));
        borrowDateField.setEditable(false);
        borrowDateField.setFont(UiStyles.FONT_LABEL);
        borrowDateField.setForeground(UiStyles.TEXT_PRIMARY);
        borrowDateField.setBackground(Color.WHITE);
        borrowDateField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));
        JButton chooseDate = new JButton(new CalendarIcon());
        chooseDate.setToolTipText("Choose borrow date");
        chooseDate.setPreferredSize(new Dimension(40, 38));
        chooseDate.setBackground(Color.WHITE);
        chooseDate.setForeground(UiStyles.ACCENT_BLUE_HOVER);
        chooseDate.setFocusPainted(false);
        chooseDate.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chooseDate.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
        chooseDate.addActionListener(e -> chooseBorrowDate());
        row.add(borrowDateField, BorderLayout.CENTER);
        row.add(chooseDate, BorderLayout.EAST);
        column.add(row, BorderLayout.CENTER);
        return column;
    }

    private JPanel fieldColumn(String labelText) {
        JPanel column = new JPanel(new BorderLayout(0, 5));
        column.setOpaque(false);
        JLabel label = fieldLabel(labelText);
        column.add(label, BorderLayout.NORTH);
        return column;
    }

    private JPanel buildReturnCallout() {
        JPanel callout = new JPanel(new BorderLayout(12, 0));
        callout.setOpaque(false);
        callout.setBackground(UiStyles.CHIP_BG);
        callout.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(UiStyles.CHIP_BG, UiStyles.CHIP_BORDER, 14),
                BorderFactory.createEmptyBorder(8, 13, 8, 13)
        ));
        callout.setAlignmentX(Component.LEFT_ALIGNMENT);
        callout.setPreferredSize(new Dimension(500, 60));
        callout.setMinimumSize(new Dimension(0, 60));
        callout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        JPanel text = new JPanel(new BorderLayout(0, 3));
        text.setOpaque(false);
        JLabel title = new JLabel("Return Schedule");
        title.setFont(UiStyles.FONT_BOLD);
        title.setForeground(UiStyles.TEXT_PRIMARY);
        JLabel message = new JLabel(
                "<html>The return date will be assigned by the administrator after your request has been reviewed.</html>"
        );
        message.setFont(UiStyles.FONT_SMALL);
        message.setForeground(UiStyles.TEXT_SECONDARY);
        text.add(title, BorderLayout.NORTH);
        text.add(message, BorderLayout.CENTER);
        callout.add(new InfoIcon(), BorderLayout.WEST);
        callout.add(text, BorderLayout.CENTER);
        return callout;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiStyles.BORDER_SUBTLE));
        JButton back = new JButton("<- Back");
        UiStyles.styleSecondaryButton(back);
        back.addActionListener(e -> onBack.run());
        UiStyles.stylePrimaryButton(continueButton);
        continueButton.addActionListener(e -> {
            if (hasValidDetails()) {
                onContinue.run();
            }
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        right.setOpaque(false);
        right.add(continueButton);
        actions.add(back, BorderLayout.WEST);
        actions.add(right, BorderLayout.EAST);
        return actions;
    }

    private void installListeners() {
        requesterField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateValidation();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateValidation();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateValidation();
            }
        });
        roomLabField.addActionListener(e -> updateValidation());
    }

    private void updateValidation() {
        continueButton.setEnabled(hasValidDetails());
        onChange.run();
    }

    private void chooseBorrowDate() {
        LocalDate picked = CalendarDatePicker.pickDate(
                this,
                borrowDate,
                LocalDate.now(),
                "Select Borrow Date"
        );
        if (picked == null) {
            return;
        }
        borrowDate = picked;
        borrowDateField.setText(DATE_FORMAT.format(picked));
        updateValidation();
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyles.FONT_BOLD);
        label.setForeground(UiStyles.TEXT_SECONDARY);
        return label;
    }

    private JLabel helperLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiStyles.FONT_SMALL);
        label.setForeground(UiStyles.TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static final class UserIcon extends JComponent {
        private UserIcon() {
            setPreferredSize(new Dimension(18, 18));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.5f));
            int centerY = getHeight() / 2;
            g2.draw(new Ellipse2D.Float(6, centerY - 7, 6, 6));
            g2.draw(new java.awt.geom.Arc2D.Float(3, centerY, 12, 9, 0, 180, java.awt.geom.Arc2D.OPEN));
            g2.dispose();
        }
    }

    private static final class CalendarIcon extends JComponent implements Icon {
        private CalendarIcon() {
            setPreferredSize(new Dimension(18, 18));
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            paintCalendar(graphics, x, y);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintCalendar(graphics, 0, 0);
        }

        private void paintCalendar(Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(UiStyles.ACCENT_BLUE_HOVER);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(2, 3, 14, 13, 3, 3);
            g2.drawLine(2, 7, 16, 7);
            g2.drawLine(6, 1, 6, 5);
            g2.drawLine(12, 1, 12, 5);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }

    private static final class InfoIcon extends JComponent {
        private InfoIcon() {
            setPreferredSize(new Dimension(24, 24));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int diameter = Math.min(24, Math.min(getWidth(), getHeight()));
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;
            int centerX = x + diameter / 2;
            int centerY = y + diameter / 2;
            g2.setColor(UiStyles.ACCENT_BLUE);
            g2.fillOval(x, y, diameter, diameter);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 15));
            FontMetrics metrics = g2.getFontMetrics();
            String info = "i";
            int baseline = centerY + (metrics.getAscent() - metrics.getDescent()) / 2;
            g2.drawString(info, centerX - metrics.stringWidth(info) / 2, baseline);
            g2.dispose();
        }
    }
}

record RequestDetails(String requesterName, String roomLab, LocalDate borrowDate) {
}
