package ui;

import model.Item;
import service.BorrowingSystem;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

final class BorrowRequestItemStep extends JPanel {
    private static final int PAGE_SIZE = 12;
    private static final int MIN_CARD_WIDTH = 250;
    private static final Color BLUE = new Color(0x1D4ED8);
    private static final Color PALE_BLUE = new Color(0xEFF6FF);
    private static final Color BORDER = new Color(0xE5E7EB);
    private static final Color MUTED = new Color(0x6B7280);
    private static final Color AMBER = new Color(0xB45309);
    private static final Color RED = new Color(0xB91C1C);
    private static final Color GREEN = new Color(0x15803D);

    private final BorrowingSystem system;
    private final Consumer<Item> onSelectionChange;
    private final Runnable onQuantityChange;
    private final Runnable onContinue;
    private final Consumer<String> showWarning;
    private final Runnable clearWarning;
    private final List<Item> allItems = new ArrayList<>();
    private final List<Item> filteredItems = new ArrayList<>();
    private final Map<String, Integer> knownCategoryCounts = new LinkedHashMap<>();
    private final List<EquipmentCard> visibleCards = new ArrayList<>();
    private final JTextField quantityField = new JTextField("1", 3);
    private final InstructorQuantityControl quantityControl;
    private final ResponsiveCardGrid cardsGrid = new ResponsiveCardGrid();
    private final JPanel paginationButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
    private final JPanel categoryChips = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 8));
    private final JLabel recordRangeLabel = new JLabel();
    private final JLabel selectedNameLabel = new JLabel();
    private final JLabel selectedCategoryLabel = new JLabel();
    private final JTextArea selectedDescription = new JTextArea();
    private final JLabel availabilityValueLabel = new JLabel();
    private final RoundedProgressBar availabilityProgress = new RoundedProgressBar();
    private final JLabel quantityValidationLabel = new JLabel(" ");
    private final JLabel feedbackLabel = new JLabel(" ");
    private final JButton previousPageButton = new JButton("Previous");
    private final JButton nextPageButton = new JButton("Next");
    private final JButton continueButton = new RoundedPrimaryButton("Next: details");
    private JTextField searchField;
    private SearchBox searchBox;
    private JToggleButton availableOnlyButton;
    private JPanel selectedContent;
    private JLabel emptySelectionLabel;
    private JPanel selectionCard;
    private Item selectedItem;
    private String selectedCategory = "All Categories";
    private int currentPage;
    private int selectedQuantity = 1;
    private int gridColumns = 1;
    private boolean quantityWarning;
    private boolean categoryChipsInitialized;

    BorrowRequestItemStep(
            BorrowingSystem system,
            Consumer<Item> onSelectionChange,
            Runnable onQuantityChange,
            Runnable onContinue,
            Consumer<String> showWarning,
            Runnable clearWarning
    ) {
        super(new GridBagLayout());
        this.system = system;
        this.onSelectionChange = onSelectionChange;
        this.onQuantityChange = onQuantityChange;
        this.onContinue = onContinue;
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
        setBackground(new Color(0xF3F4F6));
        buildUI();
        refreshItems();
    }

    void refreshItems() {
        allItems.clear();
        allItems.addAll(system.getAllItems());
        rebuildCategoryChips();

        String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);
        filteredItems.clear();
        for (Item item : allItems) {
            boolean matchesCategory = "All Categories".equals(selectedCategory)
                    || item.getCategory().equalsIgnoreCase(selectedCategory);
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
                quantityWarning = false;
                quantityControl.setQuantityText("1");
                notifySelectionChanged();
            } else {
                selectedItem = refreshedSelection;
            }
        }
        currentPage = Math.max(0, Math.min(currentPage, pageCount() - 1));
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
        clearQuantityWarning();
        updateSelectionCard();
        renderPage();
        notifySelectionChanged();
    }

    void updateContinueButton() {
        continueButton.setEnabled(hasValidSelection());
    }

    void showFeedback(String message, Color foreground) {
        feedbackLabel.setText(message == null || message.isBlank() ? " " : message);
        feedbackLabel.setForeground(foreground);
        feedbackLabel.setVisible(message != null && !message.isBlank());
    }

    void clearFeedback() {
        showFeedback("", MUTED);
    }

    private void buildUI() {
        setOpaque(false);
        JPanel catalogCard = buildCatalogCard();
        selectionCard = buildSelectionCard();

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 1;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 16);
        left.gridwidth = 1;
        add(catalogCard, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 0;
        right.weighty = 0;
        right.fill = GridBagConstraints.HORIZONTAL;
        right.anchor = GridBagConstraints.NORTH;
        right.gridwidth = 1;
        add(selectionCard, right);
    }

    private JPanel buildCatalogCard() {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, BORDER, 12),
                new EmptyBorder(
                        UiStyles.CARD_PADDING, UiStyles.CARD_PADDING,
                        UiStyles.PAGE_PADDING, UiStyles.CARD_PADDING
                )
        ));

        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Choose equipment");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(new Color(0x111827));
        JLabel subtitle = new JLabel("Pick one item to borrow. You can request another afterwards.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(MUTED);

        GridBagConstraints headerRow = new GridBagConstraints();
        headerRow.gridx = 0;
        headerRow.weightx = 1;
        headerRow.anchor = GridBagConstraints.WEST;
        headerRow.fill = GridBagConstraints.HORIZONTAL;
        headerRow.insets = new Insets(0, 0, 4, 0);
        header.add(title, headerRow);
        headerRow.gridy = 1;
        headerRow.insets = new Insets(0, 0, 14, 0);
        header.add(subtitle, headerRow);
        headerRow.gridy = 2;
        headerRow.insets = new Insets(0, 0, 12, 0);
        header.add(buildSearchRow(), headerRow);

        categoryChips.setOpaque(false);
        categoryChips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        categoryChips.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                header.revalidate();
            }
        });
        headerRow.gridy = 3;
        headerRow.insets = new Insets(0, 0, 0, 0);
        header.add(categoryChips, headerRow);

        cardsGrid.setBackground(Color.WHITE);
        cardsGrid.setOpaque(false);
        cardsGrid.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        JScrollPane scroll = new JScrollPane(cardsGrid);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                SwingUtilities.invokeLater(() -> updateGridColumns(scroll.getViewport().getWidth()));
            }
        });
        SwingUtilities.invokeLater(() -> updateGridColumns(scroll.getViewport().getWidth()));

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(buildPagination(), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildSearchRow() {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        searchBox = new SearchBox();
        searchField = new PlaceholderField("Search equipment");
        searchField.setToolTipText("Search by item name, category, or ID");
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        searchField.setForeground(new Color(0x111827));
        searchField.setCaretColor(BLUE);
        searchField.setOpaque(false);
        searchField.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        searchBox.add(new SearchIcon(), BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);
        searchField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                searchBox.setFocused(true);
            }

            @Override
            public void focusLost(FocusEvent event) {
                searchBox.setFocused(false);
            }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                resetPageAndRefresh();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                resetPageAndRefresh();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                resetPageAndRefresh();
            }
        });
        searchBox.setPreferredSize(new Dimension(360, 48));
        searchBox.setMinimumSize(new Dimension(0, 48));
        searchBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        row.add(searchBox, BorderLayout.CENTER);

        availableOnlyButton = new RoundedToggleButton("Available only", true, 8);
        styleToggleChip(availableOnlyButton);
        availableOnlyButton.addActionListener(event -> {
            refreshToggleStyle(availableOnlyButton);
            resetPageAndRefresh();
        });
        availableOnlyButton.setPreferredSize(new Dimension(144, 48));
        availableOnlyButton.setMinimumSize(new Dimension(144, 48));
        availableOnlyButton.setMaximumSize(new Dimension(144, 48));
        row.add(availableOnlyButton, BorderLayout.EAST);
        return row;
    }

    private JPanel buildPagination() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        recordRangeLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        recordRangeLabel.setForeground(MUTED);
        footer.add(recordRangeLabel, BorderLayout.WEST);
        paginationButtons.setOpaque(false);
        previousPageButton.addActionListener(event -> changePage(currentPage - 1));
        nextPageButton.addActionListener(event -> changePage(currentPage + 1));
        footer.add(paginationButtons, BorderLayout.EAST);
        return footer;
    }

    private JPanel buildSelectionCard() {
        JPanel card = new FixedWidthSelectionPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(Color.WHITE, BORDER, 12),
                new EmptyBorder(24, 24, 24, 24)
        ));

        JLabel heading = new JLabel("YOUR SELECTION");
        heading.setFont(new Font("SansSerif", Font.BOLD, 13));
        heading.setForeground(new Color(0x6B7280));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(18));

        emptySelectionLabel = new JLabel("Select an item to continue.");
        emptySelectionLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        emptySelectionLabel.setForeground(MUTED);
        emptySelectionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(emptySelectionLabel);

        selectedContent = buildSelectedContent();
        selectedContent.setAlignmentX(Component.LEFT_ALIGNMENT);
        selectedContent.setVisible(false);
        card.add(selectedContent);
        card.add(Box.createVerticalStrut(10));

        feedbackLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        feedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackLabel.setVisible(false);
        card.add(feedbackLabel);
        card.add(Box.createVerticalStrut(14));

        continueButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        continueButton.setForeground(Color.WHITE);
        continueButton.setBackground(BLUE);
        continueButton.setOpaque(true);
        continueButton.setFocusPainted(false);
        continueButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        continueButton.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        continueButton.setPreferredSize(new Dimension(288, 48));
        continueButton.setMinimumSize(new Dimension(1, 48));
        continueButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        continueButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        continueButton.addActionListener(event -> onContinue.run());
        installFocusRing(continueButton);
        card.add(continueButton);
        updateContinueButton();
        return card;
    }

    private JPanel buildSelectedContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel identity = new JPanel(new BorderLayout(12, 0));
        identity.setOpaque(false);
        EquipmentTile tile = new EquipmentTile(48);
        identity.add(tile, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        selectedNameLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        selectedNameLabel.setForeground(new Color(0x111827));
        selectedNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        selectedCategoryLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        selectedCategoryLabel.setForeground(new Color(0x1E40AF));
        selectedCategoryLabel.setOpaque(false);
        selectedCategoryLabel.setBorder(BorderFactory.createCompoundBorder(
                UiStyles.roundedCardBorder(PALE_BLUE, PALE_BLUE, 16),
                new EmptyBorder(2, 8, 2, 8)
        ));
        selectedCategoryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(selectedNameLabel);
        text.add(Box.createVerticalStrut(6));
        text.add(selectedCategoryLabel);
        identity.add(text, BorderLayout.CENTER);
        identity.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(identity);
        content.add(Box.createVerticalStrut(15));

        selectedDescription.setEditable(false);
        selectedDescription.setFocusable(false);
        selectedDescription.setOpaque(false);
        selectedDescription.setLineWrap(true);
        selectedDescription.setWrapStyleWord(true);
        selectedDescription.setRows(2);
        selectedDescription.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        selectedDescription.setFont(new Font("SansSerif", Font.PLAIN, 14));
        selectedDescription.setForeground(MUTED);
        selectedDescription.setBorder(BorderFactory.createEmptyBorder());
        selectedDescription.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(selectedDescription);
        content.add(Box.createVerticalStrut(18));

        JPanel availabilityRow = new JPanel(new BorderLayout(8, 0));
        availabilityRow.setOpaque(false);
        JLabel availabilityLabel = new JLabel("Availability");
        availabilityLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        availabilityLabel.setForeground(MUTED);
        availabilityValueLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        availabilityValueLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        availabilityRow.add(availabilityLabel, BorderLayout.WEST);
        availabilityRow.add(availabilityValueLabel, BorderLayout.CENTER);
        availabilityRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(availabilityRow);
        content.add(Box.createVerticalStrut(8));
        availabilityProgress.setPreferredSize(new Dimension(288, 8));
        availabilityProgress.setMinimumSize(new Dimension(1, 8));
        availabilityProgress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        availabilityProgress.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(availabilityProgress);
        content.add(Box.createVerticalStrut(18));

        JLabel quantityLabel = new JLabel("Quantity");
        quantityLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        quantityLabel.setForeground(new Color(0x111827));
        quantityLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(quantityLabel);
        content.add(Box.createVerticalStrut(8));
        content.add(buildQuantityStepper());
        content.add(Box.createVerticalStrut(4));
        quantityValidationLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        quantityValidationLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(quantityValidationLabel);
        return content;
    }

    private JPanel buildQuantityStepper() {
        JPanel stepper = new JPanel(new BorderLayout());
        stepper.setOpaque(true);
        stepper.setBackground(Color.WHITE);
        stepper.setBorder(new RoundedOutlineBorder(new Color(0x9CA3AF), 8));
        stepper.setPreferredSize(new Dimension(288, 48));
        stepper.setMinimumSize(new Dimension(1, 48));
        stepper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JButton minus = quantityButton("\u2212", -1);
        JButton plus = quantityButton("+", 1);
        minus.setPreferredSize(new Dimension(52, 48));
        plus.setPreferredSize(new Dimension(52, 48));
        minus.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));
        plus.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER));
        installFocusRing(minus);
        installFocusRing(plus);
        quantityField.setHorizontalAlignment(SwingConstants.CENTER);
        quantityField.setFont(new Font("SansSerif", Font.PLAIN, 15));
        quantityField.setForeground(new Color(0x111827));
        quantityField.setCaretColor(BLUE);
        quantityField.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        quantityField.setToolTipText("Enter a quantity from 1 to the available stock");
        installFocusRing(quantityField);
        stepper.add(minus, BorderLayout.WEST);
        stepper.add(quantityField, BorderLayout.CENTER);
        stepper.add(plus, BorderLayout.EAST);
        stepper.setAlignmentX(Component.LEFT_ALIGNMENT);
        return stepper;
    }

    private JButton quantityButton(String text, int delta) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.PLAIN, 18));
        button.setForeground(new Color(0x374151));
        button.setBackground(new Color(0xF9FAFB));
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> quantityControl.stepQuantity(delta));
        installFocusRing(button);
        return button;
    }

    private void rebuildCategoryChips() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Item item : allItems) {
            counts.merge(item.getCategory(), 1, Integer::sum);
        }
        if (categoryChipsInitialized && counts.equals(knownCategoryCounts)) {
            return;
        }
        categoryChipsInitialized = true;
        knownCategoryCounts.clear();
        knownCategoryCounts.putAll(counts);
        if (!"All Categories".equals(selectedCategory) && !counts.containsKey(selectedCategory)) {
            selectedCategory = "All Categories";
        }

        categoryChips.removeAll();
        ButtonGroup group = new ButtonGroup();
        addCategoryChip(group, "All Categories", "All (" + allItems.size() + ")");
        counts.keySet().forEach(category -> addCategoryChip(group, category, category));
        categoryChips.revalidate();
        categoryChips.repaint();
    }

    private void addCategoryChip(ButtonGroup group, String category, String label) {
        JToggleButton chip = new RoundedToggleButton(label, category.equals(selectedCategory), 18);
        chip.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chip.setForeground(new Color(0x374151));
        chip.setBackground(Color.WHITE);
        chip.setOpaque(false);
        chip.setContentAreaFilled(false);
        chip.setFocusPainted(false);
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.setBorder(BorderFactory.createCompoundBorder(
                new RoundedOutlineBorder(new Color(0xD1D5DB), 18),
                new EmptyBorder(5, 12, 5, 12)
        ));
        chip.setPreferredSize(new Dimension(chip.getPreferredSize().width + 4, 36));
        chip.getModel().addChangeListener(event -> refreshCategoryChipStyle(chip));
        chip.addActionListener(event -> {
            selectedCategory = category;
            currentPage = 0;
            refreshItems();
        });
        group.add(chip);
        categoryChips.add(chip);
        refreshCategoryChipStyle(chip);
        chip.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                refreshCategoryChipStyle(chip);
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                refreshCategoryChipStyle(chip);
            }
        });
    }

    private void refreshCategoryChipStyle(JToggleButton chip) {
        boolean active = chip.isSelected();
        chip.setBackground(active ? BLUE : Color.WHITE);
        chip.setForeground(active ? Color.WHITE : new Color(0x374151));
        chip.setBorder(BorderFactory.createCompoundBorder(
                new RoundedOutlineBorder(chip.hasFocus() && active ? new Color(0x93C5FD)
                        : chip.hasFocus() ? BLUE : active ? BLUE : new Color(0xD1D5DB), 18),
                new EmptyBorder(5, 12, 5, 12)
        ));
    }

    private void styleToggleChip(JToggleButton button) {
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                new RoundedOutlineBorder(new Color(0xD1D5DB), 8),
                new EmptyBorder(5, 12, 5, 12)
        ));
        button.getModel().addChangeListener(event -> refreshToggleStyle(button));
        refreshToggleStyle(button);
        button.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                refreshToggleStyle(button);
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                refreshToggleStyle(button);
            }
        });
    }

    private void refreshToggleStyle(JToggleButton button) {
        boolean selected = button.isSelected();
        button.setBackground(selected ? PALE_BLUE : Color.WHITE);
        button.setForeground(selected ? new Color(0x1E40AF) : new Color(0x374151));
        button.setBorder(BorderFactory.createCompoundBorder(
                new RoundedOutlineBorder(button.hasFocus() ? BLUE
                        : selected ? new Color(0x93C5FD) : new Color(0xD1D5DB), 8),
                new EmptyBorder(5, 12, 5, 12)
        ));
    }

    private void resetPageAndRefresh() {
        currentPage = 0;
        refreshItems();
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
                    this::selectItem,
                    direction -> moveCardFocus(cardFor(item), direction)
            );
            visibleCards.add(card);
            cardsGrid.add(card);
        }
        updateSelectionCard();
        updatePagination();
        cardsGrid.revalidate();
        cardsGrid.repaint();
    }

    private EquipmentCard cardFor(Item item) {
        return visibleCards.stream()
                .filter(card -> card.item().getId() == item.getId())
                .findFirst()
                .orElse(null);
    }

    private void moveCardFocus(EquipmentCard current, String direction) {
        if (current == null) {
            return;
        }
        int index = visibleCards.indexOf(current);
        int delta = switch (direction) {
            case "LEFT" -> -1;
            case "RIGHT" -> 1;
            case "UP" -> -gridColumns;
            default -> gridColumns;
        };
        int target = index + delta;
        while (target >= 0 && target < visibleCards.size()) {
            if ((direction.equals("LEFT") || direction.equals("RIGHT"))
                    && target / gridColumns != index / gridColumns) {
                return;
            }
            EquipmentCard candidate = visibleCards.get(target);
            if (candidate.isSelectable()) {
                candidate.requestFocusInWindow();
                return;
            }
            target += delta;
        }
    }

    private void updateGridColumns(int availableWidth) {
        if (availableWidth <= 0) {
            return;
        }
        int columns = Math.max(1, (availableWidth + 12) / (MIN_CARD_WIDTH + 12));
        if (columns != gridColumns) {
            gridColumns = columns;
            cardsGrid.setLayout(new GridLayout(0, gridColumns, 12, 12));
            renderPage();
        }
    }

    private void updatePagination() {
        int total = filteredItems.size();
        int firstRecord = total == 0 ? 0 : currentPage * PAGE_SIZE + 1;
        int lastRecord = total == 0 ? 0 : Math.min(firstRecord + PAGE_SIZE - 1, total);
        recordRangeLabel.setText("Showing " + firstRecord + "\u2013" + lastRecord + " of " + total);
        paginationButtons.removeAll();

        previousPageButton.setEnabled(currentPage > 0);
        stylePaginationButton(previousPageButton, false);
        paginationButtons.add(previousPageButton);

        for (int page : visiblePageNumbers(pageCount())) {
            boolean active = page == currentPage;
            JButton pageButton = new RoundedPageButton(String.valueOf(page + 1), active);
            pageButton.setFont(new Font("SansSerif", Font.BOLD, 13));
            pageButton.setForeground(active ? Color.WHITE : new Color(0x374151));
            pageButton.setBackground(active ? BLUE : Color.WHITE);
            pageButton.setOpaque(false);
            pageButton.setFocusPainted(false);
            pageButton.setPreferredSize(new Dimension(44, 44));
            pageButton.setBorder(new RoundedOutlineBorder(active ? BLUE : new Color(0xD1D5DB), 8));
            pageButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            pageButton.getAccessibleContext().setAccessibleName("Page " + (page + 1));
            pageButton.addActionListener(event -> changePage(page));
            installFocusRing(pageButton);
            paginationButtons.add(pageButton);
        }

        nextPageButton.setEnabled(currentPage < pageCount() - 1);
        stylePaginationButton(nextPageButton, false);
        paginationButtons.add(nextPageButton);
        paginationButtons.revalidate();
        paginationButtons.repaint();
    }

    private void stylePaginationButton(JButton button, boolean primary) {
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setForeground(primary ? Color.WHITE : new Color(0x374151));
        button.setBackground(primary ? BLUE : Color.WHITE);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(button.getText().equals("Previous") || button.getText().equals("Next")
                ? 82 : 44, 44));
        button.setBorder(new RoundedOutlineBorder(primary ? BLUE : new Color(0xD1D5DB), 8));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        installFocusRing(button);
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
            for (EquipmentCard card : visibleCards) {
                card.setSelected(card.item().getId() == item.getId());
            }
            updateSelectionCard();
            return;
        }
        selectedItem = item;
        selectedQuantity = 1;
        quantityWarning = false;
        clearQuantityWarning();
        quantityControl.setQuantityText("1");
        updateSelectionCard();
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

    private void updateSelectionCard() {
        boolean selected = selectedItem != null;
        emptySelectionLabel.setVisible(!selected);
        selectedContent.setVisible(selected);
        continueButton.setEnabled(hasValidSelection());
        if (selected) {
            selectedNameLabel.setText(selectedItem.getName());
            selectedCategoryLabel.setText(selectedItem.getCategory());
            String note = selectedItem.getConditionNote();
            selectedDescription.setText(note == null || note.isBlank()
                    ? "Default CCS classroom and lab stock"
                    : note);
            int available = selectedAvailableQuantity();
            int total = selectedItem.getTotalQuantity();
            availabilityValueLabel.setText(available + " of " + total + " available");
            Color stockColor = available <= 2 ? AMBER : GREEN;
            availabilityValueLabel.setForeground(stockColor);
            availabilityProgress.setRange(total, available, stockColor);
            boolean canBorrow = available > 0;
            quantityField.setEnabled(canBorrow);
            quantityField.setEditable(canBorrow);
            if (quantityField.getParent() instanceof JPanel stepper) {
                for (Component component : stepper.getComponents()) {
                    if (component instanceof JButton button) {
                        button.setEnabled(canBorrow);
                    }
                }
            }
            quantityValidationLabel.setText(canBorrow
                    ? (quantityWarning ? quantityValidationLabel.getText() : " ")
                    : "This item is not available for borrowing.");
            quantityValidationLabel.setForeground(canBorrow ? AMBER : RED);
        } else {
            selectedNameLabel.setText("");
            selectedCategoryLabel.setText("");
            selectedDescription.setText("");
            availabilityValueLabel.setText("");
            availabilityProgress.setRange(1, 0, GREEN);
            quantityField.setEnabled(false);
            quantityField.setEditable(false);
            quantityValidationLabel.setText(" ");
        }
        selectedContent.revalidate();
        selectedContent.repaint();
        selectionCard.revalidate();
        selectionCard.repaint();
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
        if (selectedQuantity < 1) {
            showQuantityWarning("Enter a quantity of at least 1.");
        } else if (quantityWarning) {
            clearQuantityWarning();
        }
        updateSelectionCard();
        onQuantityChange.run();
    }

    private void showQuantityWarning(String message) {
        quantityWarning = true;
        quantityValidationLabel.setText(message);
        quantityValidationLabel.setForeground(AMBER);
        if (selectedItem != null) {
            showWarning.accept(message);
        }
    }

    private void clearQuantityWarning() {
        quantityWarning = false;
        quantityValidationLabel.setText(" ");
        quantityValidationLabel.setForeground(MUTED);
        clearWarning.run();
    }

    private void notifySelectionChanged() {
        onSelectionChange.accept(selectedItem);
    }

    private void installFocusRing(JComponent component) {
        if (component instanceof AbstractButton button) {
            button.setFocusPainted(false);
        }
        if (!(component.getBorder() instanceof FocusRingBorder)) {
            component.setBorder(new FocusRingBorder(component.getBorder()));
        }
    }

    private static final class FocusRingBorder extends AbstractBorder {
        private final Border delegate;

        private FocusRingBorder(Border delegate) {
            this.delegate = delegate;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            if (delegate != null) {
                delegate.paintBorder(component, graphics, x, y, width, height);
            }
            if (component.hasFocus()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(BLUE);
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(x + 2, y + 2, Math.max(0, width - 5), Math.max(0, height - 5), 8, 8);
                g.dispose();
            }
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return delegate == null ? new Insets(2, 2, 2, 2) : delegate.getBorderInsets(component);
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            if (delegate == null) {
                insets.set(2, 2, 2, 2);
            } else {
                Insets delegateInsets = delegate.getBorderInsets(component);
                insets.set(delegateInsets.top, delegateInsets.left, delegateInsets.bottom, delegateInsets.right);
            }
            return insets;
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
            Dimension minimum = layoutSize(target, false);
            minimum.width -= getHgap() + 1;
            return minimum;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getSize().width;
                Container parent = target.getParent();
                if (targetWidth == 0 && parent != null) {
                    targetWidth = parent.getSize().width;
                }
                if (targetWidth <= 0) {
                    targetWidth = 560;
                }

                Insets insets = target.getInsets();
                int maxWidth = targetWidth - insets.left - insets.right - getHgap() * 2;
                int rowWidth = 0;
                int rowHeight = 0;
                int width = 0;
                int height = 0;
                boolean hasComponent = false;
                for (Component component : target.getComponents()) {
                    if (!component.isVisible()) {
                        continue;
                    }
                    Dimension size = preferred ? component.getPreferredSize() : component.getMinimumSize();
                    if (rowWidth > 0 && rowWidth + getHgap() + size.width > maxWidth) {
                        width = Math.max(width, rowWidth);
                        height += rowHeight + getVgap();
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    if (rowWidth > 0) {
                        rowWidth += getHgap();
                    }
                    rowWidth += size.width;
                    rowHeight = Math.max(rowHeight, size.height);
                    hasComponent = true;
                }
                if (hasComponent) {
                    width = Math.max(width, rowWidth);
                    height += rowHeight;
                }
                return new Dimension(
                        width + insets.left + insets.right + getHgap() * 2,
                        height + insets.top + insets.bottom + getVgap() * 2
                );
            }
        }
    }

    private static final class ResponsiveCardGrid extends JPanel implements Scrollable {
        private ResponsiveCardGrid() {
            super(new GridLayout(0, 3, 12, 12));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(600, 400);
        }

        @Override
        public Dimension getMinimumSize() {
            Dimension minimum = super.getMinimumSize();
            return new Dimension(0, minimum.height);
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, visibleRect.height - 48);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class FixedWidthSelectionPanel extends JPanel {
        private FixedWidthSelectionPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(340, super.getPreferredSize().height);
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(340, super.getMinimumSize().height);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(340, Integer.MAX_VALUE);
        }
    }

    private static final class PlaceholderField extends JTextField {
        private final String placeholder;

        private PlaceholderField(String placeholder) {
            this.placeholder = placeholder;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(new Color(0x6B7280));
                g.setFont(getFont());
                Insets insets = getInsets();
                g.drawString(placeholder, insets.left, getHeight() / 2 + g.getFontMetrics().getAscent() / 2 - 2);
                g.dispose();
            }
        }
    }

    private static final class SearchBox extends JPanel {
        private boolean focused;

        private SearchBox() {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 10));
        }

        void setFocused(boolean focused) {
            this.focused = focused;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 8, 8));
            g.setColor(focused ? BLUE : new Color(0x9CA3AF));
            g.setStroke(new BasicStroke(focused ? 2f : 1f));
            g.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class SearchIcon extends JComponent {
        private SearchIcon() {
            setPreferredSize(new Dimension(18, 18));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x6B7280));
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawOval(2, 2, 10, 10);
            g.drawLine(11, 11, 16, 16);
            g.dispose();
        }
    }

    private static final class RoundedPrimaryButton extends JButton {
        private RoundedPrimaryButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(isEnabled() ? BLUE : new Color(0x6B8FE5));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedToggleButton extends JToggleButton {
        private final int radius;

        private RoundedToggleButton(String text, boolean selected, int radius) {
            super(text, selected);
            this.radius = radius;
            setContentAreaFilled(false);
            setOpaque(false);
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

    private static final class RoundedPageButton extends JButton {
        private final boolean active;

        private RoundedPageButton(String text, boolean active) {
            super(text);
            this.active = active;
            setContentAreaFilled(false);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(active ? BLUE : Color.WHITE);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class EquipmentTile extends JComponent {
        private final int size;

        private EquipmentTile(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xDBEAFE));
            g.fillRoundRect(0, 0, size, size, 10, 10);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = size / 5;
            int right = size - left;
            int center = size / 2;
            int peak = size / 6;
            int top = size / 3;
            int bottom = size * 2 / 3;
            g.drawLine(center, peak, right, top);
            g.drawLine(right, top, right, bottom);
            g.drawLine(right, bottom, center, size - peak);
            g.drawLine(center, size - peak, left, bottom);
            g.drawLine(left, bottom, left, top);
            g.drawLine(left, top, center, peak);
            g.drawLine(center, peak, center, size / 2);
            g.dispose();
        }
    }

    private static final class RoundedProgressBar extends JComponent {
        private int total = 1;
        private int available;
        private Color fill = GREEN;

        void setRange(int total, int available, Color fill) {
            this.total = Math.max(1, total);
            this.available = Math.max(0, Math.min(total, available));
            this.fill = fill;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = Math.max(0, getWidth());
            int height = Math.max(0, getHeight());
            g.setColor(new Color(0xE5E7EB));
            g.fillRoundRect(0, 0, width, height, height, height);
            int fillWidth = (int) Math.round(width * (available / (double) total));
            if (fillWidth > 0) {
                g.setColor(fill);
                g.fillRoundRect(0, 0, fillWidth, height, height, height);
            }
            g.dispose();
        }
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
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            if (component.hasFocus()) {
                g.setColor(BLUE);
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(x + 2, y + 2, Math.max(0, width - 5), Math.max(0, height - 5),
                        Math.max(4, radius - 2), Math.max(4, radius - 2));
            }
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 1, 1, 1);
        }
    }
}
