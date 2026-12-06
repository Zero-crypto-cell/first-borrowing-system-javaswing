package ui;

import model.BorrowRequest;
import model.Item;
import model.RequestStatusCounts;
import service.BorrowingSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Path2D;

public class InstructorRequestPanel extends JPanel {
    private static final String STEP_ITEM = "item";
    private static final String STEP_DETAILS = "details";
    private static final String STEP_REVIEW = "review";

    private final BorrowingSystem system;
    private final CardLayout stepLayout = new CardLayout();
    private final JPanel stepCards = new JPanel(stepLayout);
    private BorrowRequestItemStep itemCatalog;
    private BorrowRequestDetailsPanel detailsStep;
    private BorrowRequestReviewPanel reviewStep;
    private StepProgressBar stepProgressBar;
    private StatusSummaryCard pendingStatusCard;
    private StatusSummaryCard approvedStatusCard;
    private StatusSummaryCard rejectedStatusCard;
    private JLabel selectionSummaryLabel;
    private JLabel feedbackLabel;
    private JButton backButton;
    private JButton nextButton;
    private JButton submitButton;
    private JPanel stickyActionBar;
    private int currentStep = 1;

    public InstructorRequestPanel(BorrowingSystem system) {
        super(new BorderLayout(10, 10));
        this.system = system;
        setBackground(UiStyles.APP_BG);
        setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        buildUI();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshAll();
            }
        });
        refreshRequestStatusCounts();
    }

    public void refreshAll() {
        refreshItems();
        refreshRequestStatusCounts();
        updateSelectionSummary();
    }

    public void refreshItems() {
        if (itemCatalog != null) {
            itemCatalog.refreshItems();
        }
    }

    public void refreshRequestStatusCounts() {
        if (pendingStatusCard == null) {
            return;
        }
        RequestStatusCounts counts = system.getRequestStatusCounts();
        pendingStatusCard.setCount(counts.pending());
        approvedStatusCard.setCount(counts.approved());
        rejectedStatusCard.setCount(counts.rejected());
    }

    private void buildUI() {
        selectionSummaryLabel = new JLabel("No item selected");
        detailsStep = new BorrowRequestDetailsPanel(
                this::inputChanged,
                () -> showStep(1),
                this::advanceStep
        );
        reviewStep = new BorrowRequestReviewPanel(
                () -> showStep(2),
                this::submitRequest,
                confirmed -> updateNavigation()
        );
        itemCatalog = new BorrowRequestItemStep(
                system,
                this::itemSelectionChanged,
                this::inputChanged,
                this::showWarning,
                this::clearFeedback
        );

        stepCards.setOpaque(false);
        stepCards.add(itemCatalog, STEP_ITEM);
        stepCards.add(detailsStep, STEP_DETAILS);
        stepCards.add(reviewStep, STEP_REVIEW);
        add(buildStepHeader(), BorderLayout.NORTH);
        add(stepCards, BorderLayout.CENTER);
        stickyActionBar = buildStickyActionBar();
        add(stickyActionBar, BorderLayout.SOUTH);
        showStep(1);
    }

    private JPanel buildStepHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 7));
        header.setBackground(UiStyles.APP_BG);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setBackground(UiStyles.APP_BG);

        JPanel statusCards = new JPanel(new GridLayout(1, 3, 16, 0));
        statusCards.setOpaque(false);
        pendingStatusCard = new StatusSummaryCard(
                "Pending:",
                RequestStatusIcon.PENDING,
                UiStyles.STATUS_PENDING_BG,
                UiStyles.STATUS_PENDING_BORDER,
                UiStyles.STATUS_PENDING_ICON
        );
        approvedStatusCard = new StatusSummaryCard(
                "Approved:",
                RequestStatusIcon.APPROVED,
                UiStyles.STATUS_APPROVED_BG,
                UiStyles.STATUS_APPROVED_BORDER,
                UiStyles.STATUS_APPROVED_ICON
        );
        rejectedStatusCard = new StatusSummaryCard(
                "Rejected:",
                RequestStatusIcon.REJECTED,
                UiStyles.STATUS_REJECTED_BG,
                UiStyles.STATUS_REJECTED_BORDER,
                UiStyles.STATUS_REJECTED_ICON
        );
        statusCards.add(pendingStatusCard);
        statusCards.add(approvedStatusCard);
        statusCards.add(rejectedStatusCard);
        titleRow.add(statusCards, BorderLayout.CENTER);

        stepProgressBar = new StepProgressBar();
        header.add(titleRow, BorderLayout.NORTH);
        header.add(stepProgressBar, BorderLayout.SOUTH);
        return header;
    }

    private enum RequestStatusIcon {
        PENDING,
        APPROVED,
        REJECTED
    }

    private static final class StatusSummaryCard extends JPanel {
        private final JLabel countLabel = new JLabel("0");

        private StatusSummaryCard(
                String labelText,
                RequestStatusIcon iconType,
                Color background,
                Color borderColor,
                Color iconColor
        ) {
            super(new BorderLayout(9, 0));
            setOpaque(false);
            setPreferredSize(new Dimension(190, 58));
            setBorder(BorderFactory.createCompoundBorder(
                    UiStyles.roundedStatusCardBorder(background, borderColor),
                    BorderFactory.createEmptyBorder(5, 9, 5, 9)
            ));

            JPanel iconGroup = new JPanel(new BorderLayout(8, 0));
            iconGroup.setOpaque(false);
            StatusIcon icon = new StatusIcon(iconType, iconColor);
            iconGroup.add(icon, BorderLayout.WEST);
            JPanel divider = new JPanel();
            divider.setOpaque(true);
            divider.setBackground(borderColor);
            divider.setPreferredSize(new Dimension(1, 32));
            iconGroup.add(divider, BorderLayout.EAST);
            add(iconGroup, BorderLayout.WEST);

            JPanel details = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            details.setOpaque(false);
            JLabel label = new JLabel(labelText);
            label.setFont(UiStyles.FONT_BOLD);
            label.setForeground(UiStyles.TEXT_PRIMARY);
            countLabel.setFont(new Font("SansSerif", Font.BOLD, 23));
            countLabel.setForeground(UiStyles.TEXT_PRIMARY);
            details.add(label);
            details.add(countLabel);
            add(details, BorderLayout.CENTER);
        }

        private void setCount(int count) {
            countLabel.setText(String.valueOf(count));
        }
    }

    private static final class StatusIcon extends JComponent {
        private final RequestStatusIcon type;
        private final Color color;

        private StatusIcon(RequestStatusIcon type, Color color) {
            this.type = type;
            this.color = color;
            setPreferredSize(new Dimension(30, 30));
            setMinimumSize(new Dimension(30, 30));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            int diameter = Math.min(getWidth(), getHeight()) - 2;
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;

            if (type == RequestStatusIcon.PENDING) {
                g2.setColor(UiStyles.STATUS_PENDING_BORDER);
                g2.fillOval(x, y, diameter, diameter);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x + 7, y + 7, diameter - 14, diameter - 14);
                g2.drawLine(x + 14, y + 10, x + 14, y + 15);
                g2.drawLine(x + 14, y + 15, x + 18, y + 17);
            } else {
                g2.setColor(color);
                g2.fillOval(x, y, diameter, diameter);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (type == RequestStatusIcon.APPROVED) {
                    Path2D check = new Path2D.Float();
                    check.moveTo(x + 7, y + 15);
                    check.lineTo(x + 12, y + 20);
                    check.lineTo(x + 22, y + 9);
                    g2.draw(check);
                } else {
                    g2.drawLine(x + 10, y + 10, x + 20, y + 20);
                    g2.drawLine(x + 20, y + 10, x + 10, y + 20);
                }
            }
            g2.dispose();
        }
    }

    private JPanel buildStickyActionBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(UiStyles.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiStyles.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(8, 10, 4, 10)
        ));

        selectionSummaryLabel.setFont(UiStyles.FONT_BOLD);
        selectionSummaryLabel.setForeground(UiStyles.TEXT_PRIMARY);
        JPanel summaryBlock = new JPanel(new BorderLayout(0, 3));
        summaryBlock.setBackground(UiStyles.CARD_BG);
        summaryBlock.add(selectionSummaryLabel, BorderLayout.NORTH);

        feedbackLabel = new JLabel("Choose an item to begin.");
        feedbackLabel.setFont(UiStyles.FONT_SMALL);
        feedbackLabel.setForeground(UiStyles.TEXT_MUTED);
        summaryBlock.add(feedbackLabel, BorderLayout.SOUTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        actions.setBackground(UiStyles.CARD_BG);
        backButton = new JButton("Back");
        nextButton = new JButton("Next");
        submitButton = new JButton("Submit Request");
        UiStyles.styleSecondaryButton(backButton);
        UiStyles.styleSecondaryButton(nextButton);
        UiStyles.stylePrimaryButton(submitButton);
        backButton.addActionListener(e -> showStep(currentStep - 1));
        nextButton.addActionListener(e -> advanceStep());
        submitButton.addActionListener(e -> submitRequest());
        actions.add(backButton);
        actions.add(nextButton);
        actions.add(submitButton);

        bar.add(summaryBlock, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private void itemSelectionChanged(Item item) {
        updateSelectionSummary();
        if (currentStep == 3 && selectionIsValid() && detailsStep.hasValidDetails()) {
            updateReviewSummary();
        }
        updateNavigation();
    }

    private void inputChanged() {
        updateSelectionSummary();
        if (currentStep == 3 && selectionIsValid() && detailsStep.hasValidDetails()) {
            updateReviewSummary();
        }
        updateNavigation();
    }

    private void updateSelectionSummary() {
        if (selectionSummaryLabel == null || itemCatalog == null) {
            return;
        }
        Item item = itemCatalog.selectedItem();
        if (item == null) {
            selectionSummaryLabel.setText("No item selected");
            return;
        }
        selectionSummaryLabel.setText("Selected: " + item.getName()
                + "  ·  Qty: " + itemCatalog.selectedQuantity()
                + "  ·  Available: " + item.getAvailableQuantity());
    }

    private boolean selectionIsValid() {
        return itemCatalog != null && itemCatalog.hasValidSelection();
    }

    private void advanceStep() {
        if (currentStep == 1 && !selectionIsValid()) {
            showWarning("Select an available item and valid quantity.");
            return;
        }
        if (currentStep == 2 && !detailsStep.hasValidDetails()) {
            showWarning("Enter your name, select a room or laboratory, and choose a valid borrow date.");
            return;
        }
        if (currentStep == 2) {
            updateReviewSummary();
        }
        clearFeedback();
        showStep(currentStep + 1);
    }

    private void updateReviewSummary() {
        reviewStep.updateSummary(
                itemCatalog.selectedItem(),
                itemCatalog.selectedQuantity(),
                detailsStep.getDetails()
        );
    }

    private void showStep(int step) {
        currentStep = Math.max(1, Math.min(3, step));
        String card = switch (currentStep) {
            case 1 -> STEP_ITEM;
            case 2 -> STEP_DETAILS;
            default -> STEP_REVIEW;
        };
        stepLayout.show(stepCards, card);
        if (stepProgressBar != null) {
            stepProgressBar.setActiveStep(currentStep);
        }
        updateNavigation();
    }

    private void updateNavigation() {
        if (backButton == null || itemCatalog == null || detailsStep == null) {
            return;
        }
        boolean validItem = selectionIsValid();
        boolean validDetails = detailsStep.hasValidDetails();
        backButton.setVisible(false);
        nextButton.setVisible(currentStep < 3 && currentStep != 2);
        submitButton.setVisible(false);
        nextButton.setEnabled(currentStep == 1 ? validItem : validDetails);
        if (stickyActionBar != null) {
            stickyActionBar.setVisible(currentStep == 1);
        }
        revalidate();
    }

    private void submitRequest() {
        if (!reviewStep.isConfirmed()) {
            reviewStep.showError("Confirm that the request information is correct before submitting.");
            return;
        }
        if (!selectionIsValid() || !detailsStep.hasValidDetails()) {
            reviewStep.showError("Review the selected item, quantity, requester, and borrow date.");
            return;
        }
        Item item = itemCatalog.selectedItem();
        RequestDetails details = detailsStep.getDetails();
        try {
            BorrowRequest request = system.requestBorrow(
                    details.requesterName(),
                    item.getId(),
                    itemCatalog.selectedQuantity(),
                    details.roomLab(),
                    details.borrowDate()
            );
            refreshRequestStatusCounts();
            JOptionPane.showMessageDialog(
                    this,
                    "Request #" + request.getId() + " for " + request.getQuantity() + " "
                            + request.getItem().getName() + " was submitted for approval.",
                    "Request Submitted",
                    JOptionPane.INFORMATION_MESSAGE
            );
            resetWizard();
        } catch (IllegalArgumentException | IllegalStateException e) {
            reviewStep.showError(e.getMessage());
        }
    }

    private void resetWizard() {
        detailsStep.reset();
        itemCatalog.clearSelection();
        refreshItems();
        clearFeedback();
        showStep(1);
        updateSelectionSummary();
    }

    private void showWarning(String message) {
        setFeedback(message, UiStyles.WARN_BG, UiStyles.WARN_FG);
    }

    private void clearFeedback() {
        setFeedback("Choose an item to begin.", UiStyles.CARD_BG, UiStyles.TEXT_MUTED);
    }

    private void setFeedback(String message, Color background, Color foreground) {
        feedbackLabel.setText(message);
        feedbackLabel.setOpaque(true);
        feedbackLabel.setBackground(background);
        feedbackLabel.setForeground(foreground);
    }
}
