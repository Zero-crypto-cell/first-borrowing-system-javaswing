package ui;

import model.BorrowRequest;
import model.Item;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class BorrowedOverviewChartPanel extends JPanel {
    private static final Color AVAILABLE_COLOR = new Color(147, 180, 248);
    private static final Color BORROWED_COLOR = new Color(217, 119, 6);
    private static final Color OVERDUE_COLOR = new Color(220, 38, 38);
    private final List<BarValue> values = new ArrayList<>();
    private int borrowedUnits;

    BorrowedOverviewChartPanel() {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, UiStyles.BORDER_SUBTLE, 14),
                BorderFactory.createEmptyBorder(10, 14, 8, 14)
        ));
        setPreferredSize(new Dimension(700, 240));
        setMinimumSize(new Dimension(0, 210));
    }

    void setData(List<Item> items, List<BorrowRequest> activeRequests) {
        Map<Integer, BarValue> totals = new LinkedHashMap<>();
        for (Item item : items) {
            int available = item.getAdminStatus() == Item.AdminStatus.AVAILABLE && item.isAvailable()
                    ? item.getAvailableQuantity()
                    : 0;
            totals.put(item.getId(), new BarValue(item.getName(), item.getTotalQuantity(), available));
        }
        for (BorrowRequest request : activeRequests) {
            BarValue value = totals.get(request.getItem().getId());
            if (value == null) {
                continue;
            }
            if (request.isOverdue()) {
                value.overdue += request.getQuantity();
            } else {
                value.onTime += request.getQuantity();
            }
        }
        values.clear();
        values.addAll(totals.values());
        borrowedUnits = activeRequests.stream().mapToInt(BorrowRequest::getQuantity).sum();
        setToolTipText(
                borrowedUnits + " active borrowed unit(s) across " + totals.size() + " inventory item(s)"
        );
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        g2.setColor(UiStyles.TEXT_PRIMARY);
        g2.setFont(UiStyles.FONT_SECTION.deriveFont(15f));
        g2.drawString("Borrowed Items Overview", 16, 23);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.setColor(UiStyles.TEXT_SECONDARY);
        g2.drawString(
                "Units out vs. in stock, per item  |  Currently borrowed: " + borrowedUnits + " units",
                16,
                40
        );
        int legendBottom = drawLegend(g2, width);

        if (values.isEmpty()) {
            g2.setColor(UiStyles.TEXT_MUTED);
            g2.setFont(UiStyles.FONT_BOLD);
            centerText(g2, "No borrowed items yet", width / 2, height / 2 + 8);
            g2.dispose();
            return;
        }

        int left = 52;
        int right = 18;
        int top = Math.max(74, legendBottom + 8);
        int bottom = 34;
        int plotWidth = Math.max(1, width - left - right);
        int plotHeight = Math.max(1, height - top - bottom);
        int maxQuantity = values.stream()
                .mapToInt(value -> Math.max(
                        value.total,
                        value.available + value.onTime + value.overdue
                ))
                .max()
                .orElse(1);
        int tickStep = Math.max(1, (int) Math.ceil(maxQuantity / 4.0));
        int maximum = tickStep * Math.max(1, (int) Math.ceil(maxQuantity / (double) tickStep));

        g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
        FontMetrics tickMetrics = g2.getFontMetrics();
        for (int tick = 0; tick <= maximum; tick += tickStep) {
            int y = top + plotHeight - (int) Math.round(plotHeight * tick / (double) maximum);
            g2.setColor(new Color(226, 232, 240));
            g2.drawLine(left, y, left + plotWidth, y);
            g2.setColor(UiStyles.TEXT_MUTED);
            String tickLabel = String.valueOf(tick);
            g2.drawString(tickLabel, left - tickMetrics.stringWidth(tickLabel) - 7, y + 3);
        }
        g2.setColor(UiStyles.TEXT_SECONDARY);
        g2.drawLine(left, top, left, top + plotHeight);
        g2.drawLine(left, top + plotHeight, left + plotWidth, top + plotHeight);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g2.drawString("Units", 10, top + 10);
        g2.drawString("Items", left + plotWidth / 2 - 12, height - 4);

        double slotWidth = plotWidth / (double) values.size();
        int barWidth = Math.max(5, Math.min(42, (int) (slotWidth * 0.62)));
        int nameWidth = Math.max(10, (int) slotWidth - 3);
        for (int index = 0; index < values.size(); index++) {
            BarValue value = values.get(index);
            int xCenter = left + (int) Math.round((index + 0.5) * slotWidth);
            int availableHeight = (int) Math.round(plotHeight * value.available / (double) maximum);
            int onTimeHeight = (int) Math.round(plotHeight * value.onTime / (double) maximum);
            int overdueHeight = (int) Math.round(plotHeight * value.overdue / (double) maximum);
            int stackHeight = availableHeight + onTimeHeight + overdueHeight;
            int x = xCenter - barWidth / 2;
            int baseline = top + plotHeight;
            int currentY = baseline;

            if (availableHeight > 0) {
                currentY -= availableHeight;
                g2.setColor(AVAILABLE_COLOR);
                g2.fill(new RoundRectangle2D.Float(x, currentY, barWidth, availableHeight, 5, 5));
            }
            if (onTimeHeight > 0) {
                currentY -= onTimeHeight;
                g2.setColor(BORROWED_COLOR);
                g2.fill(new RoundRectangle2D.Float(x, currentY, barWidth, onTimeHeight, 4, 4));
                if (onTimeHeight >= 14) {
                    g2.setFont(new Font("SansSerif", Font.BOLD, Math.min(10, Math.max(8, barWidth / 4))));
                    g2.setColor(Color.WHITE);
                    centerText(g2, String.valueOf(value.onTime), xCenter, currentY + onTimeHeight / 2 + 4);
                }
            }
            if (overdueHeight > 0) {
                currentY -= overdueHeight;
                g2.setColor(OVERDUE_COLOR);
                g2.fill(new RoundRectangle2D.Float(x, currentY, barWidth, overdueHeight, 4, 4));
            }
            int stackTop = baseline - stackHeight;
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.setColor(UiStyles.TEXT_PRIMARY);
            centerText(g2, String.valueOf(value.total), xCenter, stackTop - 3);

            g2.setFont(new Font("SansSerif", Font.PLAIN, 8));
            g2.setColor(UiStyles.TEXT_SECONDARY);
            centerText(g2, ellipsize(value.name, g2.getFontMetrics(), nameWidth), xCenter, baseline + 13);
        }
        g2.dispose();
    }

    private int drawLegend(Graphics2D g2, int width) {
        String[] labels = {"Borrowed (on time)", "Available", "Overdue"};
        Color[] colors = {BORROWED_COLOR, AVAILABLE_COLOR, OVERDUE_COLOR};
        g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
        FontMetrics metrics = g2.getFontMetrics();
        int totalWidth = 0;
        for (String label : labels) {
            totalWidth += 13 + metrics.stringWidth(label) + 10;
        }
        int x = Math.max(230, width - totalWidth - 14);
        int y = 17;
        int maxX = width - 10;
        int lineHeight = 14;
        for (int i = 0; i < labels.length; i++) {
            int entryWidth = 13 + metrics.stringWidth(labels[i]) + 10;
            if (x + entryWidth > maxX && x > 14) {
                x = 14;
                y += lineHeight;
            }
            g2.setColor(colors[i]);
            g2.fillRoundRect(x, y - 7, 9, 9, 3, 3);
            g2.setColor(UiStyles.TEXT_SECONDARY);
            g2.drawString(labels[i], x + 13, y + 1);
            x += entryWidth;
        }
        return y + 5;
    }

    private void centerText(Graphics2D g2, String text, int centerX, int baseline) {
        g2.drawString(text, centerX - g2.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    private String ellipsize(String value, FontMetrics metrics, int maxWidth) {
        if (metrics.stringWidth(value) <= maxWidth) {
            return value;
        }
        String suffix = "…";
        int end = value.length();
        while (end > 0 && metrics.stringWidth(value.substring(0, end) + suffix) > maxWidth) {
            end--;
        }
        return end == 0 ? suffix : value.substring(0, end) + suffix;
    }

    private static final class BarValue {
        private final String name;
        private final int total;
        private final int available;
        private int onTime;
        private int overdue;

        private BarValue(String name, int total, int available) {
            this.name = name;
            this.total = total;
            this.available = available;
        }
    }
}
