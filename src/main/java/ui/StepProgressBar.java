package ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;

final class StepProgressBar extends JPanel {
    private static final String[] LABELS = {"Pick item", "Details", "Review"};
    private static final int CIRCLE_SIZE = 32;
    private int activeStep = 1;

    StepProgressBar() {
        setOpaque(false);
        setPreferredSize(new Dimension(640, 48));
        setMinimumSize(new Dimension(390, 48));
        setToolTipText("Request progress");
        getAccessibleContext().setAccessibleName("Request progress, step 1 of 3: Pick item");
    }

    void setActiveStep(int step) {
        int nextStep = Math.max(1, Math.min(LABELS.length, step));
        if (activeStep != nextStep) {
            activeStep = nextStep;
            getAccessibleContext().setAccessibleName(
                    "Request progress, step " + activeStep + " of 3: " + LABELS[activeStep - 1]
            );
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int centerY = getHeight() / 2;
        Font labelFont = new Font("SansSerif", Font.BOLD, 14);
        FontMetrics labelMetrics = g.getFontMetrics(labelFont);
        int[] labelWidths = new int[LABELS.length];
        int totalWidth = 0;
        for (int i = 0; i < LABELS.length; i++) {
            labelWidths[i] = labelMetrics.stringWidth(LABELS[i]);
            totalWidth += CIRCLE_SIZE + 9 + labelWidths[i];
        }
        int connectorWidth = Math.max(12,
                (getWidth() - totalWidth) / (LABELS.length - 1));
        totalWidth += connectorWidth * (LABELS.length - 1);
        int x = 0;

        for (int i = 0; i < LABELS.length; i++) {
            int step = i + 1;
            int circleX = x;
            int circleY = centerY - CIRCLE_SIZE / 2;
            boolean completed = step < activeStep;
            boolean current = step == activeStep;
            Color fill = completed ? new Color(0x15803D)
                    : current ? new Color(0x1D4ED8) : new Color(0xE5E7EB);
            g.setColor(fill);
            g.fillOval(circleX, circleY, CIRCLE_SIZE, CIRCLE_SIZE);
            if (completed) {
                drawCheck(g, circleX, circleY);
            } else {
                g.setColor(current ? Color.WHITE : new Color(0x4B5563));
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                String number = String.valueOf(step);
                FontMetrics metrics = g.getFontMetrics();
                g.drawString(number, circleX + CIRCLE_SIZE / 2 - metrics.stringWidth(number) / 2,
                        centerY + (metrics.getAscent() - metrics.getDescent()) / 2);
            }

            g.setColor(current ? new Color(0x1D4ED8)
                    : completed ? new Color(0x15803D) : new Color(0x6B7280));
            g.setFont(labelFont);
            int labelX = circleX + CIRCLE_SIZE + 9;
            g.drawString(LABELS[i], labelX,
                    centerY + (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);

            x = labelX + labelWidths[i];
            if (i < LABELS.length - 1) {
                g.setColor(activeStep > step ? new Color(0x15803D) : new Color(0xD1D5DB));
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, centerY, x + connectorWidth - 4, centerY);
                x += connectorWidth;
            }
        }
        g.dispose();
    }

    private void drawCheck(Graphics2D g, int x, int y) {
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D check = new Path2D.Float();
        check.moveTo(x + 8, y + 16);
        check.lineTo(x + 13, y + 21);
        check.lineTo(x + 24, y + 10);
        g.draw(check);
    }
}
