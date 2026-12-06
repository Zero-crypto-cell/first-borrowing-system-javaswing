package ui;

import model.BorrowRequest;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class AdminOverviewChartsPanel extends JPanel {
    private final ReturnsDueChart returnsDueChart = new ReturnsDueChart();
    private final BorrowedByItemChart borrowedByItemChart = new BorrowedByItemChart();

    AdminOverviewChartsPanel() {
        super(new GridBagLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(1000, 210));
        setMinimumSize(new Dimension(0, 210));

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 3;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 8);
        add(returnsDueChart, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 2;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        right.insets = new Insets(0, 8, 0, 0);
        add(borrowedByItemChart, right);
    }

    void setData(List<BorrowRequest> activeBorrows) {
        returnsDueChart.setData(activeBorrows);
        borrowedByItemChart.setData(activeBorrows);
        revalidate();
        repaint();
    }

    private abstract static class ChartCard extends JPanel {
        private final String title;

        private ChartCard(String title) {
            this.title = title;
            setOpaque(true);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    new RoundedOutlineBorder(new Color(229, 231, 235), 12),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)
            ));
            setMinimumSize(new Dimension(0, 210));
        }

        protected final void paintCard(Graphics2D graphics) {
            graphics.setColor(UiStyles.TEXT_PRIMARY);
            graphics.setFont(UiStyles.FONT_BOLD.deriveFont(13f));
            graphics.drawString(title, 14, 20);
        }

        protected final Graphics2D graphicsFor(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            return g2;
        }

        protected final void centerText(Graphics2D graphics, String text, int centerX, int baseline) {
            graphics.drawString(text, centerX - graphics.getFontMetrics().stringWidth(text) / 2, baseline);
        }
    }

    private static final class RoundedOutlineBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        private RoundedOutlineBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 1, 1, 1);
        }
    }

    private static final class ReturnsDueChart extends ChartCard {
        private static final Color TODAY_COLOR = new Color(217, 119, 6);
        private static final Color FUTURE_COLOR = new Color(29, 78, 216);
        private LocalDate startDate = LocalDate.now();
        private final int[] counts = new int[8];
        private int activeBorrowCount;

        private ReturnsDueChart() {
            super("Returns due, next 8 days");
        }

        private void setData(List<BorrowRequest> requests) {
            startDate = LocalDate.now();
            java.util.Arrays.fill(counts, 0);
            activeBorrowCount = 0;
            for (BorrowRequest request : requests) {
                if (request.getStatus() != BorrowRequest.Status.APPROVED) {
                    continue;
                }
                activeBorrowCount++;
                if (request.getDueDate() == null) {
                    continue;
                }
                long offset = java.time.temporal.ChronoUnit.DAYS.between(startDate, request.getDueDate());
                if (offset >= 0 && offset < counts.length) {
                    counts[(int) offset]++;
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = graphicsFor(graphics);
            paintCard(g2);
            int width = getWidth();
            int height = getHeight();
            if (activeBorrowCount == 0) {
                g2.setColor(UiStyles.TEXT_SECONDARY);
                g2.setFont(UiStyles.FONT_LABEL);
                centerText(g2, "No active borrows", width / 2, height / 2 + 5);
                g2.dispose();
                return;
            }
            int left = 32;
            int right = 12;
            int top = 38;
            int baseline = height - 31;
            int plotWidth = Math.max(1, width - left - right);
            int plotHeight = Math.max(1, baseline - top);
            int maxCount = 1;
            for (int count : counts) {
                maxCount = Math.max(maxCount, count);
            }
            int slotWidth = Math.max(1, plotWidth / counts.length);
            int barWidth = Math.max(8, Math.min(24, slotWidth / 2));
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));
            g2.setColor(new Color(156, 163, 175));
            g2.drawLine(left, baseline, width - right, baseline);
            for (int index = 0; index < counts.length; index++) {
                int centerX = left + slotWidth * index + slotWidth / 2;
                int barHeight = counts[index] == 0 ? 0
                        : Math.max(2, (int) Math.round(plotHeight * counts[index] / (double) maxCount));
                int barY = baseline - barHeight;
                g2.setColor(index == 0 ? TODAY_COLOR : FUTURE_COLOR);
                if (barHeight > 0) {
                    g2.fill(new RoundRectangle2D.Float(
                            centerX - barWidth / 2f, barY, barWidth, barHeight, 6, 6
                    ));
                }
                g2.setColor(UiStyles.TEXT_PRIMARY);
                centerText(g2, String.valueOf(counts[index]), centerX, barY - 4);
                LocalDate date = startDate.plusDays(index);
                String label = index == 0
                        ? "Today"
                        : date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                g2.setColor(UiStyles.TEXT_SECONDARY);
                centerText(g2, label, centerX, height - 16);
            }
            g2.dispose();
        }
    }

    private static final class BorrowedByItemChart extends ChartCard {
        private static final Color[] COLORS = {
                new Color(29, 78, 216),
                new Color(217, 119, 6),
                new Color(5, 150, 105),
                new Color(124, 58, 237),
                new Color(190, 24, 93),
                new Color(71, 85, 105)
        };
        private List<ItemTotal> values = List.of();
        private int totalUnits;

        private BorrowedByItemChart() {
            super("Borrowed by item");
        }

        private void setData(List<BorrowRequest> requests) {
            Map<String, Integer> quantities = new LinkedHashMap<>();
            for (BorrowRequest request : requests) {
                if (request.getStatus() == BorrowRequest.Status.APPROVED) {
                    quantities.merge(request.getItem().getName(), request.getQuantity(), Integer::sum);
                }
            }
            List<ItemTotal> sorted = quantities.entrySet().stream()
                    .map(entry -> new ItemTotal(entry.getKey(), entry.getValue()))
                    .sorted(Comparator.comparingInt(ItemTotal::quantity).reversed()
                            .thenComparing(ItemTotal::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            totalUnits = sorted.stream().mapToInt(ItemTotal::quantity).sum();
            if (sorted.size() > 5) {
                List<ItemTotal> top = new ArrayList<>(sorted.subList(0, 5));
                int other = sorted.subList(5, sorted.size()).stream().mapToInt(ItemTotal::quantity).sum();
                top.add(new ItemTotal("Other", other));
                values = List.copyOf(top);
            } else {
                values = sorted;
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = graphicsFor(graphics);
            paintCard(g2);
            if (totalUnits == 0) {
                g2.setColor(UiStyles.TEXT_SECONDARY);
                g2.setFont(UiStyles.FONT_LABEL);
                centerText(g2, "No active borrows", getWidth() / 2, getHeight() / 2 + 4);
                g2.dispose();
                return;
            }

            int centerX = 82;
            int centerY = getHeight() / 2 + 8;
            int outerRadius = 61;
            int innerRadius = 45;
            double startAngle = 90;
            for (int index = 0; index < values.size(); index++) {
                ItemTotal value = values.get(index);
                double extent = 360d * value.quantity() / totalUnits;
                g2.setColor(COLORS[index % COLORS.length]);
                g2.fill(new Arc2D.Double(
                        centerX - outerRadius,
                        centerY - outerRadius,
                        outerRadius * 2,
                        outerRadius * 2,
                        startAngle,
                        -extent,
                        Arc2D.PIE
                ));
                startAngle -= extent;
            }
            g2.setColor(Color.WHITE);
            g2.fillOval(centerX - innerRadius, centerY - innerRadius, innerRadius * 2, innerRadius * 2);
            g2.setColor(UiStyles.TEXT_PRIMARY);
            g2.setFont(UiStyles.FONT_SECTION.deriveFont(Font.BOLD, 18f));
            centerText(g2, String.valueOf(totalUnits), centerX, centerY - 1);
            g2.setFont(UiStyles.FONT_SMALL);
            g2.setColor(UiStyles.TEXT_SECONDARY);
            centerText(g2, "units out", centerX, centerY + 15);

            int legendX = 160;
            int legendY = 48;
            int rowHeight = Math.max(20, (getHeight() - 54) / Math.max(1, values.size()));
            for (int index = 0; index < values.size(); index++) {
                ItemTotal value = values.get(index);
                int y = legendY + index * rowHeight;
                g2.setColor(COLORS[index % COLORS.length]);
                g2.fillRoundRect(legendX, y - 9, 9, 9, 3, 3);
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
                g2.setColor(UiStyles.TEXT_PRIMARY);
                g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
                String count = value.quantity() + " · " + Math.round(100d * value.quantity() / totalUnits) + "%";
                int countX = getWidth() - g2.getFontMetrics().stringWidth(count) - 12;
                int labelWidth = Math.max(32, countX - legendX - 22);
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
                g2.setColor(UiStyles.TEXT_PRIMARY);
                String label = ellipsize(value.name(), g2.getFontMetrics(), labelWidth);
                g2.drawString(label, legendX + 15, y);
                g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
                g2.setColor(UiStyles.TEXT_SECONDARY);
                g2.drawString(count, Math.max(legendX + 18, getWidth() - g2.getFontMetrics().stringWidth(count) - 12), y);
            }
            g2.dispose();
        }

        private static String ellipsize(String value, FontMetrics metrics, int maxWidth) {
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

        private record ItemTotal(String name, int quantity) {
        }
    }
}
