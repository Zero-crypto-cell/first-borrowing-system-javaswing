package ui;

import model.BorrowRequest;
import model.Item;
import model.User;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class AdminDashboardPanel extends JPanel {
    private static final Color ADMIN_TAB_BG = new Color(243, 244, 246);

    private final BorrowingSystem system;
    private final User admin;
    private final Runnable onLogout;
    private final Runnable onRequestStatusChange;
    private final List<Runnable> allRefreshers = new ArrayList<>();
    private final Timer liveRefreshTimer = new Timer(3000, event -> refreshAllTabs());
    private JPanel adminTabs;
    private JLabel kpiAvailableValue;
    private JLabel kpiPendingValue;
    private JLabel kpiActiveValue;
    private JLabel kpiOverdueValue;
    private JButton pendingTabButton;
    private JButton borrowedTabButton;
    private AdminOverviewChartsPanel overviewCharts;
    private BorrowedRecordsPanel borrowedRecordsPanel;
    private final List<BorrowRequest> borrowedCache = new ArrayList<>();

    private static void styleFilterToggle(JToggleButton button) {
        button.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        button.setPreferredSize(new Dimension(button.getText().equals("Available only") ? 126 : 96, 44));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        Runnable applyStyle = () -> {
            boolean selected = button.isSelected();
            button.setBackground(selected ? new Color(239, 246, 255) : Color.WHITE);
            button.setForeground(selected ? new Color(30, 64, 175) : new Color(55, 65, 81));
            button.setBorder(BorderFactory.createCompoundBorder(
                    UiStyles.roundedOutlineBorder(
                            selected ? new Color(147, 197, 253) : new Color(156, 163, 175), 8),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));
            if (button.hasFocus()) {
                button.setBorder(BorderFactory.createCompoundBorder(
                        UiStyles.roundedOutlineBorder(new Color(29, 78, 216), 8),
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)
                ));
            }
        };
        button.addItemListener(event -> applyStyle.run());
        button.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                applyStyle.run();
            }

            @Override
            public void focusLost(FocusEvent event) {
                applyStyle.run();
            }
        });
        applyStyle.run();
    }

    private static void styleCategoryChip(JToggleButton button, boolean selected) {
        button.setFont(new Font(Font.SANS_SERIF, selected ? Font.BOLD : Font.PLAIN, 13));
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Runnable applyStyle = () -> {
            boolean active = button.isSelected();
            button.setBackground(active ? new Color(29, 78, 216) : Color.WHITE);
            button.setForeground(active ? Color.WHITE : new Color(55, 65, 81));
            button.setBorder(BorderFactory.createCompoundBorder(
                    UiStyles.roundedOutlineBorder(active
                            ? new Color(29, 78, 216) : new Color(209, 213, 219), 18),
                    BorderFactory.createEmptyBorder(7, 14, 7, 14)
            ));
            FontMetrics metrics = button.getFontMetrics(button.getFont());
            button.setPreferredSize(new Dimension(metrics.stringWidth(button.getText()) + 30, 36));
            if (button.hasFocus()) {
                button.setBorder(BorderFactory.createCompoundBorder(
                        UiStyles.roundedOutlineBorder(new Color(29, 78, 216), 18),
                        BorderFactory.createEmptyBorder(7, 14, 7, 14)
                ));
            }
        };
        button.addItemListener(event -> applyStyle.run());
        button.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                applyStyle.run();
            }

            @Override
            public void focusLost(FocusEvent event) {
                applyStyle.run();
            }
        });
        applyStyle.run();
    }

    private static void installFocusRing(JComponent component) {
        BorderHolder holder = new BorderHolder(component.getBorder());
        component.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                component.setBorder(BorderFactory.createLineBorder(new Color(29, 78, 216), 2, true));
            }

            @Override
            public void focusLost(FocusEvent event) {
                component.setBorder(holder.border);
            }
        });
    }

    private static void installSearchFocusRing(JTextField field, JComponent searchBox) {
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                searchBox.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(29, 78, 216), 2, true),
                        BorderFactory.createEmptyBorder(0, 11, 0, 9)
                ));
            }

            @Override
            public void focusLost(FocusEvent event) {
                searchBox.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(156, 163, 175), 1, true),
                        BorderFactory.createEmptyBorder(0, 12, 0, 10)
                ));
            }
        });
    }

    private static final class BorderHolder {
        private final javax.swing.border.Border border;

        private BorderHolder(javax.swing.border.Border border) {
            this.border = border;
        }
    }

    private static final class SearchField extends JTextField {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(new Color(107, 114, 128));
                g.setFont(getFont());
                g.drawString("Search by name, category or notes", 1,
                        (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
                g.dispose();
            }
        }
    }

    private static final class RoundedToggleButton extends JToggleButton {
        private final int radius;

        private RoundedToggleButton(String text, int radius) {
            super(text);
            this.radius = radius;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class SearchIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(new Color(107, 114, 128));
            g.setStroke(new BasicStroke(1.8f));
            g.drawOval(x + 2, y + 2, 10, 10);
            g.drawLine(x + 11, y + 11, x + 16, y + 16);
            g.dispose();
        }
    }

    private static final class PlusIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x + 8, y + 3, x + 8, y + 13);
            g.drawLine(x + 3, y + 8, x + 13, y + 8);
            g.dispose();
        }
    }

    private static final class WrapLayout extends FlowLayout {
        private WrapLayout(int alignment, int horizontalGap, int verticalGap) {
            super(alignment, horizontalGap, verticalGap);
        }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension preferred = layoutSize(target, false);
            preferred.width -= getHgap() + 1;
            return preferred;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getWidth();
                if (targetWidth == 0) targetWidth = Integer.MAX_VALUE;
                Insets insets = target.getInsets();
                int maxWidth = targetWidth - insets.left - insets.right - getHgap() * 2;
                int rowWidth = 0;
                int rowHeight = 0;
                int totalWidth = 0;
                int totalHeight = getVgap();
                for (Component component : target.getComponents()) {
                    if (!component.isVisible()) continue;
                    Dimension size = preferred ? component.getPreferredSize() : component.getMinimumSize();
                    if (rowWidth > 0 && rowWidth + getHgap() + size.width > maxWidth) {
                        totalWidth = Math.max(totalWidth, rowWidth);
                        totalHeight += rowHeight + getVgap();
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    if (rowWidth > 0) rowWidth += getHgap();
                    rowWidth += size.width;
                    rowHeight = Math.max(rowHeight, size.height);
                }
                totalWidth = Math.max(totalWidth, rowWidth);
                totalHeight += rowHeight + getVgap();
                return new Dimension(totalWidth + insets.left + insets.right + getHgap() * 2,
                        totalHeight + insets.top + insets.bottom);
            }
        }

        @Override
        public void layoutContainer(Container target) {
            synchronized (target.getTreeLock()) {
                Insets insets = target.getInsets();
                int maxWidth = target.getWidth() - insets.left - insets.right;
                int x = insets.left + getHgap();
                int y = insets.top + getVgap();
                int rowHeight = 0;
                for (Component component : target.getComponents()) {
                    if (!component.isVisible()) continue;
                    Dimension size = component.getPreferredSize();
                    if (x + size.width > maxWidth + insets.left && x > insets.left + getHgap()) {
                        x = insets.left + getHgap();
                        y += rowHeight + getVgap();
                        rowHeight = 0;
                    }
                    component.setBounds(x, y, size.width, size.height);
                    x += size.width + getHgap();
                    rowHeight = Math.max(rowHeight, size.height);
                }
            }
        }
    }

    private static class ItemFormData {
        final String name;
        final String category;
        final int quantity;
        final Item.Condition condition;
        final String note;

        ItemFormData(String name, String category, int quantity, Item.Condition condition, String note) {
            this.name = name;
            this.category = category;
            this.quantity = quantity;
            this.condition = condition;
            this.note = note;
        }
    }

    public AdminDashboardPanel(BorrowingSystem system, User admin, Runnable onLogout) {
        this(system, admin, onLogout, () -> {
        });
    }

    public AdminDashboardPanel(
            BorrowingSystem system,
            User admin,
            Runnable onLogout,
            Runnable onRequestStatusChange
    ) {
        super(new BorderLayout(0, 12));
        this.system = system;
        this.admin = admin;
        this.onLogout = onLogout;
        this.onRequestStatusChange = onRequestStatusChange;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(
                UiStyles.PAGE_PADDING, UiStyles.PAGE_PADDING,
                UiStyles.PAGE_PADDING, UiStyles.PAGE_PADDING
        ));
        buildUI();
        refreshAllTabs();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                Window window = SwingUtilities.getWindowAncestor(AdminDashboardPanel.this);
                if (window instanceof JFrame frame) {
                    frame.setExtendedState(frame.getExtendedState() | JFrame.MAXIMIZED_BOTH);
                }
                refreshAllTabs();
                liveRefreshTimer.start();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                liveRefreshTimer.stop();
            }
        });
    }

    public void refreshAllTabs() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshAllTabs);
            return;
        }
        for (Runnable refresh : allRefreshers) {
            refresh.run();
        }
        refreshKpiStrip();
    }

    private void refreshAfterDataChange() {
        refreshAllTabs();
        onRequestStatusChange.run();
    }

    private void refreshBorrowedChart() {
        borrowedCache.clear();
        borrowedCache.addAll(system.getBorrowedRecords());
        if (borrowedRecordsPanel != null) {
            borrowedRecordsPanel.setRequests(borrowedCache);
        }
        if (overviewCharts != null) {
            overviewCharts.setData(borrowedCache);
        }
        if (borrowedTabButton != null) {
            borrowedTabButton.setText(tabLabel("Borrowed", borrowedCache.size()));
            borrowedTabButton.setToolTipText(borrowedCache.size() + " active borrows");
        }
    }

    private void refreshKpiStrip() {
        if (kpiAvailableValue == null || kpiPendingValue == null || kpiActiveValue == null || kpiOverdueValue == null) {
            return;
        }
        BorrowingSystem.KpiSummary kpi = system.getKpiSummary();
        kpiAvailableValue.setText(String.valueOf(kpi.availableUnits));
        kpiPendingValue.setText(String.valueOf(kpi.pendingRequests));
        kpiActiveValue.setText(String.valueOf(kpi.activeBorrows));
        kpiOverdueValue.setText(String.valueOf(kpi.overdueItems));
        kpiOverdueValue.setForeground(kpi.overdueItems > 0 ? UiStyles.ERROR_FG : UiStyles.TEXT_PRIMARY);
    }

    private void buildUI() {
        Color consoleNavy = new Color(11, 19, 43);
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setBackground(consoleNavy);
        top.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel welcome = new JLabel("CCS Item Borrowing System");
        welcome.setFont(UiStyles.FONT_BANNER_TITLE);
        welcome.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("College of Computer Studies · Lab & Classroom Equipment");
        subtitle.setFont(UiStyles.FONT_BANNER_SUB);
        subtitle.setForeground(new Color(148, 163, 184));

        JPanel text = new JPanel(new BorderLayout(0, 3));
        text.setOpaque(false);
        text.add(welcome, BorderLayout.NORTH);
        text.add(subtitle, BorderLayout.SOUTH);

        JPanel brand = new JPanel(new BorderLayout(13, 0));
        brand.setOpaque(false);
        brand.add(new ItemBorrowingGUI.MonitorBadge(), BorderLayout.WEST);
        brand.add(text, BorderLayout.CENTER);

        top.setOpaque(false);
        top.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(consoleNavy, consoleNavy, 12),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        JButton logoutBtn = new JButton("Log out");
        UiStyles.styleSecondaryButton(logoutBtn);
        logoutBtn.setPreferredSize(new Dimension(100, 40));
        logoutBtn.addActionListener(e -> runAdminWrite(
                "LOGOUT", null, "Administrator signed out.", () -> { }, onLogout
        ));

        JLabel portalTag = new JLabel("EQUIPMENT PORTAL");
        portalTag.setFont(UiStyles.FONT_SMALL);
        portalTag.setForeground(new Color(147, 197, 253));
        portalTag.setToolTipText("Administrator · " + admin.getUsername());

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        headerActions.setOpaque(false);
        headerActions.add(portalTag);
        headerActions.add(logoutBtn);

        top.add(brand, BorderLayout.WEST);
        top.add(headerActions, BorderLayout.EAST);

        JPanel northStack = new JPanel(new GridBagLayout());
        northStack.setBackground(UiStyles.APP_BG);
        GridBagConstraints stackRow = new GridBagConstraints();
        stackRow.gridx = 0;
        stackRow.weightx = 1;
        stackRow.fill = GridBagConstraints.HORIZONTAL;
        stackRow.anchor = GridBagConstraints.FIRST_LINE_START;
        stackRow.insets = new Insets(0, 0, 0, 0);
        northStack.add(top, stackRow);

        stackRow.gridy = 1;
        stackRow.insets = new Insets(10, 0, 0, 0);
        northStack.add(buildKpiStrip(), stackRow);

        overviewCharts = new AdminOverviewChartsPanel();
        overviewCharts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        stackRow.gridy = 2;
        northStack.add(overviewCharts, stackRow);

        adminTabs = buildAdminTabs();

        add(northStack, BorderLayout.NORTH);
        add(adminTabs, BorderLayout.CENTER);
    }

    private JPanel buildKpiStrip() {
        JPanel strip = new JPanel(new GridLayout(1, 4, 12, 0));
        strip.setBackground(UiStyles.APP_BG);

        kpiAvailableValue = new JLabel("0");
        kpiPendingValue = new JLabel("0");
        kpiActiveValue = new JLabel("0");
        kpiOverdueValue = new JLabel("0");

        strip.add(createKpiCard("Available Units", kpiAvailableValue, UiStyles.SUCCESS_FG));
        strip.add(createKpiCard("Pending Requests", kpiPendingValue, UiStyles.WARN_FG));
        strip.add(createKpiCard("Active Borrows", kpiActiveValue, UiStyles.TEXT_PRIMARY));
        strip.add(createKpiCard("Overdue Items", kpiOverdueValue, UiStyles.ERROR_FG));
        return strip;
    }

    private static JPanel createKpiCard(String titleText, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(UiStyles.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, new Color(229, 231, 235), 12),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JLabel title = new JLabel(titleText);
        title.setFont(UiStyles.FONT_SMALL);
        title.setForeground(UiStyles.TEXT_MUTED);

        valueLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        valueLabel.setForeground(accentColor);

        card.add(title, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildAdminTabs() {
        allRefreshers.clear();
        JPanel tabs = new JPanel(new BorderLayout(0, 8));
        tabs.setOpaque(true);
        tabs.setBackground(ADMIN_TAB_BG);
        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabBar.setBackground(ADMIN_TAB_BG);
        tabBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(229, 231, 235)));
        JPanel tabCards = new JPanel(new CardLayout());
        tabCards.setOpaque(false);

        List<Item> itemsCache = new ArrayList<>();
        JTable itemsT = AdminTableSupport.makeStyledTable(
                new String[]{"ID", "Name", "Category", "Condition", "Notes", "Availability", "Status", "Actions"},
                true,
                null,
                itemsCache
        );
        SearchField search = new SearchField();
        search.setToolTipText("Search by name, category or notes");
        UiStyles.styleInput(search);
        search.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        search.setPreferredSize(new Dimension(380, 42));
        search.setMaximumSize(new Dimension(420, 42));
        JPanel searchBox = new JPanel(new BorderLayout(10, 0));
        searchBox.setBackground(Color.WHITE);
        searchBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(156, 163, 175), 1, true),
                BorderFactory.createEmptyBorder(0, 12, 0, 10)
        ));
        searchBox.setPreferredSize(new Dimension(420, 44));
        searchBox.setMaximumSize(new Dimension(420, 44));
        searchBox.add(new JLabel(new SearchIcon()), BorderLayout.WEST);
        searchBox.add(search, BorderLayout.CENTER);
        installSearchFocusRing(search, searchBox);

        JToggleButton onlyAvail = new RoundedToggleButton("Available only", 8);
        JToggleButton lowStock = new RoundedToggleButton("Low stock", 8);
        styleFilterToggle(onlyAvail);
        styleFilterToggle(lowStock);

        JButton addBtn = new JButton("Add item", new PlusIcon());
        UiStyles.stylePrimaryButton(addBtn);
        addBtn.setBackground(new Color(29, 78, 216));
        addBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(29, 78, 216), 1, true),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)
        ));
        addBtn.setIconTextGap(8);
        addBtn.setPreferredSize(new Dimension(140, 44));
        installFocusRing(addBtn);

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setBackground(Color.WHITE);
        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftTools.setOpaque(false);
        leftTools.add(searchBox);
        leftTools.add(onlyAvail);
        leftTools.add(lowStock);
        toolbar.add(leftTools, BorderLayout.WEST);
        toolbar.add(addBtn, BorderLayout.EAST);
        JPanel categoryChips = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 8));
        categoryChips.setOpaque(false);
        JToggleButton allCategories = new RoundedToggleButton("All (0)", 18);
        ButtonGroup categoryGroup = new ButtonGroup();
        categoryGroup.add(allCategories);
        styleCategoryChip(allCategories, true);
        allCategories.setSelected(true);
        categoryChips.add(allCategories);
        List<JToggleButton> categoryButtons = new ArrayList<>();
        String[] selectedCategory = {"All"};
        JPanel toolbarAndCategories = new JPanel(new BorderLayout(0, 12));
        toolbarAndCategories.setOpaque(false);
        toolbarAndCategories.add(toolbar, BorderLayout.NORTH);
        toolbarAndCategories.add(categoryChips, BorderLayout.CENTER);
        categoryChips.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                SwingUtilities.invokeLater(toolbarAndCategories::revalidate);
            }
        });

        Runnable[] refreshItemsRef = new Runnable[1];
        Timer searchDebounce = new Timer(200, null);
        searchDebounce.setRepeats(false);

        Runnable refreshItems = () -> {
            String k = search.getText().trim().toLowerCase();
            List<Item> allItems = system.getAllItems();
            allCategories.setText("All (" + allItems.size() + ")");
            allCategories.setPreferredSize(new Dimension(
                    allCategories.getFontMetrics(allCategories.getFont()).stringWidth(allCategories.getText()) + 30,
                    36
            ));
            categoryChips.revalidate();
            List<String> categories = allItems.stream()
                    .map(Item::getCategory)
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
            List<String> existingCategories = categoryButtons.stream()
                    .map(JToggleButton::getText)
                    .toList();
            if (!categories.equals(existingCategories)) {
                categoryButtons.forEach(categoryGroup::remove);
                categoryButtons.clear();
                categoryChips.removeAll();
                categoryChips.add(allCategories);
                for (String category : categories) {
                    JToggleButton chip = new RoundedToggleButton(category, 18);
                    styleCategoryChip(chip, false);
                    chip.addActionListener(event -> {
                        selectedCategory[0] = chip.isSelected() ? category : "All";
                        refreshItemsRef[0].run();
                    });
                    categoryGroup.add(chip);
                    categoryButtons.add(chip);
                    categoryChips.add(chip);
                }
                categoryGroup.setSelected(allCategories.getModel(), true);
                selectedCategory[0] = "All";
                categoryChips.revalidate();
                categoryChips.repaint();
            }
            List<Item> list = new ArrayList<>();
            for (Item i : allItems) {
                boolean match = i.getName().toLowerCase().contains(k)
                        || i.getCategory().toLowerCase().contains(k)
                        || i.getConditionLabel().toLowerCase().contains(k)
                        || i.getConditionNoteDisplay().toLowerCase().contains(k)
                        || i.getAdminStatusLabel().toLowerCase().contains(k);
                boolean availableForAdmin = i.isAvailable()
                        && i.getAdminStatus() == Item.AdminStatus.AVAILABLE;
                boolean categoryMatch = selectedCategory[0].equals("All")
                        || i.getCategory().equalsIgnoreCase(selectedCategory[0]);
                boolean lowStockMatch = !lowStock.isSelected() || i.getAvailableQuantity() <= 2;
                if (match && categoryMatch && lowStockMatch
                        && (!onlyAvail.isSelected() || availableForAdmin)) {
                    list.add(i);
                }
            }
            itemsCache.clear();
            itemsCache.addAll(list);
            AdminTableSupport.fill(itemsT, AdminTableSupport.itemRows(list));
            refreshKpiStrip();
        };
        refreshItemsRef[0] = refreshItems;
        searchDebounce.addActionListener(event -> refreshItems.run());
        allRefreshers.add(refreshItems);
        search.addActionListener(e -> refreshItems.run());
        onlyAvail.addActionListener(e -> refreshItems.run());
        lowStock.addActionListener(e -> refreshItems.run());
        allCategories.addActionListener(event -> {
            selectedCategory[0] = "All";
            refreshItems.run();
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                searchDebounce.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                searchDebounce.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                searchDebounce.restart();
            }
        });

        AdminActionMenu.install(itemsT, modelRow -> {
            int id = tableRowId(itemsT, modelRow);
            Item item = system.findItem(id);
            JPopupMenu menu = AdminActionMenu.createPopup();

            JMenuItem update = AdminActionMenu.createItem("Update item", AdminActionMenu.editIcon());
            update.addActionListener(e -> updateItem(id));
            AdminActionMenu.addItem(menu, update, false);

            JMenu statusMenu = AdminActionMenu.createSubmenu("Set status", AdminActionMenu.statusIcon());
            ButtonGroup statusGroup = new ButtonGroup();
            JRadioButtonMenuItem available = AdminActionMenu.createStatusItem(
                    "Available", item.getAdminStatus() == Item.AdminStatus.AVAILABLE
            );
            available.addActionListener(e -> setItemStatus(id, Item.AdminStatus.AVAILABLE));
            JRadioButtonMenuItem underRepair = AdminActionMenu.createStatusItem(
                    "Under repair", item.getAdminStatus() == Item.AdminStatus.UNDER_REPAIR
            );
            underRepair.addActionListener(e -> setItemStatus(id, Item.AdminStatus.UNDER_REPAIR));
            statusGroup.add(available);
            statusGroup.add(underRepair);
            AdminActionMenu.addStatusItem(statusMenu, available);
            AdminActionMenu.addStatusItem(statusMenu, underRepair);
            menu.add(statusMenu);

            AdminActionMenu.addSeparator(menu);
            JMenuItem remove = AdminActionMenu.createItem("Remove item", AdminActionMenu.trashIcon());
            remove.addActionListener(e -> {
                if (showRemoveItemConfirmation(item.getName())) {
                    runAdminWrite("ITEM_EDITED", null,
                            "Removed item #" + id + ": " + item.getName(),
                            () -> system.removeItem(id), this::refreshAfterDataChange);
                }
            });
            AdminActionMenu.addItem(menu, remove, true);
            return menu;
        });

        addBtn.addActionListener(e -> {
            ItemFormData f = itemForm("Add Item", "", "", 1, Item.Condition.GOOD, "");
            if (f == null) return;
            runAdminWrite("ITEM_ADDED", null,
                    "Added " + f.quantity + " × " + f.name + " (" + f.category + ")",
                    () -> system.addItem(f.name, f.category, f.quantity, f.condition, f.note),
                    this::refreshAfterDataChange);
        });

        JPanel itemsPanel = AdminTableSupport.itemsTablePanel(itemsT, toolbarAndCategories);
        tabCards.add(itemsPanel, "Items");

        String[] reqCols = {
                "Req #", "Item", "Qty", "Borrower", "Room / Lab", "Requested",
                "Borrow Date", "Return Date", "Admin Note", "Status", "Actions"
        };
        List<BorrowRequest> pendingCache = new ArrayList<>();
        JTable reqT = AdminTableSupport.makeStyledTable(reqCols, false, pendingCache, null);

        Runnable refreshReq = () -> {
            pendingCache.clear();
            pendingCache.addAll(system.getPendingRequests());
            AdminTableSupport.fill(reqT, AdminTableSupport.requestRows(pendingCache));
            if (pendingTabButton != null) {
                pendingTabButton.setText(tabLabel("Pending", pendingCache.size()));
                pendingTabButton.setToolTipText(pendingCache.size() + " pending requests");
            }
            refreshKpiStrip();
        };
        allRefreshers.add(refreshReq);

        AdminActionMenu.install(reqT, modelRow -> {
            int id = tableRowId(reqT, modelRow);
            JPopupMenu menu = new JPopupMenu();

            JMenuItem setDate = new JMenuItem("Set Return Date");
            setDate.addActionListener(e -> {
                BorrowRequest request = findRequest(system.getPendingRequests(), id);
                LocalDate picked = pickReturnDate(request);
                if (picked != null) {
                    runAdminWrite("EXTENDED", id, "Return date set to " + picked,
                            () -> system.setDueDate(id, picked), this::refreshAfterDataChange);
                }
            });
            menu.add(setDate);

            JMenuItem approve = new JMenuItem("Approve");
            approve.addActionListener(e -> {
                BorrowRequest current = findRequest(system.getPendingRequests(), id);
                LocalDate dueDate = current.getDueDate();
                if (current.getDueDate() == null) {
                    dueDate = pickReturnDate(current);
                    if (dueDate == null) {
                        return;
                    }
                }
                LocalDate finalDueDate = dueDate;
                runAdminWrite("APPROVED", id, "Request approved; due " + finalDueDate,
                        () -> {
                            if (current.getDueDate() == null) {
                                system.setDueDate(id, finalDueDate);
                            }
                            system.approve(id);
                        }, this::refreshAfterDataChange);
            });
            menu.add(approve);
            JMenuItem reject = new JMenuItem("Reject");
            reject.addActionListener(e -> {
                String note = promptRequiredRejectionReason(id);
                if (note == null) {
                    return;
                }
                runAdminWrite("REJECTED", id, note,
                        () -> system.reject(id, note), this::refreshAfterDataChange);
            });
            menu.add(reject);
            return menu;
        });
        JPanel pendingPanel = AdminTableSupport.tablePanel(reqT, null, null, createPendingEmptyState());
        tabCards.add(pendingPanel, "Pending");

        Runnable refreshBorrowed = () -> {
            refreshBorrowedChart();
            refreshKpiStrip();
        };
        allRefreshers.add(refreshBorrowed);

        borrowedRecordsPanel = new BorrowedRecordsPanel(
                this::recordReturn,
                this::changeReturnDate,
                this::exportCsv,
                this::backupDatabase
        );
        JPanel borrowedPanel = new JPanel(new BorderLayout());
        borrowedPanel.setOpaque(false);
        borrowedPanel.add(borrowedRecordsPanel, BorderLayout.CENTER);
        tabCards.add(borrowedPanel, "Borrowed");

        JButton itemsTabButton = createTabButton("Items", true);
        pendingTabButton = createTabButton(tabLabel("Pending", 0), false);
        borrowedTabButton = createTabButton(tabLabel("Borrowed", 0), false);
        tabBar.add(itemsTabButton);
        tabBar.add(pendingTabButton);
        tabBar.add(borrowedTabButton);

        JButton[] tabButtons = {itemsTabButton, pendingTabButton, borrowedTabButton};
        String[] tabNames = {"Items", "Pending", "Borrowed"};
        for (int index = 0; index < tabButtons.length; index++) {
            int selectedIndex = index;
            tabButtons[index].addActionListener(event -> {
                ((CardLayout) tabCards.getLayout()).show(tabCards, tabNames[selectedIndex]);
                for (int buttonIndex = 0; buttonIndex < tabButtons.length; buttonIndex++) {
                    styleTabButton(tabButtons[buttonIndex], buttonIndex == selectedIndex);
                }
                allRefreshers.get(selectedIndex).run();
                refreshKpiStrip();
            });
        }
        tabs.add(tabBar, BorderLayout.NORTH);
        tabs.add(tabCards, BorderLayout.CENTER);
        return tabs;
    }

    private JButton createTabButton(String title, boolean selected) {
        JButton button = new JButton(title);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(10, 16, 8, 16));
        styleTabButton(button, selected);
        button.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                styleTabButton(button, Boolean.TRUE.equals(button.getClientProperty("adminTab.selected")));
            }

            @Override
            public void focusLost(FocusEvent event) {
                styleTabButton(button, Boolean.TRUE.equals(button.getClientProperty("adminTab.selected")));
            }
        });
        return button;
    }

    private String tabLabel(String title, int count) {
        return "<html>" + title + "&nbsp;<span style='background-color:#E5E7EB;color:#0F172A;padding:2px 5px;'>"
                + count + "</span></html>";
    }

    private void styleTabButton(JButton button, boolean selected) {
        button.putClientProperty("adminTab.selected", selected);
        button.setFont(selected ? UiStyles.FONT_BOLD : UiStyles.FONT_LABEL);
        button.setForeground(selected ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.TEXT_SECONDARY);
        javax.swing.border.Border tabBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0,
                        selected ? new Color(29, 78, 216) : ADMIN_TAB_BG),
                BorderFactory.createEmptyBorder(8, 16, 7, 16)
        );
        button.setBorder(button.hasFocus()
                ? BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(29, 78, 216), 2, true), tabBorder)
                : tabBorder);
    }

    private JPanel createPendingEmptyState() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(Color.WHITE);
        empty.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        EmptyCheckIcon icon = new EmptyCheckIcon();
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        icon.setMaximumSize(new Dimension(48, 48));
        JLabel title = new JLabel("You're all caught up");
        title.setFont(UiStyles.FONT_SECTION.deriveFont(Font.BOLD, 18f));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel subtitle = new JLabel("No pending requests. New borrow requests will appear here.");
        subtitle.setFont(UiStyles.FONT_SMALL);
        subtitle.setForeground(UiStyles.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(icon);
        content.add(Box.createVerticalStrut(8));
        content.add(title);
        content.add(Box.createVerticalStrut(4));
        content.add(subtitle);
        empty.add(content, new GridBagConstraints());
        return empty;
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Inventory and Borrowing Data");
        chooser.setSelectedFile(new File("ccs_borrowing_export.csv"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination = withExtension(chooser.getSelectedFile().toPath(), ".csv");
        if (!confirmOverwrite(destination)) {
            return;
        }
        try {
            AdminDataExport.writeCsv(system, destination);
            JOptionPane.showMessageDialog(
                    this,
                    "CSV export saved to:\n" + destination.toAbsolutePath(),
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException | IllegalStateException ex) {
            showActionError("CSV export failed: " + ex.getMessage());
        }
    }

    private void backupDatabase() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Back Up SQLite Database");
        chooser.setSelectedFile(new File("ccs_borrowing_backup.db"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "SQLite database files (*.db)", "db"
        ));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination = withExtension(chooser.getSelectedFile().toPath(), ".db");
        if (!confirmOverwrite(destination)) {
            return;
        }
        runAdminWrite("BACKUP", null, "Manual database backup saved to " + destination.toAbsolutePath(),
                () -> system.exportDatabaseSnapshot(destination),
                () -> JOptionPane.showMessageDialog(
                        this,
                        "Database backup saved to:\n" + destination.toAbsolutePath(),
                        "Backup Complete",
                        JOptionPane.INFORMATION_MESSAGE
                ));
    }

    private boolean confirmOverwrite(Path destination) {
        if (!destination.toFile().exists()) {
            return true;
        }
        return JOptionPane.showConfirmDialog(
                this,
                "Replace the existing file \"" + destination.getFileName() + "\"?",
                "Confirm Overwrite",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        ) == JOptionPane.YES_OPTION;
    }

    private Path withExtension(Path path, String extension) {
        String fileName = path.getFileName().toString();
        if (fileName.toLowerCase(java.util.Locale.ROOT).endsWith(extension)) {
            return path;
        }
        return path.resolveSibling(fileName + extension);
    }

    private void showActionError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private BorrowRequest findRequest(List<BorrowRequest> requests, int id) {
        return requests.stream()
                .filter(request -> request.getId() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Request #" + id + " is no longer available."));
    }

    private void changeReturnDate(int id) {
        BorrowRequest request = findRequest(system.getBorrowedRecords(), id);
        LocalDate picked = pickReturnDate(request);
        if (picked != null) {
            runAdminWrite("EXTENDED", id, "Return date changed to " + picked,
                    () -> system.setDueDate(id, picked), this::refreshAfterDataChange);
        }
    }

    private void recordReturn(int id) {
        AdminReturnConditionDialog.ReturnDetails details = AdminReturnConditionDialog.showDialog(this, id);
        if (details == null) {
            return;
        }
        runAdminWrite(
                "RETURNED",
                id,
                details.condition().getLabel() + (details.note().isBlank() ? "" : ": " + details.note()),
                () -> system.recordReturn(id, details.condition(), details.note()),
                this::refreshAfterDataChange
        );
    }

    private String promptRequiredRejectionReason(int id) {
        JTextField reason = new JTextField(32);
        ((AbstractDocument) reason.getDocument()).setDocumentFilter(new MaxLengthFilter(255));
        JLabel validation = new JLabel(" ");
        validation.setFont(UiStyles.FONT_SMALL);
        validation.setForeground(UiStyles.ERROR_FG);
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("Reason (required):"), BorderLayout.NORTH);
        panel.add(reason, BorderLayout.CENTER);
        panel.add(validation, BorderLayout.SOUTH);
        while (true) {
            int result = JOptionPane.showConfirmDialog(
                    this, panel, "Reject Request #" + id,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
            );
            if (result != JOptionPane.OK_OPTION) {
                return null;
            }
            String cleaned = reason.getText().trim();
            if (!cleaned.isBlank()) {
                return cleaned;
            }
            validation.setText("Enter a reason before rejecting this request.");
        }
    }

    private int tableRowId(JTable table, int modelRow) {
        return ((Number) table.getModel().getValueAt(modelRow, 0)).intValue();
    }

    private void updateItem(int id) {
        Item item = system.findItem(id);
        ItemFormData data = updateItemDialog(item);
        if (data == null) {
            return;
        }
        runAdminWrite("ITEM_EDITED", null,
                "Edited item #" + id + ": " + data.name,
                () -> system.updateItem(id, data.name, data.category, data.quantity, data.condition, data.note),
                this::refreshAfterDataChange);
    }

    private void setItemStatus(int id, Item.AdminStatus status) {
        runAdminWrite("ITEM_EDITED", null, "Item #" + id + " status set to " + status.getLabel(),
                () -> system.setItemAdminStatus(id, status), this::refreshAfterDataChange);
    }

    private LocalDate pickReturnDate(BorrowRequest request) {
        LocalDate minimum = request.getBorrowDate();
        if (minimum == null || minimum.isBefore(LocalDate.now())) {
            minimum = LocalDate.now();
        }
        LocalDate initial = request.getDueDate();
        if (initial == null || initial.isBefore(minimum)) {
            initial = minimum.plusDays(7);
        }
        return AdminReturnDatePicker.pickDate(this, initial, minimum);
    }

    private void runAdminWrite(
            String action,
            Integer requestId,
            String details,
            Runnable write,
            Runnable onSuccess
    ) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                write.run();
                system.logActivity(admin.getUsername(), action, requestId, details);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                    refreshAllTabs();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showActionError("The operation was interrupted.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String message = cause == null ? e.getMessage() : cause.getMessage();
                    if ("This item has active borrows".equals(message)
                            || "This item has pending requests".equals(message)) {
                        showActionError(message);
                    } else {
                        showActionError("Operation failed: " + message);
                    }
                }
            }
        }.execute();
    }

    private boolean showRemoveItemConfirmation(String itemName) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Remove Item", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, new Color(209, 213, 219), 12),
                BorderFactory.createEmptyBorder(22, 24, 18, 24)
        ));
        JTextArea message = new JTextArea("Remove " + itemName + "? This can't be undone.");
        message.setFont(UiStyles.FONT_LABEL.deriveFont(14f));
        message.setForeground(UiStyles.TEXT_PRIMARY);
        message.setBackground(Color.WHITE);
        message.setEditable(false);
        message.setFocusable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setBorder(BorderFactory.createEmptyBorder());
        message.setColumns(34);
        message.setRows(2);
        content.add(message, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Cancel");
        UiStyles.styleSecondaryButton(cancel);
        cancel.setBackground(new Color(243, 244, 246));
        JButton remove = new JButton("Remove");
        remove.setFont(UiStyles.FONT_BOLD);
        remove.setForeground(Color.WHITE);
        remove.setBackground(new Color(185, 28, 28));
        remove.setFocusPainted(false);
        remove.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(185, 28, 28), 1, true),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
        boolean[] confirmed = {false};
        cancel.addActionListener(event -> dialog.dispose());
        remove.addActionListener(event -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        actions.add(cancel);
        actions.add(remove);
        content.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(cancel);
        dialog.getRootPane().registerKeyboardAction(
                event -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        dialog.pack();
        dialog.setMinimumSize(new Dimension(380, dialog.getHeight()));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return confirmed[0];
    }

    private ItemFormData updateItemDialog(Item item) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Update item", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        content.setOpaque(false);
        content.setBorder(UiStyles.roundedCardBorder(Color.WHITE, new Color(229, 231, 235), 16));

        JLabel title = new JLabel("Update item");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        title.setForeground(UiStyles.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Changes apply to the whole inventory record.");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(new Color(107, 114, 128));
        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);

        JButton close = new JButton("X");
        close.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        close.setForeground(UiStyles.TEXT_SECONDARY);
        close.setBackground(Color.WHITE);
        close.setFocusPainted(false);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setPreferredSize(new Dimension(44, 44));
        close.setBorder(BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(20, 28, 16, 20));
        header.add(heading, BorderLayout.CENTER);
        header.add(close, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        JTextField nameField = new JTextField(item.getName());
        JTextField categoryField = new JTextField(item.getCategory());
        JTextField quantityField = new JTextField(String.valueOf(Math.max(1, item.getTotalQuantity())));
        quantityField.setHorizontalAlignment(SwingConstants.CENTER);
        ((AbstractDocument) quantityField.getDocument()).setDocumentFilter(new DigitsOnlyFilter());
        JComboBox<String> conditionBox = new JComboBox<>(new String[]{"Good", "Needs Check", "Damaged"});
        conditionBox.setSelectedItem(item.getCondition().getLabel());
        styleUpdateTextField(nameField);
        styleUpdateTextField(categoryField);
        styleUpdateTextField(quantityField);
        quantityField.setBorder(BorderFactory.createEmptyBorder());
        quantityField.setOpaque(false);
        styleUpdateComboBox(conditionBox);

        JButton decrease = stepperButton("−");
        JButton increase = stepperButton("+");
        JPanel quantityStepper = new JPanel(new BorderLayout());
        quantityStepper.setOpaque(false);
        quantityStepper.setPreferredSize(new Dimension(0, 44));
        quantityStepper.setBorder(new RoundedInputBorder(false, false));
        JPanel quantityValue = new JPanel(new BorderLayout());
        quantityValue.setOpaque(false);
        quantityValue.setBorder(BorderFactory.createEmptyBorder());
        decrease.setPreferredSize(new Dimension(44, 44));
        increase.setPreferredSize(new Dimension(44, 44));
        decrease.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(229, 231, 235)),
                BorderFactory.createEmptyBorder(0, 0, 0, 1)
        ));
        increase.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(229, 231, 235)),
                BorderFactory.createEmptyBorder(0, 1, 0, 0)
        ));
        quantityStepper.add(decrease, BorderLayout.WEST);
        quantityValue.add(quantityField, BorderLayout.CENTER);
        quantityStepper.add(quantityValue, BorderLayout.CENTER);
        quantityStepper.add(increase, BorderLayout.EAST);

        JTextArea notesArea = new JTextArea(item.getConditionNote());
        notesArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        notesArea.setForeground(UiStyles.TEXT_PRIMARY);
        notesArea.setBackground(Color.WHITE);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setRows(3);
        notesArea.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        notesArea.setOpaque(false);
        JScrollPane notesScroll = new JScrollPane(notesArea);
        notesScroll.setBorder(new RoundedInputBorder(false, false));
        notesScroll.setPreferredSize(new Dimension(0, 84));
        notesScroll.setMinimumSize(new Dimension(0, 84));
        notesScroll.setOpaque(false);
        notesScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        notesScroll.setViewportBorder(BorderFactory.createEmptyBorder());
        notesScroll.getViewport().setOpaque(false);
        notesScroll.getViewport().setBackground(Color.WHITE);

        JLabel nameError = validationLabel();
        JLabel quantityError = validationLabel();
        JLabel conditionMessage = new JLabel();
        conditionMessage.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        conditionMessage.setOpaque(false);
        JPanel conditionInfo = new JPanel(new BorderLayout(8, 0));
        conditionInfo.setOpaque(false);
        conditionInfo.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        conditionInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        conditionInfo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

        JPanel conditionField = labeledUpdateField("Condition", conditionBox, null);
        conditionField.add(conditionInfo);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(12, 28, 20, 28));
        addUpdateFormCell(form, 0, 0, 2, 1, labeledUpdateField("Name", nameField, nameError));
        addUpdateFormCell(form, 0, 1, 1, 0.5, labeledUpdateField("Category", categoryField, null), 8);
        addUpdateFormCell(form, 1, 1, 1, 0.5,
                labeledUpdateField("Quantity", quantityStepper, quantityError), 8);
        addUpdateFormCell(form, 0, 2, 2, 1, conditionField);
        addUpdateFormCell(form, 0, 3, 2, 1, labeledUpdateField("Item notes", notesScroll, null));
        content.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setBackground(new Color(249, 250, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(229, 231, 235)),
                BorderFactory.createEmptyBorder(16, 28, 16, 28)
        ));
        JButton cancel = new JButton("Cancel");
        styleUpdateSecondaryButton(cancel);
        JButton save = new JButton("Save changes");
        styleUpdatePrimaryButton(save);
        footer.add(cancel);
        footer.add(save);
        content.add(footer, BorderLayout.SOUTH);

        Runnable updateConditionInfo = () -> {
            boolean good = "Good".equals(conditionBox.getSelectedItem());
            conditionMessage.setText(good
                    ? "Only items in Good condition can be handed out as available stock."
                    : "This item will not be available for borrowing.");
            conditionMessage.setForeground(good ? new Color(30, 58, 138) : new Color(146, 64, 14));
            Color infoBackground = good ? new Color(239, 246, 255) : new Color(255, 251, 235);
            conditionInfo.removeAll();
            conditionInfo.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedInfoBorder(infoBackground),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)
            ));
            conditionInfo.add(new JLabel(new InfoIcon(good)), BorderLayout.WEST);
            conditionInfo.add(conditionMessage, BorderLayout.CENTER);
            conditionInfo.revalidate();
            conditionInfo.repaint();
        };
        conditionBox.addActionListener(event -> updateConditionInfo.run());
        updateConditionInfo.run();

        boolean[] valid = {false};
        ItemFormData[] result = {null};
        Runnable validateForm = () -> {
            boolean validName = !nameField.getText().trim().isEmpty();
            Integer parsedQuantity = null;
            try {
                parsedQuantity = Integer.valueOf(quantityField.getText());
            } catch (NumberFormatException ignored) {
            }
            boolean validQuantity = parsedQuantity != null && parsedQuantity >= 1;
            nameError.setText(validName ? " " : "Name is required.");
            quantityError.setText(validQuantity ? " "
                    : quantityField.getText().isBlank() ? "Quantity is required."
                    : parsedQuantity == null ? "Enter a valid whole number."
                    : "Quantity must be at least 1.");
            nameField.setBorder(new RoundedInputBorder(nameField.hasFocus(), !validName));
            categoryField.setBorder(new RoundedInputBorder(categoryField.hasFocus(), false));
            quantityStepper.setBorder(new RoundedInputBorder(quantityField.hasFocus(), !validQuantity));
            conditionBox.setBorder(new RoundedInputBorder(conditionBox.hasFocus(), false));
            notesScroll.setBorder(new RoundedInputBorder(notesArea.hasFocus(), false));
            valid[0] = validName && validQuantity;
            save.setEnabled(valid[0]);
        };
        nameField.getDocument().addDocumentListener(documentListener(validateForm));
        quantityField.getDocument().addDocumentListener(documentListener(validateForm));
        installFocusBorder(nameField, validateForm);
        installFocusBorder(categoryField, validateForm);
        installFocusBorder(quantityField, validateForm);
        installFocusBorder(conditionBox, validateForm);
        installFocusBorder(notesArea, validateForm);
        validateForm.run();

        Runnable closeDialog = dialog::dispose;
        Runnable saveDialog = () -> {
            validateForm.run();
            if (!valid[0]) {
                return;
            }
            result[0] = new ItemFormData(
                    nameField.getText().trim(),
                    categoryField.getText().trim(),
                    Integer.parseInt(quantityField.getText()),
                    Item.Condition.fromString(String.valueOf(conditionBox.getSelectedItem())),
                    notesArea.getText().trim()
            );
            dialog.dispose();
        };
        close.addActionListener(event -> closeDialog.run());
        cancel.addActionListener(event -> closeDialog.run());
        save.addActionListener(event -> saveDialog.run());
        dialog.getRootPane().setDefaultButton(save);
        dialog.getRootPane().registerKeyboardAction(
                event -> closeDialog.run(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        bindEnterToSave(nameField, saveDialog);
        bindEnterToSave(categoryField, saveDialog);
        bindEnterToSave(quantityField, saveDialog);
        bindEnterToSave(conditionBox, saveDialog);
        bindEnterToSave(notesArea, saveDialog);

        decrease.addActionListener(event -> {
            int current = parseQuantityOrMinimum(quantityField.getText());
            quantityField.setText(String.valueOf(Math.max(1, current - 1)));
        });
        increase.addActionListener(event -> {
            int current = parseQuantityOrMinimum(quantityField.getText());
            if (current < Integer.MAX_VALUE) {
                quantityField.setText(String.valueOf(current + 1));
            }
        });

        dialog.setContentPane(content);
        dialog.getRootPane().setBorder(BorderFactory.createEmptyBorder());
        dialog.pack();
        dialog.setSize(540, dialog.getPreferredSize().height);
        dialog.setLocationRelativeTo(owner != null ? owner : this);
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
        runWithDimmedOwner(owner, () -> dialog.setVisible(true));
        return result[0];
    }

    private void runWithDimmedOwner(Window owner, Runnable showDialog) {
        if (!(owner instanceof RootPaneContainer rootPaneContainer)) {
            showDialog.run();
            return;
        }
        Component previousGlassPane = rootPaneContainer.getGlassPane();
        boolean wasVisible = previousGlassPane.isVisible();
        JComponent dim = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setColor(new Color(15, 23, 42, 105));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        rootPaneContainer.setGlassPane(dim);
        dim.setVisible(true);
        try {
            showDialog.run();
        } finally {
            rootPaneContainer.setGlassPane(previousGlassPane);
            previousGlassPane.setVisible(wasVisible);
        }
    }

    private JPanel labeledUpdateField(String labelText, JComponent field, JLabel error) {
        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        group.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(UiStyles.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        group.add(label);
        group.add(Box.createVerticalStrut(6));
        group.add(field);
        if (error != null) {
            error.setAlignmentX(Component.LEFT_ALIGNMENT);
            error.setPreferredSize(new Dimension(0, 17));
            error.setMaximumSize(new Dimension(Integer.MAX_VALUE, 17));
            group.add(Box.createVerticalStrut(2));
            group.add(error);
        }
        return group;
    }

    private void addUpdateFormCell(
            JPanel form, int x, int y, int width, double weight, JPanel component, int horizontalInset
    ) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = x;
        constraints.gridy = y;
        constraints.gridwidth = width;
        constraints.weightx = weight;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.insets = new Insets(0, horizontalInset, 16, horizontalInset);
        form.add(component, constraints);
    }

    private void addUpdateFormCell(JPanel form, int x, int y, int width, double weight, JPanel component) {
        addUpdateFormCell(form, x, y, width, weight, component, 0);
    }

    private void styleUpdateTextField(JTextField field) {
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        field.setForeground(UiStyles.TEXT_PRIMARY);
        field.setBackground(Color.WHITE);
        field.setCaretColor(UiStyles.ACCENT_BLUE_HOVER);
        field.setOpaque(false);
        field.setBorder(new RoundedInputBorder(false, false));
        field.setPreferredSize(new Dimension(0, 44));
        field.setMinimumSize(new Dimension(0, 44));
    }

    private void styleUpdateComboBox(JComboBox<String> combo) {
        combo.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        combo.setForeground(UiStyles.TEXT_PRIMARY);
        combo.setBackground(Color.WHITE);
        combo.setOpaque(false);
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton(new ChevronIcon());
                arrow.setPreferredSize(new Dimension(40, 40));
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setBackground(Color.WHITE);
                arrow.setContentAreaFilled(false);
                arrow.setFocusPainted(false);
                arrow.setFocusable(false);
                return arrow;
            }
        });
        combo.setBorder(new RoundedInputBorder(false, false));
        combo.setPreferredSize(new Dimension(0, 44));
        combo.setMinimumSize(new Dimension(0, 44));
    }

    private JButton stepperButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        button.setForeground(UiStyles.TEXT_PRIMARY);
        button.setBackground(new Color(249, 250, 251));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setPreferredSize(new Dimension(44, 44));
        return button;
    }

    private void styleUpdatePrimaryButton(JButton button) {
        button.setFont(UiStyles.FONT_BOLD.deriveFont(14f));
        button.setForeground(Color.WHITE);
        button.setBackground(UiStyles.ACCENT_BLUE_HOVER);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(136, 44));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.ACCENT_BLUE_HOVER, 1, true),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)
        ));
    }

    private void styleUpdateSecondaryButton(JButton button) {
        button.setFont(UiStyles.FONT_BOLD.deriveFont(14f));
        button.setForeground(UiStyles.TEXT_PRIMARY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(96, 44));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)
        ));
    }

    private JLabel validationLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        label.setForeground(new Color(185, 28, 28));
        return label;
    }

    private void installFocusBorder(JComponent component, Runnable update) {
        component.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                update.run();
            }

            @Override
            public void focusLost(FocusEvent event) {
                update.run();
            }
        });
    }

    private DocumentListener documentListener(Runnable update) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                update.run();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                update.run();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                update.run();
            }
        };
    }

    private void bindEnterToSave(JComponent component, Runnable saveAction) {
        component.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "save-item");
        component.getActionMap().put("save-item", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                saveAction.run();
            }
        });
    }

    private int parseQuantityOrMinimum(String value) {
        try {
            return Math.max(1, Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private static final class DigitsOnlyFilter extends DocumentFilter {
        @Override
        public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
                throws BadLocationException {
            replace(bypass, offset, 0, text, attributes);
        }

        @Override
        public void replace(
                FilterBypass bypass, int offset, int length, String text, AttributeSet attributes
        ) throws BadLocationException {
            String replacement = text == null ? "" : text;
            if (replacement.chars().allMatch(character -> character >= '0' && character <= '9')) {
                super.replace(bypass, offset, length, replacement, attributes);
            }
        }
    }

    private static final class RoundedInputBorder extends javax.swing.border.AbstractBorder {
        private final boolean focused;
        private final boolean invalid;

        private RoundedInputBorder(boolean focused, boolean invalid) {
            this.focused = focused;
            this.invalid = invalid;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(invalid ? new Color(185, 28, 28)
                    : focused ? UiStyles.ACCENT_BLUE_HOVER : new Color(156, 163, 175));
            g2.setStroke(new BasicStroke(focused && !invalid ? 2f : 1f));
            float inset = focused && !invalid ? 1f : 0.5f;
            g2.draw(new RoundRectangle2D.Float(
                    x + inset, y + inset, width - inset * 2 - 1, height - inset * 2 - 1, 8, 8
            ));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(0, 14, 0, 14);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(0, 14, 0, 14);
            return insets;
        }
    }

    private static final class RoundedInfoBorder extends javax.swing.border.AbstractBorder {
        private final Color background;

        private RoundedInfoBorder(Color background) {
            this.background = background;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(background);
            g2.fill(new RoundRectangle2D.Float(x, y, width - 1, height - 1, 8, 8));
            g2.dispose();
        }
    }

    private static final class ChevronIcon implements Icon {
        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.TEXT_SECONDARY);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 4, y + 6, x + 8, y + 10);
            g2.drawLine(x + 8, y + 10, x + 12, y + 6);
            g2.dispose();
        }
    }

    private static final class InfoIcon implements Icon {
        private final boolean good;

        private InfoIcon() {
            this(true);
        }

        private InfoIcon(boolean good) {
            this.good = good;
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(good ? new Color(29, 78, 216) : new Color(146, 64, 14));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(x + 1, y + 1, 14, 14);
            g2.drawLine(x + 8, y + 7, x + 8, y + 12);
            g2.fillOval(x + 7, y + 4, 2, 2);
            g2.dispose();
        }
    }

    private ItemFormData itemForm(
            String title,
            String name,
            String category,
            int quantity,
            Item.Condition condition,
            String note
    ) {
        JTextField n = new JTextField(name, 18);
        JTextField c = new JTextField(category, 18);
        JSpinner q = new JSpinner(new SpinnerNumberModel(Math.max(1, quantity), 1, 9999, 1));
        JComboBox<String> condBox = new JComboBox<>(new String[]{"Good", "Needs Check", "Damaged"});
        condBox.setSelectedItem(condition == null ? "Good" : condition.getLabel());
        UiStyles.styleComboBox(condBox);

        JTextField noteField = new JTextField(note == null ? "" : note, 18);
        UiStyles.styleInput(n);
        UiStyles.styleInput(c);
        UiStyles.styleInput(noteField);

        JLabel condHint = new JLabel("Only 'Good' items can be handed out as available stock.");
        condHint.setFont(UiStyles.FONT_SMALL);
        condHint.setForeground(UiStyles.TEXT_MUTED);

        JPanel p = new JPanel(new GridLayout(5, 2, 8, 8));
        p.setBackground(UiStyles.CARD_BG);
        p.add(new JLabel("Name:")); p.add(n);
        p.add(new JLabel("Category:")); p.add(c);
        p.add(new JLabel("Quantity:")); p.add(q);
        p.add(new JLabel("Condition:")); p.add(condBox);
        p.add(new JLabel("Item Notes:")); p.add(noteField);

        JPanel container = new JPanel(new BorderLayout(0, 6));
        container.setBackground(UiStyles.CARD_BG);
        container.add(p, BorderLayout.CENTER);
        container.add(condHint, BorderLayout.SOUTH);

        int r = JOptionPane.showConfirmDialog(this, container, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return null;
        }

        Item.Condition selectedCond = Item.Condition.fromString(String.valueOf(condBox.getSelectedItem()));
        return new ItemFormData(
                n.getText(),
                c.getText(),
                Integer.parseInt(q.getValue().toString()),
                selectedCond,
                noteField.getText().trim()
        );
    }

    private static final class MaxLengthFilter extends DocumentFilter {
        private final int maximumLength;

        private MaxLengthFilter(int maximumLength) {
            this.maximumLength = maximumLength;
        }

        @Override
        public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
                throws BadLocationException {
            if (text != null && bypass.getDocument().getLength() + text.length() <= maximumLength) {
                super.insertString(bypass, offset, text, attributes);
            }
        }

        @Override
        public void replace(
                FilterBypass bypass, int offset, int length, String text, AttributeSet attributes
        ) throws BadLocationException {
            String replacement = text == null ? "" : text;
            int resultingLength = bypass.getDocument().getLength() - length + replacement.length();
            if (resultingLength <= maximumLength) {
                super.replace(bypass, offset, length, replacement, attributes);
            }
        }
    }

    private static final class EmptyCheckIcon extends JComponent {
        private EmptyCheckIcon() {
            setPreferredSize(new Dimension(48, 48));
            setMinimumSize(new Dimension(48, 48));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiStyles.SUCCESS_BG);
            g2.fillOval(1, 1, 46, 46);
            g2.setColor(UiStyles.STATUS_APPROVED_ICON);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D check = new Path2D.Float();
            check.moveTo(14, 25);
            check.lineTo(21, 32);
            check.lineTo(35, 17);
            g2.draw(check);
            g2.dispose();
        }
    }

}