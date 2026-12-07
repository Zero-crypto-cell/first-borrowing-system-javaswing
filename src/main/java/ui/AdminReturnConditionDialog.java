package ui;

import model.BorrowRequest.ReturnCondition;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

final class AdminReturnConditionDialog extends JDialog {
    record ReturnDetails(ReturnCondition condition, String note) {
    }

    private final int requestId;
    private final JTextArea noteArea = new PlaceholderTextArea("Add details about the item's condition");
    private final JLabel noteCounter = new JLabel("0 / 255");
    private final JLabel noteLabel = new JLabel("Note");
    private final JLabel optionalLabel = new JLabel("(optional)");
    private final JLabel helper = new JLabel("A note is required if the item is damaged or missing parts.");
    private final JButton confirmButton = new JButton("Confirm return");
    private final ButtonGroup conditions = new ButtonGroup();
    private JToggleButton goodButton;
    private JToggleButton damagedButton;
    private JToggleButton missingPartsButton;
    private boolean confirmed;

    private AdminReturnConditionDialog(Component parent, int requestId) {
        super(SwingUtilities.getWindowAncestor(parent), "Record return", ModalityType.APPLICATION_MODAL);
        this.requestId = requestId;
        setUndecorated(true);
        setBackground(UiStyles.APP_BG);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.setBorder(UiStyles.roundedCardBorder(Color.WHITE, new Color(229, 231, 235), 16));
        content.add(buildHeader(), BorderLayout.NORTH);
        content.add(buildBody(), BorderLayout.CENTER);
        content.add(buildFooter(), BorderLayout.SOUTH);
        setContentPane(content);

        getRootPane().setDefaultButton(confirmButton);
        getRootPane().registerKeyboardAction(
                event -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        pack();
        setSize(520, getPreferredSize().height);
        applyRoundedWindowShape();
        setLocationRelativeTo(parent);
    }

    static ReturnDetails showDialog(Component parent, int requestId) {
        AdminReturnConditionDialog dialog = new AdminReturnConditionDialog(parent, requestId);
        dialog.setVisible(true);
        return dialog.confirmed
                ? new ReturnDetails(dialog.selectedCondition(), dialog.noteArea.getText().trim())
                : null;
    }

    private JPanel buildHeader() {
        JPanel titleBlock = new JPanel();
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Record return");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Request #" + requestId + " · check the item before confirming.");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(new Color(107, 114, 128));
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(4));
        titleBlock.add(subtitle);

        JButton close = new JButton("X");
        close.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        close.setForeground(UiStyles.TEXT_SECONDARY);
        close.setBackground(Color.WHITE);
        close.setFocusPainted(false);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setPreferredSize(new Dimension(44, 44));
        close.setBorder(BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true));
        close.getAccessibleContext().setAccessibleName("Cancel and close");
        close.addActionListener(event -> dispose());

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(
                20, UiStyles.DIALOG_PADDING, 16, UiStyles.DIALOG_PADDING
        ));
        header.add(titleBlock, BorderLayout.CENTER);
        header.add(close, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(
                UiStyles.SPACE_4, UiStyles.DIALOG_PADDING,
                UiStyles.DIALOG_PADDING, UiStyles.DIALOG_PADDING
        ));

        JLabel conditionLabel = new JLabel("Condition on return");
        conditionLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        conditionLabel.setForeground(UiStyles.TEXT_PRIMARY);
        conditionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(conditionLabel);
        body.add(Box.createVerticalStrut(8));

        JPanel optionRow = new JPanel(new GridLayout(1, 3, 8, 0));
        optionRow.setOpaque(false);
        goodButton = createConditionButton("Good", ReturnCondition.GOOD);
        damagedButton = createConditionButton("Damaged", ReturnCondition.DAMAGED);
        missingPartsButton = createConditionButton("Missing parts", ReturnCondition.MISSING_PARTS);
        goodButton.setSelected(true);
        optionRow.add(goodButton);
        optionRow.add(damagedButton);
        optionRow.add(missingPartsButton);
        optionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        optionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        body.add(optionRow);
        body.add(Box.createVerticalStrut(18));

        JPanel noteHeader = new JPanel(new BorderLayout());
        noteHeader.setOpaque(false);
        JPanel noteLabelGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        noteLabelGroup.setOpaque(false);
        noteLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        noteLabel.setForeground(UiStyles.TEXT_PRIMARY);
        optionalLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        optionalLabel.setForeground(new Color(107, 114, 128));
        noteLabelGroup.add(noteLabel);
        noteLabelGroup.add(optionalLabel);
        noteCounter.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        noteCounter.setForeground(new Color(107, 114, 128));
        noteHeader.add(noteLabelGroup, BorderLayout.WEST);
        noteHeader.add(noteCounter, BorderLayout.EAST);
        noteHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(noteHeader);
        body.add(Box.createVerticalStrut(6));

        noteArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        noteArea.setForeground(UiStyles.TEXT_PRIMARY);
        noteArea.setBackground(Color.WHITE);
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        noteArea.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        ((AbstractDocument) noteArea.getDocument()).setDocumentFilter(new NoteLengthFilter(255));
        JScrollPane noteScroll = new JScrollPane(noteArea);
        noteScroll.setPreferredSize(new Dimension(0, 104));
        noteScroll.setMinimumSize(new Dimension(0, 104));
        noteScroll.setBorder(new ReturnNoteBorder(false));
        noteScroll.setOpaque(false);
        noteScroll.setViewportBorder(BorderFactory.createEmptyBorder());
        noteScroll.getViewport().setOpaque(false);
        noteScroll.getViewport().setBackground(Color.WHITE);
        noteScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        noteScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        noteScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        noteScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        body.add(noteScroll);
        body.add(Box.createVerticalStrut(8));

        helper.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        helper.setForeground(new Color(107, 114, 128));
        helper.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(helper);

        Runnable updateValidation = () -> {
            ReturnCondition condition = selectedCondition();
            boolean noteRequired = condition != ReturnCondition.GOOD;
            boolean missingNote = noteRequired && noteArea.getText().trim().isEmpty();
            optionalLabel.setVisible(!noteRequired);
            helper.setForeground(missingNote ? new Color(185, 28, 28) : new Color(107, 114, 128));
            noteScroll.setBorder(new ReturnNoteBorder(missingNote));
            confirmButton.setEnabled(!missingNote);
            noteCounter.setText(noteArea.getDocument().getLength() + " / 255");
        };
        goodButton.addActionListener(event -> updateValidation.run());
        damagedButton.addActionListener(event -> updateValidation.run());
        missingPartsButton.addActionListener(event -> updateValidation.run());
        bindEnterToConfirm(goodButton);
        bindEnterToConfirm(damagedButton);
        bindEnterToConfirm(missingPartsButton);
        bindEnterToConfirm(noteArea);
        noteArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateValidation.run();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateValidation.run();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateValidation.run();
            }
        });
        updateValidation.run();

        return body;
    }

    private JToggleButton createConditionButton(String label, ReturnCondition condition) {
        ConditionOptionButton button = new ConditionOptionButton(label, condition);
        button.setPreferredSize(new Dimension(0, 56));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setIcon(new ConditionIcon(button));
        button.setIconTextGap(7);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        button.setBorder(new ConditionOptionBorder(button));
        button.getAccessibleContext().setAccessibleName(label);
        button.getAccessibleContext().setAccessibleDescription("Select " + label + " return condition");
        button.addActionListener(event -> button.repaint());
        conditions.add(button);
        return button;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setBackground(new Color(249, 250, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(229, 231, 235)),
                BorderFactory.createEmptyBorder(16, 28, 16, 28)
        ));
        JButton cancel = new JButton("Cancel");
        cancel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        cancel.setForeground(UiStyles.TEXT_PRIMARY);
        cancel.setBackground(Color.WHITE);
        cancel.setFocusPainted(false);
        cancel.setPreferredSize(new Dimension(96, 44));
        cancel.setBorder(BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true));
        cancel.addActionListener(event -> dispose());

        confirmButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        confirmButton.setForeground(Color.WHITE);
        confirmButton.setBackground(UiStyles.ACCENT_BLUE_HOVER);
        confirmButton.setFocusPainted(false);
        confirmButton.setPreferredSize(new Dimension(158, 44));
        confirmButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.ACCENT_BLUE_HOVER, 1, true),
                BorderFactory.createEmptyBorder(0, 14, 0, 14)
        ));
        confirmButton.addActionListener(event -> {
            confirmed = true;
            dispose();
        });
        footer.add(cancel);
        footer.add(confirmButton);
        return footer;
    }

    private void applyRoundedWindowShape() {
        GraphicsConfiguration configuration = getGraphicsConfiguration();
        if (configuration != null && configuration.getDevice().isWindowTranslucencySupported(
                GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT
        )) {
            setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
        }
    }

    private ReturnCondition selectedCondition() {
        if (damagedButton != null && damagedButton.isSelected()) {
            return ReturnCondition.DAMAGED;
        }
        if (missingPartsButton != null && missingPartsButton.isSelected()) {
            return ReturnCondition.MISSING_PARTS;
        }
        return ReturnCondition.GOOD;
    }

    private void bindEnterToConfirm(JComponent component) {
        component.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "confirm-return");
        component.getActionMap().put("confirm-return", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                confirmButton.doClick();
            }
        });
    }

    private static final class PlaceholderTextArea extends JTextArea {
        private final String placeholder;

        private PlaceholderTextArea(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setColor(new Color(156, 163, 175));
                g2.setFont(getFont());
                Insets insets = getInsets();
                FontMetrics metrics = g2.getFontMetrics();
                g2.drawString(placeholder, insets.left, insets.top + metrics.getAscent());
                g2.dispose();
            }
        }
    }

    private static final class NoteLengthFilter extends DocumentFilter {
        private final int limit;

        private NoteLengthFilter(int limit) {
            this.limit = limit;
        }

        @Override
        public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
                throws BadLocationException {
            replace(bypass, offset, 0, text, attributes);
        }

        @Override
        public void replace(
                FilterBypass bypass, int offset, int length, String text, AttributeSet attributes
        ) throws BadLocationException {
            String replacement = text == null ? "" : text;
            int resultingLength = bypass.getDocument().getLength() - length + replacement.length();
            if (resultingLength <= limit) {
                super.replace(bypass, offset, length, replacement, attributes);
            }
        }
    }

    private static final class ConditionOptionButton extends JToggleButton {
        private final ReturnCondition condition;

        private ConditionOptionButton(String text, ReturnCondition condition) {
            super(text);
            this.condition = condition;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Color fill = isSelected()
                    ? condition == ReturnCondition.GOOD ? new Color(240, 253, 244) : new Color(255, 251, 235)
                    : Color.WHITE;
            setForeground(isSelected()
                    ? condition == ReturnCondition.GOOD ? new Color(21, 128, 61) : new Color(146, 64, 14)
                    : UiStyles.TEXT_PRIMARY);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class ConditionOptionBorder extends AbstractBorder {
        private final ConditionOptionButton button;

        private ConditionOptionBorder(ConditionOptionButton button) {
            this.button = button;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color color = button.isSelected()
                    ? button.condition == ReturnCondition.GOOD ? new Color(21, 128, 61) : new Color(180, 83, 9)
                    : new Color(209, 213, 219);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(button.isSelected() ? 2f : 1f));
            float inset = button.isSelected() ? 1f : 0.5f;
            g2.draw(new RoundRectangle2D.Float(
                    x + inset, y + inset, width - inset * 2 - 1, height - inset * 2 - 1, 10, 10
            ));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(0, 8, 0, 8);
        }
    }

    private static final class ConditionIcon implements Icon {
        private final ConditionOptionButton button;

        private ConditionIcon(ConditionOptionButton button) {
            this.button = button;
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
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean selected = button.isSelected();
            if (!selected) {
                g2.setColor(new Color(156, 163, 175));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(x + 2, y + 2, 14, 14);
            } else if (button.condition == ReturnCondition.GOOD) {
                g2.setColor(new Color(21, 128, 61));
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x + 3, y + 9, x + 7, y + 13);
                g2.drawLine(x + 7, y + 13, x + 15, y + 4);
            } else {
                g2.setColor(new Color(180, 83, 9));
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D triangle = new Path2D.Float();
                triangle.moveTo(x + 9, y + 2);
                triangle.lineTo(x + 16, y + 15);
                triangle.lineTo(x + 2, y + 15);
                triangle.closePath();
                g2.draw(triangle);
                g2.drawLine(x + 9, y + 6, x + 9, y + 10);
                g2.fillOval(x + 8, y + 12, 2, 2);
            }
            g2.dispose();
        }
    }

    private static final class ReturnNoteBorder extends AbstractBorder {
        private final boolean invalid;

        private ReturnNoteBorder(boolean invalid) {
            this.invalid = invalid;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(invalid ? new Color(185, 28, 28) : new Color(156, 163, 175));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, width - 2, height - 2, 8, 8));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 12, 1, 12);
        }
    }
}
