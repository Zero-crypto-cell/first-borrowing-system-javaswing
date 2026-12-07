package css;

import ui.ItemBorrowingGUI;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            try {
                ItemBorrowingGUI gui = new ItemBorrowingGUI();
                gui.setVisible(true);
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                String message = ex.getMessage();
                JOptionPane.showMessageDialog(
                        null,
                        "The CCS Item Borrowing System could not start.\n"
                                + (message == null || message.isBlank()
                                ? ex.getClass().getSimpleName()
                                : message),
                        "Startup error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}