package ui;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class AdminReturnDatePicker extends JDialog {
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SUMMARY_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH);
    private static final int[] QUICK_PICK_DAYS = {1, 3, 7, 14};
    private static final String[] QUICK_PICK_LABELS = {"Tomorrow", "3 days", "1 week", "2 weeks"};

    private final LocalDate minimumDate;
    private final List<JToggleButton> quickPickButtons = new ArrayList<>();
    private YearMonth visibleMonth;
    private LocalDate selectedDate;
    private boolean approved;
    private JLabel monthLabel;
    private JLabel summaryLabel;
    private JPanel daysGrid;
    private JButton previousMonthButton;

    private AdminReturnDatePicker(Component parent, LocalDate initialDate, LocalDate minimumDate) {
        super(SwingUtilities.getWindowAncestor(parent), "Set return date", ModalityType.APPLICATION_MODAL);
        this.minimumDate = minimumDate == null ? LocalDate.now() : minimumDate;
        this.selectedDate = initialDate == null ? LocalDate.now().plusWeeks(1) : initialDate;
        if (selectedDate.isBefore(this.minimumDate)) {
            selectedDate = this.minimumDate;
        }
        visibleMonth = YearMonth.from(selectedDate);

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

        getRootPane().setDefaultButton(approveButton);
        getRootPane().registerKeyboardAction(
                event -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        renderMonth();
        pack();
        setSize(440, getPreferredSize().height);
        applyRoundedWindowShape();
        setLocationRelativeTo(parent);
    }

    static LocalDate pickDate(Component parent, LocalDate initialDate, LocalDate minimumDate) {
        AdminReturnDatePicker dialog = new AdminReturnDatePicker(parent, initialDate, minimumDate);
        dialog.setVisible(true);
        return dialog.approved ? dialog.selectedDate : null;
    }

    private JButton approveButton;

    private JPanel buildHeader() {
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));
        JPanel titleBlock = new JPanel();
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Set return date");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Choose when this item is due back before approving.");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(new Color(107, 114, 128));
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(4));
        titleBlock.add(subtitle);

        JButton close = closeButton();
        close.addActionListener(event -> dispose());
        heading.add(titleBlock, BorderLayout.CENTER);
        heading.add(close, BorderLayout.EAST);
        return heading;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(4, 24, 16, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.CENTER;

        JPanel chips = buildQuickPicks();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 16, 0);
        body.add(chips, c);

        JPanel monthBar = buildMonthBar();
        c.gridy = 1;
        c.insets = new Insets(0, 0, 8, 0);
        body.add(monthBar, c);

        JPanel calendar = buildCalendar();
        c.gridy = 2;
        c.insets = new Insets(0, 0, 12, 0);
        body.add(calendar, c);

        summaryLabel = new JLabel();
        summaryLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        summaryLabel.setForeground(new Color(30, 58, 138));
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        summaryLabel.setOpaque(false);
        JPanel summary = new JPanel(new BorderLayout());
        summary.setOpaque(false);
        summary.setBorder(new SummaryBorder());
        summary.add(summaryLabel, BorderLayout.CENTER);
        c.gridy = 3;
        c.insets = new Insets(0, 0, 0, 0);
        body.add(summary, c);
        return body;
    }

    private JPanel buildQuickPicks() {
        JPanel chips = new JPanel(new GridLayout(1, 4, 8, 0));
        chips.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < QUICK_PICK_DAYS.length; i++) {
            int days = QUICK_PICK_DAYS[i];
            PillChip button = new PillChip(QUICK_PICK_LABELS[i]);
            button.setPreferredSize(new Dimension(84, 36));
            button.setSelected(selectedDate.equals(LocalDate.now().plusDays(days)));
            bindEnterToApprove(button);
            button.addActionListener(event -> {
                selectedDate = LocalDate.now().plusDays(days);
                visibleMonth = YearMonth.from(selectedDate);
                renderMonth();
            });
            group.add(button);
            quickPickButtons.add(button);
            chips.add(button);
        }
        return chips;
    }

    private JPanel buildMonthBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        previousMonthButton = monthButton(false);
        JButton next = monthButton(true);
        bindEnterToApprove(previousMonthButton);
        bindEnterToApprove(next);
        previousMonthButton.addActionListener(event -> {
            visibleMonth = visibleMonth.minusMonths(1);
            renderMonth();
        });
        next.addActionListener(event -> {
            visibleMonth = visibleMonth.plusMonths(1);
            renderMonth();
        });
        monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        monthLabel.setForeground(UiStyles.TEXT_PRIMARY);
        bar.add(previousMonthButton, BorderLayout.WEST);
        bar.add(monthLabel, BorderLayout.CENTER);
        bar.add(next, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildCalendar() {
        JPanel calendar = new JPanel(new BorderLayout(0, 6));
        calendar.setOpaque(false);
        JPanel weekdays = new JPanel(new GridLayout(1, 7, 4, 0));
        weekdays.setOpaque(false);
        for (DayOfWeek day : DayOfWeek.values()) {
            JLabel label = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), SwingConstants.CENTER);
            label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            label.setForeground(new Color(107, 114, 128));
            label.setPreferredSize(new Dimension(44, 20));
            weekdays.add(label);
        }
        daysGrid = new JPanel(new GridLayout(6, 7, 4, 4));
        daysGrid.setOpaque(false);
        calendar.add(weekdays, BorderLayout.NORTH);
        calendar.add(daysGrid, BorderLayout.CENTER);
        return calendar;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setBackground(new Color(249, 250, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(229, 231, 235)),
                BorderFactory.createEmptyBorder(16, 24, 16, 24)
        ));
        JButton cancel = new JButton("Cancel");
        styleSecondaryButton(cancel);
        cancel.addActionListener(event -> dispose());
        approveButton = new JButton("Approve request");
        stylePrimaryButton(approveButton);
        approveButton.addActionListener(event -> {
            approved = true;
            dispose();
        });
        footer.add(cancel);
        footer.add(approveButton);
        return footer;
    }

    private JButton monthButton(boolean next) {
        JButton button = new JButton(new MonthArrowIcon(next));
        button.setPreferredSize(new Dimension(44, 44));
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(new Color(229, 231, 235), 1, true));
        button.setToolTipText(next ? "Next month" : "Previous month");
        return button;
    }

    private void applyRoundedWindowShape() {
        GraphicsConfiguration configuration = getGraphicsConfiguration();
        if (configuration != null && configuration.getDevice().isWindowTranslucencySupported(
                GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT
        )) {
            setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
        }
    }

    private JButton closeButton() {
        JButton button = new JButton("X");
        button.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        button.setForeground(UiStyles.TEXT_SECONDARY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(44, 44));
        button.setBorder(BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true));
        button.getAccessibleContext().setAccessibleName("Cancel and close");
        return button;
    }

    private void renderMonth() {
        monthLabel.setText(visibleMonth.format(MONTH_FORMAT));
        previousMonthButton.setEnabled(visibleMonth.isAfter(YearMonth.from(minimumDate)));
        daysGrid.removeAll();

        LocalDate first = visibleMonth.atDay(1);
        int leading = first.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        for (int i = 0; i < leading; i++) {
            daysGrid.add(new JLabel());
        }
        for (int day = 1; day <= visibleMonth.lengthOfMonth(); day++) {
            LocalDate date = visibleMonth.atDay(day);
            daysGrid.add(createDayButton(date));
        }
        int total = leading + visibleMonth.lengthOfMonth();
        for (int i = total; i < 42; i++) {
            daysGrid.add(new JLabel());
        }

        updateQuickPickSelection();
        updateSummary();
        daysGrid.revalidate();
        daysGrid.repaint();
        focusVisibleDate();
    }

    private JButton createDayButton(LocalDate date) {
        boolean disabled = date.isBefore(minimumDate);
        CalendarDayButton button = new CalendarDayButton(String.valueOf(date.getDayOfMonth()));
        button.setPreferredSize(new Dimension(44, 44));
        button.setEnabled(!disabled);
        button.setFocusable(!disabled);
        button.setSelectedDate(date.equals(selectedDate));
        button.setToday(date.equals(LocalDate.now()));
        button.getAccessibleContext().setAccessibleName(date.format(SUMMARY_FORMAT));
        if (!disabled) {
            button.addActionListener(event -> selectDate(date, true));
            bindArrow(button, "LEFT", date.minusDays(1));
            bindArrow(button, "RIGHT", date.plusDays(1));
            bindArrow(button, "UP", date.minusDays(7));
            bindArrow(button, "DOWN", date.plusDays(7));
            button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "confirm-date");
            button.getActionMap().put("confirm-date", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    approveButton.doClick();
                }
            });
        }
        return button;
    }

    private void bindArrow(JComponent component, String key, LocalDate date) {
        String actionName = "move-to-" + key;
        component.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), actionName);
        component.getActionMap().put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                selectDate(date, false);
            }
        });
    }

    private void bindEnterToApprove(JComponent component) {
        component.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "confirm-date");
        component.getActionMap().put("confirm-date", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                approveButton.doClick();
            }
        });
    }

    private void selectDate(LocalDate date, boolean focusDate) {
        if (date.isBefore(minimumDate)) {
            return;
        }
        selectedDate = date;
        visibleMonth = YearMonth.from(date);
        renderMonth();
        if (focusDate) {
            requestFocusForDate(date);
        }
    }

    private void focusVisibleDate() {
        LocalDate focusDate = selectedDate;
        if (!YearMonth.from(focusDate).equals(visibleMonth)) {
            focusDate = visibleMonth.atDay(1);
            if (focusDate.isBefore(minimumDate)) {
                focusDate = minimumDate;
            }
        }
        requestFocusForDate(focusDate);
    }

    private void requestFocusForDate(LocalDate date) {
        int index = daysGrid.getComponentCount() == 0 ? -1 : daysGrid.getComponentCount();
        for (int i = 0; i < daysGrid.getComponentCount(); i++) {
            Component component = daysGrid.getComponent(i);
            if (component instanceof JButton button
                    && button.isEnabled()
                    && button.getText().equals(String.valueOf(date.getDayOfMonth()))) {
                index = i;
                break;
            }
        }
        if (index >= 0 && index < daysGrid.getComponentCount()) {
            Component button = daysGrid.getComponent(index);
            SwingUtilities.invokeLater(button::requestFocusInWindow);
        }
    }

    private void updateQuickPickSelection() {
        LocalDate today = LocalDate.now();
        for (int i = 0; i < quickPickButtons.size(); i++) {
            quickPickButtons.get(i).setSelected(selectedDate.equals(today.plusDays(QUICK_PICK_DAYS[i])));
        }
        quickPickButtons.forEach(AbstractButton::repaint);
    }

    private void updateSummary() {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), selectedDate);
        String relative = days == 0 ? "today" : "in " + days + (days == 1 ? " day" : " days");
        summaryLabel.setText("<html>Due back <b>" + selectedDate.format(SUMMARY_FORMAT)
                + "</b> &middot; " + relative + "</html>");
    }

    private void stylePrimaryButton(JButton button) {
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(UiStyles.ACCENT_BLUE_HOVER);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(150, 44));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.ACCENT_BLUE_HOVER, 1, true),
                BorderFactory.createEmptyBorder(0, 14, 0, 14)
        ));
    }

    private void styleSecondaryButton(JButton button) {
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setForeground(UiStyles.TEXT_PRIMARY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(96, 44));
        button.setBorder(BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true));
    }

    private static final class PillChip extends JToggleButton {
        private PillChip(String text) {
            super(text);
            setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(new PillBorder(this));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            setForeground(isSelected() ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.TEXT_SECONDARY);
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isSelected() ? new Color(239, 246, 255) : Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 18, 18));
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class PillBorder extends AbstractBorder {
        private final AbstractButton button;

        private PillBorder(AbstractButton button) {
            this.button = button;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(button.isSelected() ? UiStyles.CHIP_BORDER : new Color(229, 231, 235));
            g2.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, 18, 18));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(0, 8, 0, 8);
        }
    }

    private static final class CalendarDayButton extends JButton {
        private boolean selectedDate;
        private boolean today;

        private CalendarDayButton(String text) {
            super(text);
            setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
        }

        private void setSelectedDate(boolean selectedDate) {
            this.selectedDate = selectedDate;
        }

        private void setToday(boolean today) {
            this.today = today;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = !isEnabled() ? new Color(249, 250, 251)
                    : selectedDate ? UiStyles.ACCENT_BLUE
                    : getModel().isRollover() ? new Color(239, 246, 255) : Color.WHITE;
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 8, 8));
            g2.dispose();
            setForeground(!isEnabled() ? new Color(156, 163, 175)
                    : selectedDate ? Color.WHITE : UiStyles.TEXT_PRIMARY);
            super.paintComponent(graphics);
        }

        @Override
        protected void paintBorder(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selectedDate ? UiStyles.ACCENT_BLUE
                    : today ? UiStyles.ACCENT_BLUE : new Color(229, 231, 235));
            g2.setStroke(new BasicStroke(today && !selectedDate ? 2f : 1f));
            g2.draw(new RoundRectangle2D.Float(
                    0.5f, 0.5f, getWidth() - 2, getHeight() - 2, 8, 8
            ));
            g2.dispose();
        }
    }

    private static final class MonthArrowIcon implements Icon {
        private final boolean right;

        private MonthArrowIcon(boolean right) {
            this.right = right;
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(component.isEnabled() ? UiStyles.TEXT_SECONDARY : new Color(156, 163, 175));
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int direction = right ? 1 : -1;
            int centerX = x + 8;
            g2.drawLine(centerX - direction * 3, y + 3, centerX + direction * 3, y + 8);
            g2.drawLine(centerX + direction * 3, y + 8, centerX - direction * 3, y + 13);
            g2.dispose();
        }
    }

    private static final class SummaryBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(239, 246, 255));
            g2.fill(new RoundRectangle2D.Float(x, y, width - 1, height - 1, 8, 8));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(0, 0, 0, 0);
        }
    }
}
