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
            ItemBorrowingGUI gui = new ItemBorrowingGUI();
            gui.setVisible(true);
        });
    }
}