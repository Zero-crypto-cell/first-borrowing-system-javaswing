package ui;

import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class AdminLoginPanel extends JPanel {
    private final BorrowingSystem system;
    private final Consumer<User> onLoginSuccess;
    private JTextField userField;
    private JPasswordField passField;
    private JLabel feedbackBanner;
    private JButton signInButton;
    private JButton clearButton;
    private JButton passwordVisibilityButton;
    private char passwordEcho;

    public AdminLoginPanel(BorrowingSystem system, Consumer<User> onLoginSuccess) {
        super(new GridBagLayout());
        this.system = system;
        this.onLoginSuccess = onLoginSuccess;
        setBackground(new Color(243, 244, 246));
        buildUI();
    }

    public void resetForm() {
        if (userField != null) {
            userField.setText("");
        }
        if (passField != null) {
            passField.setText("");
            passField.setEchoChar(passwordEcho);
        }
        if (feedbackBanner != null) {
            feedbackBanner.setText("");
        }
    }

    void onTabOpened() {
        JRootPane rootPane = SwingUtilities.getRootPane(this);
        if (rootPane != null && signInButton != null) {
            rootPane.setDefaultButton(signInButton);
        }
        SwingUtilities.invokeLater(() -> userField.requestFocusInWindow());
    }

    private void buildUI() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setOpaque(true);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new RoundedOutlineBorder(new Color(229, 231, 235), 16),
                BorderFactory.createEmptyBorder(36, 36, 36, 36)
        ));
        int row = 0;

        LockBadge badge = new LockBadge();
        addCardRow(card, badge, row++, GridBagConstraints.NONE, GridBagConstraints.CENTER, 16);

        JLabel title = new JLabel("Administrator sign in", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        addCardRow(card, title, row++, GridBagConstraints.HORIZONTAL, GridBagConstraints.CENTER, UiStyles.SPACE_8);

        JLabel subtitle = new JLabel("Manage inventory, requests and return dates.", SwingConstants.CENTER);
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(new Color(107, 114, 128));
        addCardRow(card, subtitle, row++, GridBagConstraints.HORIZONTAL, GridBagConstraints.CENTER, 24);

        addCardRow(card, fieldGroup("Username", buildUsernameField()), row++,
                GridBagConstraints.HORIZONTAL, GridBagConstraints.WEST, 16);
        addCardRow(card, fieldGroup("Password", buildPasswordField()), row++,
                GridBagConstraints.HORIZONTAL, GridBagConstraints.WEST, UiStyles.SPACE_8);

        feedbackBanner = new JLabel("", SwingConstants.LEFT);
        feedbackBanner.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        feedbackBanner.setForeground(new Color(185, 28, 28));
        feedbackBanner.setPreferredSize(new Dimension(366, 22));
        feedbackBanner.setMinimumSize(new Dimension(366, 22));
        feedbackBanner.setMaximumSize(new Dimension(366, 22));
        addCardRow(card, feedbackBanner, row++, GridBagConstraints.HORIZONTAL, GridBagConstraints.WEST, UiStyles.SPACE_8);

        signInButton = new RoundedButton("Sign in", UiStyles.ACCENT_BLUE_HOVER);
        signInButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        signInButton.setForeground(Color.WHITE);
        signInButton.setPreferredSize(new Dimension(366, 48));
        signInButton.setMinimumSize(new Dimension(366, 48));
        signInButton.setMaximumSize(new Dimension(366, 48));
        signInButton.addActionListener(event -> login());
        addCardRow(card, signInButton, row++, GridBagConstraints.HORIZONTAL, GridBagConstraints.CENTER, UiStyles.SPACE_8);

        clearButton = new JButton("Clear form");
        clearButton.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        clearButton.setForeground(new Color(75, 85, 99));
        clearButton.setContentAreaFilled(false);
        clearButton.setFocusPainted(true);
        clearButton.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        clearButton.addActionListener(event -> resetForm());
        addCardRow(card, clearButton, row++, GridBagConstraints.NONE, GridBagConstraints.CENTER, 16);

        JSeparator separator = new JSeparator();
        separator.setForeground(new Color(229, 231, 235));
        addCardRow(card, separator, row++, GridBagConstraints.HORIZONTAL, GridBagConstraints.CENTER, 12);

        JLabel authorized = new JLabel("Authorized CCS lab staff only.", SwingConstants.CENTER);
        authorized.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        authorized.setForeground(new Color(107, 114, 128));
        addCardRow(card, authorized, row++, GridBagConstraints.HORIZONTAL, GridBagConstraints.CENTER, UiStyles.SPACE_8);

        JLabel instructorHint = new JLabel(
                "<html><span style='color:#6B7280'>Instructors: use the </span>"
                        + "<b style='color:#1D4ED8'>Borrow Request</b>"
                        + "<span style='color:#6B7280'> tab.</span></html>",
                SwingConstants.CENTER
        );
        instructorHint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        addCardRow(card, instructorHint, row, GridBagConstraints.HORIZONTAL, GridBagConstraints.CENTER, 0);

        card.setPreferredSize(new Dimension(440, card.getPreferredSize().height));

        userField.addActionListener(event -> login());
        passField.addActionListener(event -> login());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 1;
        c.weighty = 1;
        add(card, c);
    }

    private static void addCardRow(
            JPanel card,
            JComponent component,
            int row,
            int fill,
            int anchor,
            int bottomGap
    ) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = fill;
        constraints.anchor = anchor;
        constraints.insets = new Insets(0, 0, bottomGap, 0);
        card.add(component, constraints);
    }

    private JPanel buildUsernameField() {
        userField = new JTextField();
        styleInput(userField);
        userField.setToolTipText("Enter admin username");
        return wrapInput(userField, null);
    }

    private JPanel buildPasswordField() {
        passField = new JPasswordField();
        styleInput(passField);
        passField.setToolTipText("Enter admin password");
        passwordEcho = passField.getEchoChar();

        passwordVisibilityButton = new JButton(new EyeIcon(false));
        passwordVisibilityButton.getAccessibleContext().setAccessibleName("Show password");
        passwordVisibilityButton.setToolTipText("Show password");
        passwordVisibilityButton.setFocusPainted(true);
        passwordVisibilityButton.setContentAreaFilled(false);
        passwordVisibilityButton.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        passwordVisibilityButton.setPreferredSize(new Dimension(44, 48));
        passwordVisibilityButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        passwordVisibilityButton.addActionListener(event -> {
            boolean showPassword = passField.getEchoChar() != 0;
            passField.setEchoChar(showPassword ? (char) 0 : passwordEcho);
            passwordVisibilityButton.setIcon(new EyeIcon(showPassword));
            passwordVisibilityButton.setToolTipText(showPassword ? "Hide password" : "Show password");
            passwordVisibilityButton.getAccessibleContext().setAccessibleName(
                    showPassword ? "Hide password" : "Show password"
            );
        });

        return wrapInput(passField, passwordVisibilityButton);
    }

    private JPanel fieldGroup(String labelText, JComponent input) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(labelText);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(UiStyles.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(label);
        group.add(Box.createVerticalStrut(8));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(input);
        group.setPreferredSize(new Dimension(366, 74));
        return group;
    }

    private JPanel wrapInput(JTextField input, JButton trailingButton) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(new RoundedOutlineBorder(new Color(156, 163, 175), 8));
        input.setBorder(BorderFactory.createEmptyBorder(0, 13, 0, 8));
        wrapper.add(input, BorderLayout.CENTER);
        if (trailingButton != null) {
            wrapper.add(trailingButton, BorderLayout.EAST);
        }
        input.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                wrapper.setBorder(new RoundedOutlineBorder(UiStyles.ACCENT_BLUE_HOVER, 8));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                wrapper.setBorder(new RoundedOutlineBorder(new Color(156, 163, 175), 8));
            }
        });
        wrapper.setPreferredSize(new Dimension(366, 48));
        wrapper.setMinimumSize(new Dimension(366, 48));
        wrapper.setMaximumSize(new Dimension(366, 48));
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        return wrapper;
    }

    private void styleInput(JTextField field) {
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        field.setForeground(UiStyles.TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setCaretColor(UiStyles.ACCENT_BLUE_HOVER);
        field.setOpaque(false);
    }

    private void login() {
        if (!signInButton.isEnabled()) {
            return;
        }
        String username = userField.getText();
        String password = new String(passField.getPassword());
        setLoginInProgress(true);
        showFeedback("Signing in...", new Color(107, 114, 128));
        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() {
                User user = system.login(username, password);
                if (user != null) {
                    system.logActivity(user.getUsername(), "LOGIN", null, "Successful administrator sign-in.");
                }
                return user;
            }

            @Override
            protected void done() {
                setLoginInProgress(false);
                try {
                    User user = get();
                    if (user == null) {
                        showFeedback("Incorrect username or password.", new Color(185, 28, 28));
                        passField.setText("");
                        passField.requestFocusInWindow();
                        return;
                    }
                    resetForm();
                    try {
                        onLoginSuccess.accept(user);
                    } catch (RuntimeException ex) {
                        showFeedback("Unable to open the administrator dashboard: " + errorMessage(ex),
                                new Color(185, 28, 28));
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showFeedback("Sign in was interrupted. Please try again.", new Color(185, 28, 28));
                } catch (ExecutionException ex) {
                    showFeedback("Unable to complete sign in: " + errorMessage(ex.getCause()),
                            new Color(185, 28, 28));
                }
            }
        }.execute();
    }

    private void setLoginInProgress(boolean inProgress) {
        signInButton.setEnabled(!inProgress);
        clearButton.setEnabled(!inProgress);
        passwordVisibilityButton.setEnabled(!inProgress);
        userField.setEnabled(!inProgress);
        passField.setEnabled(!inProgress);
    }

    private void showFeedback(String message, Color color) {
        feedbackBanner.setText(message);
        feedbackBanner.setForeground(color);
    }

    private String errorMessage(Throwable error) {
        return error == null || error.getMessage() == null || error.getMessage().isBlank()
                ? "Please try again."
                : error.getMessage();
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

    private static final class RoundedButton extends JButton {
        private final Color fill;

        private RoundedButton(String text, Color fill) {
            super(text);
            this.fill = fill;
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(true);
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isEnabled() ? fill : fill.darker());
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class LockBadge extends JComponent {
        private LockBadge() {
            setPreferredSize(new Dimension(56, 56));
            setMinimumSize(new Dimension(56, 56));
            setMaximumSize(new Dimension(56, 56));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(219, 234, 254));
            g2.fillOval(0, 0, 56, 56);
            g2.setColor(UiStyles.ACCENT_BLUE_HOVER);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new RoundRectangle2D.Float(18, 26, 20, 16, 3, 3));
            g2.drawArc(22, 16, 12, 20, 0, 180);
            g2.fill(new Ellipse2D.Float(26, 31, 4, 4));
            g2.drawLine(28, 35, 28, 38);
            g2.dispose();
        }
    }

    private static final class EyeIcon implements Icon {
        private final boolean visible;

        private EyeIcon(boolean visible) {
            this.visible = visible;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(UiStyles.TEXT_SECONDARY);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D eye = new Path2D.Float();
            eye.moveTo(2, 9);
            eye.quadTo(10, 1, 18, 9);
            eye.quadTo(10, 17, 2, 9);
            eye.closePath();
            g2.draw(eye);
            g2.drawOval(7, 6, 6, 6);
            if (!visible) {
                g2.drawLine(3, 16, 17, 2);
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
