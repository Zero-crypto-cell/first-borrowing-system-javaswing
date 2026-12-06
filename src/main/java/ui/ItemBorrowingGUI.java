package ui;

import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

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
        setSize(1290, 900);
        setMinimumSize(new Dimension(960, 800));
        setLocationRelativeTo(null);

        root.setBackground(UiStyles.APP_BG);
        root.add(buildStartPanel(), "start");
        add(root);
        cards.show(root, "start");
    }

    private JPanel buildHeaderBar() {
        Color portalNavy = new Color(15, 23, 42);
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(portalNavy);
        header.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));

        JLabel title = new JLabel("CCS Item Borrowing System");
        title.setFont(UiStyles.FONT_BANNER_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("College of Computer Studies · Lab & Classroom Equipment");
        subtitle.setFont(UiStyles.FONT_BANNER_SUB);
        subtitle.setForeground(new Color(148, 163, 184));

        JPanel text = new JPanel(new BorderLayout(0, 3));
        text.setOpaque(false);
        text.add(title, BorderLayout.NORTH);
        text.add(subtitle, BorderLayout.SOUTH);

        JPanel brand = new JPanel(new BorderLayout(13, 0));
        brand.setOpaque(false);
        brand.add(new MonitorBadge(), BorderLayout.WEST);
        brand.add(text, BorderLayout.CENTER);

        JLabel tag = new JLabel("EQUIPMENT PORTAL");
        tag.setFont(UiStyles.FONT_SMALL);
        tag.setForeground(new Color(147, 197, 253));
        tag.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));

        header.add(brand, BorderLayout.WEST);
        header.add(tag, BorderLayout.EAST);
        return header;
    }

    private JPanel buildStartPanel() {
        this.instructorRequestPanel = new InstructorRequestPanel(system);
        this.adminLoginPanel = new AdminLoginPanel(system, this::showAdminDashboard);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(UiStyles.APP_BG);
        wrapper.add(buildHeaderBar(), BorderLayout.NORTH);

        CardLayout portalLayout = new CardLayout();
        JPanel portalCards = new JPanel(portalLayout);
        portalCards.setBackground(UiStyles.APP_BG);
        portalCards.add(instructorRequestPanel, "borrower");
        portalCards.add(adminLoginPanel, "adminLogin");

        JButton borrowerTab = new JButton("Instructor Borrow Request");
        JButton adminTab = new JButton("Admin Login");
        stylePortalTab(borrowerTab, true);
        stylePortalTab(adminTab, false);
        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabBar.setBackground(Color.WHITE);
        tabBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiStyles.BORDER_SUBTLE));
        tabBar.add(borrowerTab);
        tabBar.add(adminTab);
        borrowerTab.addActionListener(event -> {
            stylePortalTab(borrowerTab, true);
            stylePortalTab(adminTab, false);
            portalLayout.show(portalCards, "borrower");
            getRootPane().setDefaultButton(null);
            instructorRequestPanel.refreshAll();
        });
        adminTab.addActionListener(event -> {
            stylePortalTab(borrowerTab, false);
            stylePortalTab(adminTab, true);
            portalLayout.show(portalCards, "adminLogin");
            adminLoginPanel.onTabOpened();
        });

        JPanel portalContent = new JPanel(new BorderLayout());
        portalContent.setBackground(UiStyles.APP_BG);
        portalContent.add(tabBar, BorderLayout.NORTH);
        portalContent.add(portalCards, BorderLayout.CENTER);

        wrapper.add(portalContent, BorderLayout.CENTER);
        return wrapper;
    }

    private void stylePortalTab(JButton button, boolean selected) {
        button.setFont(UiStyles.FONT_BOLD);
        button.setForeground(selected ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.TEXT_SECONDARY);
        button.setBackground(Color.WHITE);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(
                        0,
                        0,
                        3,
                        0,
                        selected ? UiStyles.ACCENT_BLUE_HOVER : Color.WHITE
                ),
                BorderFactory.createEmptyBorder(12, 18, 9, 18)
        ));
    }

    static final class MonitorBadge extends JComponent {
        MonitorBadge() {
            setPreferredSize(new Dimension(44, 44));
            setMinimumSize(new Dimension(44, 44));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(37, 99, 235));
            g2.fill(new RoundRectangle2D.Float(0, 0, 44, 44, 13, 13));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRoundRect(10, 11, 24, 17, 3, 3);
            g2.drawLine(22, 28, 22, 33);
            g2.drawLine(17, 34, 27, 34);
            g2.dispose();
        }
    }

    private void showAdminDashboard(User admin) {
        if (adminDashboardPanel != null) {
            root.remove(adminDashboardPanel);
        }
        adminDashboardPanel = new AdminDashboardPanel(
                system,
                admin,
                this::handleLogout,
                instructorRequestPanel::refreshRequestStatusCounts
        );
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
            instructorRequestPanel.refreshAll();
        }
        cards.show(root, "start");
        root.revalidate();
        root.repaint();
    }
}