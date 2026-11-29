package ui;

import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import java.awt.*;

public class ItemBorrowingGUI extends JFrame {
    private final BorrowingSystem system = new BorrowingSystem();
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private InstructorRequestPanel instructorRequestPanel;
    private AdminLoginPanel adminLoginPanel;
    private AdminDashboardPanel adminDashboardPanel;

    public ItemBorrowingGUI() {
        super("CCS Item Borrowing System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 720);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);

        root.setBackground(UiStyles.APP_BG);
        root.add(buildStartPanel(), "start");
        add(root);
        cards.show(root, "start");
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiStyles.HEADER_NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("CCS Item Borrowing System");
        title.setFont(UiStyles.FONT_BANNER_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("College of Computer Studies  •  Lab & Classroom Equipment");
        subtitle.setFont(UiStyles.FONT_BANNER_SUB);
        subtitle.setForeground(new Color(148, 163, 184));

        JPanel left = new JPanel(new BorderLayout(0, 2));
        left.setBackground(UiStyles.HEADER_NAVY);
        left.add(title, BorderLayout.NORTH);
        left.add(subtitle, BorderLayout.SOUTH);

        JLabel tag = new JLabel("EQUIPMENT PORTAL");
        tag.setFont(UiStyles.FONT_SMALL);
        tag.setForeground(new Color(147, 197, 253));

        header.add(left, BorderLayout.WEST);
        header.add(tag, BorderLayout.EAST);
        return header;
    }

    private JPanel buildStartPanel() {
        this.instructorRequestPanel = new InstructorRequestPanel(system);
        this.adminLoginPanel = new AdminLoginPanel(system, this::showAdminDashboard);

        JTabbedPane startTabs = new JTabbedPane();
        startTabs.setFont(UiStyles.FONT_BOLD);
        startTabs.setBackground(UiStyles.APP_BG);
        startTabs.setForeground(UiStyles.TEXT_PRIMARY);
        startTabs.addTab("Instructor Borrow Request", instructorRequestPanel);
        startTabs.addTab("Admin Login", adminLoginPanel);
        startTabs.addChangeListener(e -> {
            if (startTabs.getSelectedComponent() == instructorRequestPanel && instructorRequestPanel != null) {
                instructorRequestPanel.refreshItems();
                instructorRequestPanel.refreshHistory();
            }
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(UiStyles.APP_BG);
        wrapper.add(buildHeaderBar(), BorderLayout.NORTH);

        JPanel tabBody = new JPanel(new BorderLayout());
        tabBody.setBackground(UiStyles.APP_BG);
        tabBody.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));
        tabBody.add(startTabs, BorderLayout.CENTER);

        wrapper.add(tabBody, BorderLayout.CENTER);
        return wrapper;
    }

    private void showAdminDashboard(User admin) {
        if (adminDashboardPanel != null) {
            root.remove(adminDashboardPanel);
        }
        adminDashboardPanel = new AdminDashboardPanel(system, admin, this::handleLogout);
        root.add(adminDashboardPanel, "admin");
        cards.show(root, "admin");
        root.revalidate();
        root.repaint();
    }

    private void handleLogout() {
        if (adminLoginPanel != null) {
            adminLoginPanel.resetForm();
        }
        if (instructorRequestPanel != null) {
            instructorRequestPanel.refreshItems();
            instructorRequestPanel.refreshHistory();
        }
        cards.show(root, "start");
        root.revalidate();
        root.repaint();
    }
}