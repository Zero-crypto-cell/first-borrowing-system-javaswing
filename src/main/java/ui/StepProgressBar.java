package ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

final class StepProgressBar extends JComponent {
    private static final String[] LABELS = {"Pick Item", "Details", "Review"};
    private static final int NODE_DIAMETER = 26;
    private int activeStep = 1;

    StepProgressBar() {
        setOpaque(false);
        setPreferredSize(new Dimension(560, 76));
        setMinimumSize(new Dimension(180, 72));
        setToolTipText("Request progress");
    }

    void setActiveStep(int step) {
        int nextStep = Math.max(1, Math.min(LABELS.length, step));
        if (activeStep != nextStep) {
            activeStep = nextStep;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int width = getWidth();
        int height = getHeight();
        RoundRectangle2D background = new RoundRectangle2D.Float(
                0.6f,
                0.6f,
                Math.max(0, width - 1.2f),
                Math.max(0, height - 1.2f),
                16,
                16
        );
        g2.setColor(Color.WHITE);
        g2.fill(background);
        g2.setColor(UiStyles.BORDER_SUBTLE);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(background);

        int left = Math.max(48, width / 6);
        int right = Math.min(width - 48, width * 5 / 6);
        int centerY = 29;
        int[] centers = {
                left,
                width / 2,
                right
        };

        for (int i = 0; i < centers.length - 1; i++) {
            int startX = centers[i] + NODE_DIAMETER / 2;
            int endX = centers[i + 1] - NODE_DIAMETER / 2;
            g2.setColor(activeStep > i + 1 ? UiStyles.STATUS_APPROVED_ICON : UiStyles.BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(startX, centerY, endX, centerY);
        }

        Font labelFont = UiStyles.FONT_BOLD;
        FontMetrics labelMetrics = g2.getFontMetrics(labelFont);
        for (int i = 0; i < centers.length; i++) {
            int step = i + 1;
            int x = centers[i] - NODE_DIAMETER / 2;
            int y = centerY - NODE_DIAMETER / 2;
            boolean completed = step < activeStep;
            boolean active = step == activeStep;
            Color nodeColor = completed
                    ? UiStyles.STATUS_APPROVED_ICON
                    : active ? UiStyles.ACCENT_BLUE : UiStyles.STEP_UPCOMING_BG;

            g2.setColor(nodeColor);
            g2.fillOval(x, y, NODE_DIAMETER, NODE_DIAMETER);

            if (completed) {
                drawCheckmark(g2, x, y);
            } else {
                g2.setColor(active ? Color.WHITE : UiStyles.TEXT_MUTED);
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                String number = String.valueOf(step);
                FontMetrics numberMetrics = g2.getFontMetrics();
                int baseline = centerY + (numberMetrics.getAscent() - numberMetrics.getDescent()) / 2;
                g2.drawString(number, centers[i] - numberMetrics.stringWidth(number) / 2, baseline);
            }

            Color labelColor = active
                    ? UiStyles.ACCENT_BLUE
                    : completed ? UiStyles.STATUS_APPROVED_ICON : UiStyles.TEXT_MUTED;
            g2.setColor(labelColor);
            g2.setFont(labelFont);
            int labelWidth = labelMetrics.stringWidth(LABELS[i]);
            g2.drawString(LABELS[i], centers[i] - labelWidth / 2, 67);
        }
        g2.dispose();
    }

    private void drawCheckmark(Graphics2D g2, int x, int y) {
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D check = new Path2D.Float();
        check.moveTo(x + 7, y + 13);
        check.lineTo(x + 11, y + 17);
        check.lineTo(x + 19, y + 9);
        g2.draw(check);
    }
}
