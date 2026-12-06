package ui;

import model.Item;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

final class BorrowRequestItemStep extends JPanel {
    private static final int PAGE_SIZE = 12;

    private final BorrowingSystem system;
    private final Consumer<Item> onSelectionChange;
    private final Runnable onQuantityChange;
    private final Consumer<String> showWarning;
    private final Runnable clearWarning;
    private final List<Item> filteredItems = new ArrayList<>();
    private final List<EquipmentCard> visibleCards = new ArrayList<>();
    private final JTextField quantityField = new JTextField("1", 3);
    private final InstructorQuantityControl quantityControl;
    private final JPanel cardsGrid = new JPanel(new GridLayout(4, 3, 16, 4));
    private final JPanel selectedDetails = new JPanel(new BorderLayout(12, 0));
    private final JPanel paginationButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
    private final JLabel resultCountLabel = new JLabel();
    private final JLabel recordRangeLabel = new JLabel();
    private final JLabel selectedNameLabel = new JLabel("Select an item to view details");
    private final JLabel selectedNoteLabel = new JLabel("Choose a card to continue.");
    private final JLabel availableLabel = new JLabel("Available: —");
    private final JLabel quantityValidationLabel = new JLabel(" ");
    private final JButton previousPageButton = new JButton("Previous");
    private final JButton nextPageButton = new JButton("Next");
    private JComboBox<String> categoryFilter;
    private JTextField searchField;
    private JToggleButton availableOnlyButton;
    private JPanel selectedDetailsContent;
    private Item selectedItem;
    private int currentPage;
    private int selectedQuantity = 1;
    private boolean rebuildingCategories;
    private boolean quantityWarning;

    BorrowRequestItemStep(
            BorrowingSystem system,
            Consumer<Item> onSelectionChange,
            Runnable onQuantityChange,
            Consumer<String> showWarning,
            Runnable clearWarning
    ) {
        super(new BorderLayout(0, 8));
        this.system = system;
        this.onSelectionChange = onSelectionChange;
        this.onQuantityChange = onQuantityChange;
        this.showWarning = showWarning;
        this.clearWarning = clearWarning;
        quantityControl = new InstructorQuantityControl(
                quantityField,
                this::selectedAvailableQuantity,
                this::showQuantityWarning,
                this::clearQuantityWarning,
                () -> quantityWarning,
                this::quantityChanged
        );
        setBackground(UiStyles.ITEM_GRID_BG);
        buildUI();
        refreshItems();
    }

    void refreshItems() {
        String preferredCategory = categoryFilter.getSelectedItem() == null
                ? "All Categories"
                : categoryFilter.getSelectedItem().toString();
        List<Item> allItems = system.getAllItems();
        rebuildCategoryOptions(allItems, preferredCategory);

        String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String category = String.valueOf(categoryFilter.getSelectedItem());
        filteredItems.clear();
        for (Item item : allItems) {
            boolean matchesCategory = "All Categories".equals(category)
                    || item.getCategory().equalsIgnoreCase(category);
            boolean matchesKeyword = keyword.isEmpty()
                    || item.getName().toLowerCase(Locale.ROOT).contains(keyword)
                    || item.getCategory().toLowerCase(Locale.ROOT).contains(keyword)
                    || String.valueOf(item.getId()).equals(keyword);
            boolean available = item.getCondition() == Item.Condition.GOOD
                    && item.getAvailableQuantity() > 0;
            if (matchesCategory && matchesKeyword
                    && (!availableOnlyButton.isSelected() || available)) {
                filteredItems.add(item);
            }
        }

        if (selectedItem != null) {
            Item refreshedSelection = filteredItems.stream()
                    .filter(item -> item.getId() == selectedItem.getId())
                    .findFirst()
                    .orElse(null);
            if (refreshedSelection == null) {
                selectedItem = null;
                selectedQuantity = 1;
                quantityControl.setQuantityText("1");
                notifySelectionChanged();
            } else {
                selectedItem = refreshedSelection;
            }
        }
        int pageCount = pageCount();
        currentPage = Math.max(0, Math.min(currentPage, pageCount - 1));
        if (selectedItem != null) {
            int selectedIndex = indexOfSelectedItem();
            if (selectedIndex >= 0) {
                currentPage = selectedIndex / PAGE_SIZE;
            }
            if (selectedQuantity > selectedAvailableQuantity() && selectedAvailableQuantity() > 0) {
                selectedQuantity = selectedAvailableQuantity();
                quantityControl.setQuantityText(String.valueOf(selectedQuantity));
            }
        }
        renderPage();
        resultCountLabel.setText(filteredItems.size() + " item" + (filteredItems.size() == 1 ? "" : "s"));
    }

    Item selectedItem() {
        return selectedItem;
    }

    int selectedQuantity() {
        return selectedItem == null ? 0 : quantityControl.parseCurrentQuantity(0);
    }

    boolean hasValidSelection() {
        return selectedItem != null
                && selectedAvailableQuantity() > 0
                && selectedQuantity() >= 1
                && selectedQuantity() <= selectedAvailableQuantity();
    }

    void clearSelection() {
        selectedItem = null;
        selectedQuantity = 1;
        quantityWarning = false;
        quantityControl.setQuantityText("1");
        updateSelectedDetails();
        renderPage();
        notifySelectionChanged();
    }

    private void buildUI() {
        JPanel header = new JPanel(new BorderLayout(0, 7));
        header.setBackground(UiStyles.ITEM_GRID_BG);

        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        JLabel title = new JLabel("Choose Equipment");
        title.setFont(UiStyles.FONT_SECTION);
        title.setForeground(UiStyles.TEXT_PRIMARY);
        resultCountLabel.setFont(UiStyles.FONT_SMALL);
        resultCountLabel.setForeground(UiStyles.TEXT_MUTED);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(resultCountLabel, BorderLayout.EAST);

        JPanel filters = new JPanel(new GridBagLayout());
        filters.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 7);
        c.fill = GridBagConstraints.HORIZONTAL;

        searchField = new JTextField();
        searchField.setToolTipText("Search by item name, category, or ID");
        UiStyles.styleInput(searchField);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                resetPageAndRefresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                resetPageAndRefresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                resetPageAndRefresh();
            }
        });

        categoryFilter = new JComboBox<>(new String[]{"All Categories"});
        UiStyles.styleComboBox(categoryFilter);
        categoryFilter.addActionListener(e -> {
            if (!rebuildingCategories) {
                resetPageAndRefresh();
            }
        });

        availableOnlyButton = new JToggleButton("Available Only", true);
        UiStyles.styleChipButton(availableOnlyButton);
        availableOnlyButton.addActionListener(e -> resetPageAndRefresh());

        c.gridx = 0;
        c.weightx = 1;
        filters.add(searchField, c);
        c.gridx = 1;
        c.weightx = 0.7;
        filters.add(categoryFilter, c);
        c.gridx = 2;
        c.weightx = 0;
        c.insets = new Insets(0, 0, 0, 0);
        filters.add(availableOnlyButton, c);
        header.add(titleRow, BorderLayout.NORTH);
        header.add(filters, BorderLayout.SOUTH);

        cardsGrid.setBackground(UiStyles.ITEM_GRID_BG);
        JPanel footer = buildCatalogFooter();

        add(header, BorderLayout.NORTH);
        add(cardsGrid, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildCatalogFooter() {
        JPanel footer = new JPanel(new BorderLayout(0, 5));
        footer.setOpaque(false);

        selectedDetails.setOpaque(false);
        selectedDetails.setBorder(UiStyles.roundedCardBorder(
                Color.WHITE,
                UiStyles.BORDER_SUBTLE,
                14
        ));
        selectedDetailsContent = new JPanel(new BorderLayout(10, 0));
        selectedDetailsContent.setOpaque(false);
        selectedDetailsContent.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JPanel detailText = new JPanel(new GridLayout(2, 1, 0, 1));
        detailText.setOpaque(false);
        selectedNameLabel.setFont(UiStyles.FONT_BOLD);
        selectedNameLabel.setForeground(UiStyles.TEXT_PRIMARY);
        selectedNoteLabel.setFont(UiStyles.FONT_SMALL);
        selectedNoteLabel.setForeground(UiStyles.TEXT_SECONDARY);
        detailText.add(selectedNameLabel);
        detailText.add(selectedNoteLabel);
        selectedDetailsContent.add(detailText, BorderLayout.CENTER);

        JPanel quantityGroup = new JPanel(new BorderLayout(0, 2));
        quantityGroup.setOpaque(false);
        availableLabel.setFont(UiStyles.FONT_SMALL);
        availableLabel.setForeground(UiStyles.SUCCESS_FG);
        JPanel quantityRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        quantityRow.setOpaque(false);
        JLabel quantityLabel = new JLabel("Quantity");
        quantityLabel.setFont(UiStyles.FONT_SMALL);
        quantityLabel.setForeground(UiStyles.TEXT_SECONDARY);
        JButton minusButton = quantityButton("-");
        JButton plusButton = quantityButton("+");
        quantityField.setColumns(3);
        quantityField.setPreferredSize(new Dimension(48, 28));
        quantityField.setHorizontalAlignment(SwingConstants.CENTER);
        UiStyles.styleInput(quantityField);
        quantityRow.add(quantityLabel);
        quantityRow.add(minusButton);
        quantityRow.add(quantityField);
        quantityRow.add(plusButton);
        quantityGroup.add(availableLabel, BorderLayout.NORTH);
        quantityGroup.add(quantityRow, BorderLayout.SOUTH);
        selectedDetailsContent.add(quantityGroup, BorderLayout.EAST);

        quantityValidationLabel.setFont(UiStyles.FONT_SMALL);
        quantityValidationLabel.setForeground(UiStyles.WARN_FG);
        selectedDetailsContent.add(quantityValidationLabel, BorderLayout.SOUTH);
        selectedDetails.add(selectedDetailsContent, BorderLayout.CENTER);
        selectedDetails.setVisible(false);

        JPanel paginationRow = new JPanel(new BorderLayout(8, 0));
        paginationRow.setOpaque(false);
        paginationRow.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, UiStyles.BORDER_SUBTLE, 12),
                BorderFactory.createEmptyBorder(3, 10, 3, 7)
        ));
        recordRangeLabel.setFont(UiStyles.FONT_SMALL);
        recordRangeLabel.setForeground(UiStyles.TEXT_SECONDARY);
        paginationRow.add(recordRangeLabel, BorderLayout.WEST);
        paginationButtons.setOpaque(false);
        styleArrowButton(previousPageButton, true);
        styleArrowButton(nextPageButton, false);
        previousPageButton.addActionListener(e -> changePage(currentPage - 1));
        nextPageButton.addActionListener(e -> changePage(currentPage + 1));
        paginationButtons.add(previousPageButton);
        paginationButtons.add(nextPageButton);
        paginationRow.add(paginationButtons, BorderLayout.EAST);

        footer.add(paginationRow, BorderLayout.NORTH);
        footer.add(selectedDetails, BorderLayout.SOUTH);
        return footer;
    }

    private JButton quantityButton(String text) {
        JButton button = new JButton(text);
        UiStyles.styleSecondaryButton(button);
        button.setPreferredSize(new Dimension(30, 28));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiStyles.BORDER_SUBTLE, 1, true),
                BorderFactory.createEmptyBorder(3, 7, 3, 7)
        ));
        button.addActionListener(e -> quantityControl.stepQuantity("-".equals(text) ? -1 : 1));
        return button;
    }

    private void styleArrowButton(JButton button, boolean previous) {
        button.setFont(UiStyles.FONT_BOLD);
        button.setForeground(UiStyles.TEXT_SECONDARY);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setIcon(new ChevronIcon(previous));
        button.setIconTextGap(5);
        button.setHorizontalTextPosition(previous ? SwingConstants.RIGHT : SwingConstants.LEFT);
        button.setRolloverEnabled(true);
        button.getModel().addChangeListener(e -> button.setForeground(
                button.isEnabled() && button.getModel().isRollover()
                        ? UiStyles.ACCENT_BLUE_HOVER
                        : UiStyles.TEXT_SECONDARY
        ));
    }

    private void resetPageAndRefresh() {
        currentPage = 0;
        refreshItems();
    }

    private void rebuildCategoryOptions(List<Item> items, String preferred) {
        Set<String> categories = new LinkedHashSet<>();
        categories.add("All Categories");
        for (Item item : items) {
            if (item.getCategory() != null && !item.getCategory().isBlank()) {
                categories.add(item.getCategory().trim());
            }
        }
        rebuildingCategories = true;
        categoryFilter.removeAllItems();
        for (String category : categories) {
            categoryFilter.addItem(category);
        }
        categoryFilter.setSelectedItem(categories.contains(preferred) ? preferred : "All Categories");
        rebuildingCategories = false;
    }

    private void renderPage() {
        cardsGrid.removeAll();
        visibleCards.clear();
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredItems.size());
        for (Item item : filteredItems.subList(start, end)) {
            EquipmentCard card = new EquipmentCard(
                    item,
                    selectedItem != null && item.getId() == selectedItem.getId(),
                    this::selectItem
            );
            visibleCards.add(card);
            cardsGrid.add(card);
        }
        updateSelectedDetails();
        updatePagination();
        cardsGrid.revalidate();
        cardsGrid.repaint();
    }

    private void updatePagination() {
        int pages = pageCount();
        previousPageButton.setEnabled(currentPage > 0);
        nextPageButton.setEnabled(currentPage < pages - 1);
        int total = filteredItems.size();
        int firstRecord = total == 0 ? 0 : currentPage * PAGE_SIZE + 1;
        int lastRecord = total == 0 ? 0 : Math.min(firstRecord + PAGE_SIZE - 1, total);
        recordRangeLabel.setText("Showing " + firstRecord + "\u2013" + lastRecord + " of " + total + " records");
        paginationButtons.removeAll();
        paginationButtons.add(previousPageButton);

        List<Integer> visiblePages = visiblePageNumbers(pages);
        int previousPage = -1;
        for (int page : visiblePages) {
            if (previousPage >= 0 && page - previousPage > 1) {
                JLabel ellipsis = new JLabel("...");
                ellipsis.setFont(UiStyles.FONT_SMALL);
                ellipsis.setForeground(UiStyles.TEXT_MUTED);
                paginationButtons.add(ellipsis);
            }
            JButton pageButton = new JButton(String.valueOf(page + 1));
            boolean active = page == currentPage;
            pageButton.setFont(UiStyles.FONT_BOLD);
            pageButton.setForeground(active ? Color.WHITE : UiStyles.TEXT_SECONDARY);
            pageButton.setBackground(active ? UiStyles.ACCENT_BLUE_HOVER : Color.WHITE);
            pageButton.setOpaque(true);
            pageButton.setFocusPainted(false);
            pageButton.setBorder(BorderFactory.createLineBorder(
                    active ? UiStyles.ACCENT_BLUE_HOVER : UiStyles.BORDER_SUBTLE,
                    1,
                    true
            ));
            pageButton.setPreferredSize(new Dimension(30, 28));
            pageButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            int targetPage = page;
            pageButton.addActionListener(e -> changePage(targetPage));
            paginationButtons.add(pageButton);
            previousPage = page;
        }
        paginationButtons.add(nextPageButton);
        paginationButtons.revalidate();
        paginationButtons.repaint();
    }

    private List<Integer> visiblePageNumbers(int pages) {
        Set<Integer> visible = new LinkedHashSet<>();
        if (pages <= 5) {
            for (int page = 0; page < pages; page++) {
                visible.add(page);
            }
        } else {
            visible.add(0);
            int firstNearbyPage = Math.max(1, currentPage <= 1 ? 1 : currentPage - 1);
            int lastNearbyPage = Math.min(pages - 2, Math.max(currentPage + 1, 2));
            for (int page = firstNearbyPage; page <= lastNearbyPage; page++) {
                visible.add(page);
            }
            visible.add(pages - 1);
        }
        return new ArrayList<>(visible);
    }

    private int pageCount() {
        return Math.max(1, (filteredItems.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void changePage(int page) {
        if (page < 0 || page >= pageCount() || page == currentPage) {
            return;
        }
        currentPage = page;
        renderPage();
    }

    private int indexOfSelectedItem() {
        if (selectedItem == null) {
            return -1;
        }
        for (int i = 0; i < filteredItems.size(); i++) {
            if (filteredItems.get(i).getId() == selectedItem.getId()) {
                return i;
            }
        }
        return -1;
    }

    private void selectItem(Item item) {
        if (selectedItem != null && selectedItem.getId() == item.getId()) {
            updateSelectedDetails();
            return;
        }
        selectedItem = item;
        selectedQuantity = 1;
        quantityWarning = false;
        quantityControl.setQuantityText("1");
        clearQuantityWarning();
        updateSelectedDetails();
        for (EquipmentCard card : visibleCards) {
            card.setSelected(card.item().getId() == item.getId());
        }
        notifySelectionChanged();
        onQuantityChange.run();
        if (selectedAvailableQuantity() <= 0) {
            showWarning.accept("This item has no available stock.");
        } else {
            clearWarning.run();
        }
    }

    private void updateSelectedDetails() {
        boolean selected = selectedItem != null;
        selectedDetails.setVisible(selected);
        if (selected) {
            selectedNameLabel.setText(selectedItem.getName());
            String note = selectedItem.getConditionNote();
            selectedNoteLabel.setText(note == null || note.isBlank()
                    ? "No additional item details."
                    : note);
            int available = selectedAvailableQuantity();
            availableLabel.setText("Available: " + available + " / " + selectedItem.getTotalQuantity());
            availableLabel.setForeground(available > 0 ? UiStyles.SUCCESS_FG : UiStyles.TEXT_MUTED);
            quantityField.setEnabled(available > 0);
            quantityValidationLabel.setText(available > 0 ? " " : "Out of stock or unavailable condition");
            quantityValidationLabel.setForeground(available > 0 ? UiStyles.TEXT_MUTED : UiStyles.ERROR_FG);
        } else {
            selectedNameLabel.setText("Select an item to view details");
            selectedNoteLabel.setText("Choose a card to continue.");
            availableLabel.setText("Available: —");
            quantityField.setEnabled(false);
            quantityValidationLabel.setText(" ");
        }
        selectedDetails.revalidate();
        selectedDetails.repaint();
    }

    private int selectedAvailableQuantity() {
        if (selectedItem == null || selectedItem.getCondition() != Item.Condition.GOOD) {
            return 0;
        }
        return selectedItem.getAvailableQuantity();
    }

    private void quantityChanged() {
        if (selectedItem == null) {
            return;
        }
        selectedQuantity = quantityControl.parseCurrentQuantity(0);
        updateSelectedDetails();
        if (selectedQuantity < 1) {
            showQuantityWarning("Enter a quantity of at least 1.");
        } else if (quantityWarning) {
            clearQuantityWarning();
        }
        onQuantityChange.run();
    }

    private void showQuantityWarning(String message) {
        quantityWarning = true;
        quantityValidationLabel.setText(message);
        quantityValidationLabel.setForeground(UiStyles.WARN_FG);
        if (selectedItem != null) {
            showWarning.accept(message);
        }
    }

    private void clearQuantityWarning() {
        quantityWarning = false;
        if (selectedAvailableQuantity() > 0) {
            quantityValidationLabel.setText(" ");
        }
        if (selectedItem != null) {
            clearWarning.run();
        }
    }

    private void notifySelectionChanged() {
        onSelectionChange.accept(selectedItem);
    }

    private static final class ChevronIcon implements Icon {
        private final boolean previous;

        private ChevronIcon(boolean previous) {
            this.previous = previous;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(component.isEnabled() ? component.getForeground() : UiStyles.TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int direction = previous ? -1 : 1;
            int centerX = x + 5;
            int centerY = y + 6;
            g2.drawLine(centerX - direction * 2, centerY - 4, centerX + direction * 2, centerY);
            g2.drawLine(centerX + direction * 2, centerY, centerX - direction * 2, centerY + 4);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }
}
