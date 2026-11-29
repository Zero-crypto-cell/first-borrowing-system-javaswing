package ui;

import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class AdminLoginPanel extends JPanel {
    private final BorrowingSystem system;
    private final Consumer<User> onLoginSuccess;
    private JTextField userField;
    private JPasswordField passField;
    private JLabel feedbackBanner;

    public AdminLoginPanel(BorrowingSystem system, Consumer<User> onLoginSuccess) {
        super(new GridBagLayout());
        this.system = system;
        this.onLoginSuccess = onLoginSuccess;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        buildUI();
    }

    public void resetForm() {
        if (userField != null) {
            userField.setText("");
        }
        if (passField != null) {
            passField.setText("");
        }
        if (feedbackBanner != null) {
            feedbackBanner.setText(" ");
            feedbackBanner.setBackground(UiStyles.CARD_BG);
            feedbackBanner.setForeground(UiStyles.TEXT_MUTED);
        }
    }

    private void buildUI() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(UiStyles.cardBorder());

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4);
        c.anchor = GridBagConstraints.WEST;

        JLabel title = new JLabel("Administrator Sign In");
        title.setFont(UiStyles.FONT_SECTION);
        title.setForeground(UiStyles.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Sign in to manage equipment inventory, requests, and return dates.");
        subtitle.setFont(UiStyles.FONT_SMALL);
        subtitle.setForeground(UiStyles.TEXT_MUTED);

        userField = new JTextField(18);
        UiStyles.styleInput(userField);
        userField.setToolTipText("Enter admin username");

        passField = new JPasswordField(18);
        UiStyles.styleInput(passField);
        passField.setToolTipText("Enter admin password");

        feedbackBanner = new JLabel(" ");
        feedbackBanner.setFont(UiStyles.FONT_SMALL);
        feedbackBanner.setOpaque(true);
        feedbackBanner.setBackground(UiStyles.CARD_BG);
        feedbackBanner.setForeground(UiStyles.TEXT_MUTED);
        feedbackBanner.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JButton loginBtn = new JButton("Sign In");
        UiStyles.stylePrimaryButton(loginBtn);

        JButton clearBtn = new JButton("Clear");
        UiStyles.styleSecondaryButton(clearBtn);

        loginBtn.addActionListener(e -> login());
        passField.addActionListener(e -> login());
        userField.addActionListener(e -> passField.requestFocusInWindow());
        clearBtn.addActionListener(e -> resetForm());

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        c.insets = new Insets(0, 4, 2, 4);
        card.add(title, c);

        c.gridy = 1;
        c.insets = new Insets(0, 4, 14, 4);
        card.add(subtitle, c);

        c.gridwidth = 1;
        c.insets = new Insets(6, 4, 6, 4);

        c.gridx = 0; c.gridy = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        card.add(fieldLabel("Username"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        card.add(userField, c);

        c.gridx = 0; c.gridy = 3; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        card.add(fieldLabel("Password"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        card.add(passField, c);

        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(10, 4, 4, 4);
        card.add(feedbackBanner, c);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setBackground(UiStyles.CARD_BG);
        btnRow.add(clearBtn);
        btnRow.add(loginBtn);

        c.gridy = 5;
        c.insets = new Insets(8, 4, 0, 4);
        card.add(btnRow, c);

        GridBagConstraints outerC = new GridBagConstraints();
        outerC.gridx = 0;
        outerC.gridy = 0;
        outerC.ipadx = 24;
        outerC.ipady = 12;
        add(card, outerC);
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiStyles.FONT_BOLD);
        lbl.setForeground(UiStyles.TEXT_SECONDARY);
        return lbl;
    }

    private void login() {
        String username = userField.getText();
        String password = new String(passField.getPassword());

        try {
            User user = system.login(username, password);
            if (user == null) {
                feedbackBanner.setText("Invalid username or password.");
                feedbackBanner.setBackground(UiStyles.ERROR_BG);
                feedbackBanner.setForeground(UiStyles.ERROR_FG);
                passField.setText("");
                passField.requestFocusInWindow();
                return;
            }
            resetForm();
            onLoginSuccess.accept(user);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            feedbackBanner.setText(ex.getMessage());
            feedbackBanner.setBackground(UiStyles.ERROR_BG);
            feedbackBanner.setForeground(UiStyles.ERROR_FG);
        }
    }
}   