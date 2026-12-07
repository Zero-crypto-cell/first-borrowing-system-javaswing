package ui;

import model.Item;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class BorrowRequestDetailsPanel extends JPanel {
    private static final Color BLUE = new Color(0x1D4ED8);
    private static final Color PALE_BLUE = new Color(0xEFF6FF);
    private static final Color BORDER = new Color(0xE5E7EB);
    private static final Color MUTED = new Color(0x4B5563);
    private static final Color RED = new Color(0xB91C1C);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final List<String> ROOMS = List.of(
            "Select a room",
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
    private final PlaceholderField requesterField = new PlaceholderField("e.g. Juan Dela Cruz");
    private final JComboBox<String> roomLabField = new JComboBox<>(ROOMS.toArray(String[]::new));
    private final JTextField borrowDateField = new JTextField();
    private final JLabel requesterError = errorLabel();
    private final JLabel roomError = errorLabel();
    private final JButton continueButton = new PrimaryButton("Continue to review");
    private final JButton chooseDateButton = new JButton(new CalendarIcon());
    private final JPanel requesterInput = new JPanel(new BorderLayout());
    private final JPanel roomInput = new JPanel(new BorderLayout());
    private final JPanel dateInput = new JPanel(new BorderLayout());
    private final JLabel itemName = new JLabel("Select an item");
    private final CategoryPill itemCategory = new CategoryPill();
    private final JLabel quantityValue = new JLabel("0 units");
    private LocalDate borrowDate = LocalDate.now();
    private boolean requesterTouched;
    private boolean roomTouched;

    BorrowRequestDetailsPanel(Runnable onChange, Runnable onBack, Runnable onContinue) {
        super(new BorderLayout());
        this.onChange = onChange;
        this.onBack = onBack;
        this.onContinue = onContinue;
        setBackground(new Color(0xF3F4F6));
        setOpaque(true);

        add(buildContent(), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);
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
        requesterTouched = false;
        roomTouched = false;
        updateValidation();
    }

    void setSelection(Item item, int quantity) {
        itemName.setText(item == null ? "Select an item" : item.getName());
        itemCategory.setText(item == null ? "" : item.getCategory());
        itemCategory.setVisible(item != null);
        quantityValue.setText(quantity + (quantity == 1 ? " unit" : " units"));
    }

    void onStepOpened() {
        SwingUtilities.invokeLater(() -> requesterField.requestFocusInWindow());
    }

    private JComponent buildContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 1;
        left.weighty = 0;
        left.fill = GridBagConstraints.HORIZONTAL;
        left.anchor = GridBagConstraints.NORTHWEST;
        left.insets = new Insets(0, 0, 0, 20);
        content.add(buildFormCard(), left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 0;
        right.weighty = 0;
        right.fill = GridBagConstraints.HORIZONTAL;
        right.anchor = GridBagConstraints.NORTH;
        content.add(buildItemCard(), right);
        return content;
    }

    private JPanel buildFormCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, BORDER, 12),
                BorderFactory.createEmptyBorder(28, 28, 28, 28)
        ));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        JLabel title = new JLabel("Request details");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(new Color(0x111827));
        c.gridy = 0;
        c.insets = new Insets(0, 0, 4, 0);
        card.add(title, c);

        JLabel subtitle = new JLabel("Tell us who is borrowing and where the item will be used.");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(MUTED);
        c.gridy++;
        c.insets = new Insets(0, 0, 20, 0);
        card.add(subtitle, c);

        JPanel requesterGroup = buildRequesterGroup();
        c.gridy++;
        c.insets = new Insets(0, 0, 18, 0);
        card.add(requesterGroup, c);

        JPanel twoColumns = new JPanel(new GridLayout(1, 2, 16, 0));
        twoColumns.setOpaque(false);
        twoColumns.add(buildRoomGroup());
        twoColumns.add(buildDateGroup());
        c.gridy++;
        c.insets = new Insets(0, 0, 20, 0);
        card.add(twoColumns, c);

        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(buildReturnCallout(), c);
        return card;
    }

    private JPanel buildRequesterGroup() {
        JPanel group = fieldGroup("Your name");
        configureField(requesterField);
        requesterInput.setOpaque(true);
        requesterInput.setBackground(Color.WHITE);
        requesterInput.add(requesterField, BorderLayout.CENTER);
        group.add(requesterInput);
        group.add(Box.createVerticalStrut(5));

        JLabel hint = new JLabel("So the admin knows who to hand the item to.");
        hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        hint.setForeground(MUTED);
        group.add(hint);
        group.add(Box.createVerticalStrut(3));
        group.add(requesterError);
        return group;
    }

    private JPanel buildRoomGroup() {
        JPanel group = fieldGroup("Room / laboratory");
        roomLabField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        roomLabField.setForeground(new Color(0x111827));
        roomLabField.setBackground(Color.WHITE);
        roomLabField.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        roomLabField.setFocusable(true);
        roomLabField.setPreferredSize(new Dimension(200, 46));
        roomLabField.setMaximumRowCount(8);
        roomInput.setOpaque(true);
        roomInput.setBackground(Color.WHITE);
        roomInput.add(roomLabField, BorderLayout.CENTER);
        group.add(roomInput);
        group.add(Box.createVerticalStrut(5));
        group.add(roomError);
        return group;
    }

    private JPanel buildDateGroup() {
        JPanel group = fieldGroup("Borrow date");
        borrowDateField.setText(DATE_FORMAT.format(borrowDate));
        borrowDateField.setEditable(false);
        borrowDateField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        borrowDateField.setForeground(new Color(0x111827));
        borrowDateField.setOpaque(false);
        borrowDateField.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));
        borrowDateField.setToolTipText("Choose the date you will borrow the item");

        chooseDateButton.setToolTipText("Choose borrow date");
        chooseDateButton.setPreferredSize(new Dimension(44, 46));
        chooseDateButton.setContentAreaFilled(false);
        chooseDateButton.setFocusPainted(false);
        chooseDateButton.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        chooseDateButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chooseDateButton.addActionListener(event -> chooseBorrowDate());

        dateInput.setOpaque(true);
        dateInput.setBackground(Color.WHITE);
        dateInput.setBorder(new RoundedBorder(new Color(0x9CA3AF), 8));
        dateInput.add(borrowDateField, BorderLayout.CENTER);
        dateInput.add(chooseDateButton, BorderLayout.EAST);
        group.add(dateInput);
        group.add(Box.createVerticalStrut(5));
        JLabel spacer = new JLabel(" ");
        spacer.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        group.add(spacer);
        installFocusBorder(borrowDateField, dateInput, false);
        installFocusBorder(chooseDateButton, dateInput, false);
        bindEnter(borrowDateField);
        return group;
    }

    private JPanel fieldGroup(String labelText) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(labelText);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(new Color(0x111827));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(label);
        group.add(Box.createVerticalStrut(6));
        return group;
    }

    private JPanel buildReturnCallout() {
        JPanel callout = new JPanel(new BorderLayout(10, 0));
        callout.setOpaque(true);
        callout.setBackground(PALE_BLUE);
        callout.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(PALE_BLUE, 8),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        callout.add(new InfoIcon(), BorderLayout.WEST);
        JLabel message = new JLabel(
                "<html><b>Return date:</b> the administrator will set it when your request is approved.</html>"
        );
        message.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        message.setForeground(new Color(0x1E3A8A));
        callout.add(message, BorderLayout.CENTER);
        return callout;
    }

    private JPanel buildItemCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, BORDER, 12),
                BorderFactory.createEmptyBorder(
                        UiStyles.CARD_PADDING, UiStyles.CARD_PADDING,
                        UiStyles.CARD_PADDING, UiStyles.CARD_PADDING
                )
        ));
        JLabel caption = new JLabel("Your item");
        caption.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        caption.setForeground(MUTED);
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(caption);
        card.add(Box.createVerticalStrut(7));

        itemName.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        itemName.setForeground(new Color(0x111827));
        itemName.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(itemName);
        card.add(Box.createVerticalStrut(7));

        itemCategory.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        itemCategory.setForeground(new Color(0x1E40AF));
        itemCategory.setBackground(new Color(0xDBEAFE));
        itemCategory.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        itemCategory.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(itemCategory);
        card.add(Box.createVerticalStrut(14));

        JPanel quantityRow = new JPanel(new BorderLayout());
        quantityRow.setOpaque(false);
        quantityRow.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));
        quantityRow.setPreferredSize(new Dimension(280, 38));
        quantityRow.setMinimumSize(new Dimension(1, 38));
        quantityRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        JLabel quantityLabel = new JLabel("Quantity");
        quantityLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        quantityLabel.setForeground(MUTED);
        quantityValue.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        quantityValue.setForeground(new Color(0x111827));
        quantityRow.add(quantityLabel, BorderLayout.WEST);
        quantityRow.add(quantityValue, BorderLayout.EAST);
        quantityRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(quantityRow);
        card.add(Box.createVerticalStrut(14));

        JButton changeItemButton = new JButton("Change item");
        changeItemButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        changeItemButton.setForeground(new Color(0x111827));
        changeItemButton.setBackground(Color.WHITE);
        changeItemButton.setOpaque(true);
        changeItemButton.setFocusPainted(false);
        changeItemButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        changeItemButton.setPreferredSize(new Dimension(280, 44));
        changeItemButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        changeItemButton.setBorder(new FocusOutlineBorder(new RoundedBorder(new Color(0xD1D5DB), 8)));
        changeItemButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        changeItemButton.addActionListener(event -> onBack.run());
        card.add(changeItemButton);
        card.setPreferredSize(new Dimension(320, card.getPreferredSize().height));
        card.setMinimumSize(new Dimension(280, card.getMinimumSize().height));
        card.setMaximumSize(new Dimension(320, Integer.MAX_VALUE));
        return card;
    }

    private JPanel buildActionBar() {
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(true);
        actions.setBackground(Color.WHITE);
        actions.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(14, 28, 14, 28)
        ));

        JButton backButton = new JButton("Back");
        backButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        backButton.setForeground(new Color(0x111827));
        backButton.setBackground(Color.WHITE);
        backButton.setOpaque(true);
        backButton.setFocusPainted(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.setPreferredSize(new Dimension(90, 44));
        backButton.setBorder(new FocusOutlineBorder(new RoundedBorder(new Color(0xD1D5DB), 8)));
        backButton.addActionListener(event -> onBack.run());

        continueButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        continueButton.setForeground(Color.WHITE);
        continueButton.setPreferredSize(new Dimension(196, 44));
        continueButton.setBorder(new FocusOutlineBorder(new RoundedBorder(BLUE, 8)));
        continueButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        continueButton.addActionListener(event -> {
            if (hasValidDetails()) {
                onContinue.run();
            } else {
                showValidationErrors();
            }
        });

        actions.add(backButton, BorderLayout.WEST);
        actions.add(continueButton, BorderLayout.EAST);
        return actions;
    }

    private void installListeners() {
        requesterField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                requesterTouched = true;
                updateValidation();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                requesterTouched = true;
                updateValidation();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                requesterTouched = true;
                updateValidation();
            }
        });
        requesterField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                requesterTouched = true;
                updateValidation();
            }
        });
        roomLabField.addActionListener(event -> {
            roomTouched = true;
            updateValidation();
        });
        roomLabField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                roomTouched = true;
                updateValidation();
            }
        });
        installFocusBorder(requesterField, requesterInput, true);
        installFocusBorder(roomLabField, roomInput, true);
        bindEnter(roomLabField);
    }

    private void updateValidation() {
        boolean validName = !requesterField.getText().isBlank();
        boolean validRoom = roomLabField.getSelectedIndex() > 0;
        requesterError.setText(requesterTouched && !validName ? "Your name is required." : " ");
        roomError.setText(roomTouched && !validRoom ? "Select a room or laboratory." : " ");
        refreshFieldBorder(requesterField, requesterInput);
        refreshFieldBorder(roomLabField, roomInput);
        continueButton.setEnabled(hasValidDetails());
        onChange.run();
    }

    private void showValidationErrors() {
        requesterTouched = true;
        roomTouched = true;
        updateValidation();
    }

    private void installFocusBorder(JComponent field, JPanel wrapper, boolean validateAfterFocus) {
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                refreshFieldBorder(field, wrapper);
            }

            @Override
            public void focusLost(FocusEvent event) {
                if (validateAfterFocus && field == requesterField) {
                    requesterTouched = true;
                }
                if (validateAfterFocus && field == roomLabField) {
                    roomTouched = true;
                }
                refreshFieldBorder(field, wrapper);
                if (validateAfterFocus) {
                    updateValidation();
                }
            }
        });
    }

    private void refreshFieldBorder(JComponent field, JPanel wrapper) {
        boolean invalid = field == requesterField && requesterTouched && requesterField.getText().isBlank()
                || field == roomLabField && roomTouched && roomLabField.getSelectedIndex() == 0;
        Color color = invalid ? RED : field.hasFocus() ? BLUE : new Color(0x9CA3AF);
        wrapper.setBorder(new RoundedBorder(color, 8, field.hasFocus() ? 2f : 1f));
    }

    private void bindEnter(JComponent field) {
        field.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "continue-to-review");
        field.getActionMap().put("continue-to-review", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                if (hasValidDetails()) {
                    onContinue.run();
                } else {
                    showValidationErrors();
                }
            }
        });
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

    private void configureField(JTextField field) {
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        field.setForeground(new Color(0x111827));
        field.setCaretColor(BLUE);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        field.setPreferredSize(new Dimension(240, 46));
    }

    private static JLabel errorLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        label.setForeground(RED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setPreferredSize(new Dimension(1, 16));
        label.setMinimumSize(new Dimension(1, 16));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));
        return label;
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(new Color(0x111827));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static final class PlaceholderField extends JTextField {
        private final String placeholder;

        private PlaceholderField(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(new Color(0x6B7280));
                g.setFont(getFont());
                Insets insets = getInsets();
                g.drawString(placeholder, insets.left, getHeight() / 2 + g.getFontMetrics().getAscent() / 2 - 2);
                g.dispose();
            }
        }
    }

    private static final class CategoryPill extends JLabel {
        private CategoryPill() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;
        private final float strokeWidth;

        private RoundedBorder(Color color, int radius) {
            this(color, radius, 1f);
        }

        private RoundedBorder(Color color, int radius, float strokeWidth) {
            this.color = color;
            this.radius = radius;
            this.strokeWidth = strokeWidth;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(strokeWidth));
            float inset = strokeWidth / 2f;
            g.draw(new RoundRectangle2D.Float(
                    x + inset,
                    y + inset,
                    width - strokeWidth,
                    height - strokeWidth,
                    radius,
                    radius
            ));
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            int inset = (int) Math.ceil(strokeWidth);
            return new Insets(inset, inset, inset, inset);
        }
    }

    private static final class FocusOutlineBorder extends AbstractBorder {
        private final Border delegate;

        private FocusOutlineBorder(Border delegate) {
            this.delegate = delegate;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            if (delegate != null) {
                delegate.paintBorder(component, graphics, x, y, width, height);
            }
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
            return delegate == null ? new Insets(2, 2, 2, 2) : delegate.getBorderInsets(component);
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

    private static final class CalendarIcon implements Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawRoundRect(2, 3, 16, 15, 3, 3);
            g.drawLine(2, 8, 18, 8);
            g.drawLine(6, 1, 6, 5);
            g.drawLine(14, 1, 14, 5);
            g.dispose();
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
            g.setStroke(new BasicStroke(1.6f));
            g.drawOval(2, 2, 16, 16);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString("i", (getWidth() - metrics.stringWidth("i")) / 2,
                    (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
            g.dispose();
        }
    }
}

record RequestDetails(String requesterName, String roomLab, LocalDate borrowDate) {
}
