package css;

import ui.ItemBorrowingGUI;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            ItemBorrowingGUI window = new ItemBorrowingGUI();
            window.setExtendedState(JFrame.NORMAL);
            window.setLocationByPlatform(false);
            window.setLocationRelativeTo(null);
            window.setVisible(true);
            window.repaint();
            window.setAlwaysOnTop(true);
            window.toFront();
            window.requestFocus();
            window.setAlwaysOnTop(false);
        });
    }
}