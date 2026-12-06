package ui;

import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

public class CalendarDatePicker extends JDialog {
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private final LocalDate minDate;
    private YearMonth currentMonth;
    private LocalDate selectedDate;
    private JLabel monthLabel;
    private JPanel daysGrid;

    public CalendarDatePicker(Component parent, LocalDate initialDate, LocalDate minDate) {
        this(parent, initialDate, minDate, "Select Return Date");
    }

    public CalendarDatePicker(Component parent, LocalDate initialDate, LocalDate minDate, String dialogTitle) {
        super(SwingUtilities.getWindowAncestor(parent), dialogTitle, ModalityType.APPLICATION_MODAL);
        this.minDate = minDate;
        LocalDate base = initialDate != null ? initialDate : LocalDate.now();
        if (minDate != null && base.isBefore(minDate)) {
            base = minDate;
        }
        this.currentMonth = YearMonth.from(base);
        this.selectedDate = base;

        setSize(340, 330);
        setResizable(false);
        setLocationRelativeTo(parent);
        getContentPane().setBackground(UiStyles.CARD_BG);
        setLayout(new BorderLayout(8, 8));

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildCalendarCenter(), BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        renderMonth();
    }

    public static LocalDate pickDate(Component parent, LocalDate initialDate, LocalDate minDate) {
        return pickDate(parent, initialDate, minDate, "Select Return Date");
    }

    public static LocalDate pickDate(
            Component parent,
            LocalDate initialDate,
            LocalDate minDate,
            String dialogTitle
    ) {
        CalendarDatePicker dialog = new CalendarDatePicker(parent, initialDate, minDate, dialogTitle);
        dialog.setVisible(true);
        return dialog.selectedDate;
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setBackground(UiStyles.HEADER_NAVY);
        top.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JButton prevBtn = new JButton("<");
        JButton nextBtn = new JButton(">");
        styleNavButton(prevBtn);
        styleNavButton(nextBtn);

        prevBtn.addActionListener(e -> {
            currentMonth = currentMonth.minusMonths(1);
            renderMonth();
        });
        nextBtn.addActionListener(e -> {
            currentMonth = currentMonth.plusMonths(1);
            renderMonth();
        });

        monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(UiStyles.FONT_BOLD);
        monthLabel.setForeground(Color.WHITE);

        top.add(prevBtn, BorderLayout.WEST);
        top.add(monthLabel, BorderLayout.CENTER);
        top.add(nextBtn, BorderLayout.EAST);
        return top;
    }

    private void styleNavButton(JButton btn) {
        btn.setFont(UiStyles.FONT_BOLD);
        btn.setBackground(UiStyles.SUBHEADER_SLATE);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
    }

    private JPanel buildCalendarCenter() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 6));
        wrapper.setBackground(UiStyles.CARD_BG);
        wrapper.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));

        JPanel headers = new JPanel(new GridLayout(1, 7, 4, 4));
        headers.setBackground(UiStyles.CARD_BG);
        DayOfWeek[] order = {
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        };
        for (DayOfWeek dow : order) {
            JLabel lbl = new JLabel(dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), SwingConstants.CENTER);
            lbl.setFont(UiStyles.FONT_SMALL);
            lbl.setForeground(UiStyles.TEXT_MUTED);
            headers.add(lbl);
        }

        daysGrid = new JPanel(new GridLayout(6, 7, 4, 4));
        daysGrid.setBackground(UiStyles.CARD_BG);

        wrapper.add(headers, BorderLayout.NORTH);
        wrapper.add(daysGrid, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        bottom.setBackground(UiStyles.APP_BG);

        JButton todayBtn = new JButton("Today");
        UiStyles.styleSecondaryButton(todayBtn);
        todayBtn.addActionListener(e -> {
            LocalDate today = LocalDate.now();
            if (minDate != null && today.isBefore(minDate)) {
                today = minDate;
            }
            selectedDate = today;
            dispose();
        });

        JButton cancelBtn = new JButton("Cancel");
        UiStyles.styleSecondaryButton(cancelBtn);
        cancelBtn.addActionListener(e -> {
            selectedDate = null;
            dispose();
        });

        bottom.add(todayBtn);
        bottom.add(cancelBtn);
        return bottom;
    }

    private void renderMonth() {
        monthLabel.setText(currentMonth.format(MONTH_FMT));
        daysGrid.removeAll();

        LocalDate firstOfMonth = currentMonth.atDay(1);
        int leadingBlanks = firstOfMonth.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        int daysInMonth = currentMonth.lengthOfMonth();

        for (int i = 0; i < leadingBlanks; i++) {
            daysGrid.add(new JLabel(""));
        }

        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = currentMonth.atDay(day);
            JButton dayBtn = new JButton(String.valueOf(day));
            dayBtn.setFont(UiStyles.FONT_SMALL);
            dayBtn.setFocusPainted(false);
            dayBtn.setMargin(new Insets(2, 2, 2, 2));

            boolean disabled = minDate != null && date.isBefore(minDate);
            boolean isSelected = date.equals(selectedDate);
            boolean isToday = date.equals(LocalDate.now());

            if (disabled) {
                dayBtn.setEnabled(false);
                dayBtn.setBackground(UiStyles.ROW_ALT);
                dayBtn.setForeground(UiStyles.TEXT_MUTED);
            } else if (isSelected) {
                dayBtn.setBackground(UiStyles.ACCENT_BLUE);
                dayBtn.setForeground(Color.WHITE);
                dayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            } else if (isToday) {
                dayBtn.setBackground(UiStyles.CHIP_BG);
                dayBtn.setForeground(UiStyles.ACCENT_BLUE_HOVER);
                dayBtn.setBorder(BorderFactory.createLineBorder(UiStyles.ACCENT_BLUE, 1));
                dayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            } else {
                dayBtn.setBackground(UiStyles.CARD_BG);
                dayBtn.setForeground(UiStyles.TEXT_PRIMARY);
                dayBtn.setBorder(BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1));
                dayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }

            dayBtn.addActionListener(e -> {
                selectedDate = date;
                dispose();
            });
            daysGrid.add(dayBtn);
        }

        int totalCellsRendered = leadingBlanks + daysInMonth;
        int trailingBlanks = (7 * 6) - totalCellsRendered;
        for (int i = 0; i < trailingBlanks; i++) {
            daysGrid.add(new JLabel(""));
        }

        daysGrid.revalidate();
        daysGrid.repaint();
    }
}