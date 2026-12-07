package ui;

import model.BorrowRequest;
import model.Item;
import model.RequestStatusCounts;
import service.BorrowingSystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.table.DefaultTableModel;
import java.util.List;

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
    private StatusCountChip pendingStatusChip;
    private StatusCountChip approvedStatusChip;
    private StatusCountChip rejectedStatusChip;
    private int currentStep = 1;

    public InstructorRequestPanel(BorrowingSystem system) {
        super(new BorderLayout(UiStyles.SPACE_12, UiStyles.SPACE_12));
        this.system = system;
        setBackground(new Color(0xF3F4F6));
        setBorder(BorderFactory.createEmptyBorder(
                UiStyles.PAGE_PADDING, UiStyles.PAGE_PADDING,
                UiStyles.PAGE_PADDING, UiStyles.PAGE_PADDING
        ));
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
    }

    public void refreshItems() {
        if (itemCatalog != null) {
            itemCatalog.refreshItems();
        }
    }

    public void refreshRequestStatusCounts() {
        if (pendingStatusChip == null) {
            return;
        }
        RequestStatusCounts counts = system.getRequestStatusCounts();
        pendingStatusChip.setCount(counts.pending());
        approvedStatusChip.setCount(counts.approved());
        rejectedStatusChip.setCount(counts.rejected());
    }

    private void buildUI() {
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
                this::advanceStep,
                this::showWarning,
                this::clearFeedback
        );
        detailsStep.setSelection(itemCatalog.selectedItem(), itemCatalog.selectedQuantity());

        stepCards.setOpaque(false);
        stepCards.add(itemCatalog, STEP_ITEM);
        stepCards.add(detailsStep, STEP_DETAILS);
        stepCards.add(reviewStep, STEP_REVIEW);
        add(buildStepHeader(), BorderLayout.NORTH);
        add(stepCards, BorderLayout.CENTER);
        showStep(1);
    }

    private JPanel buildStepHeader() {
        JPanel header = new JPanel(new BorderLayout(18, 0));
        JPanel statusChips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 3));
        statusChips.setOpaque(false);
        pendingStatusChip = new StatusCountChip("pending", new Color(0xB45309));
        approvedStatusChip = new StatusCountChip("approved", new Color(0x15803D));
        rejectedStatusChip = new StatusCountChip("rejected", new Color(0xB91C1C));
        rejectedStatusChip.setToolTipText("View rejection reasons for your requests");
        rejectedStatusChip.setFocusable(true);
        rejectedStatusChip.getAccessibleContext().setAccessibleName("Rejected requests; activate to view reasons");
        javax.swing.border.Border defaultChipBorder = rejectedStatusChip.getBorder();
        rejectedStatusChip.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                rejectedStatusChip.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(0x1D4ED8), 2, true),
                        BorderFactory.createEmptyBorder(5, 8, 5, 8)
                ));
            }

            @Override
            public void focusLost(FocusEvent event) {
                rejectedStatusChip.setBorder(defaultChipBorder);
            }
        });
        installMouseListenerRecursively(rejectedStatusChip, new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                showRejectedReasons();
            }
        });
        rejectedStatusChip.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke("ENTER"), "show-rejection-reasons");
        rejectedStatusChip.getActionMap().put("show-rejection-reasons", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent event) {
                showRejectedReasons();
            }
        });
        statusChips.add(pendingStatusChip);
        statusChips.add(approvedStatusChip);
        statusChips.add(rejectedStatusChip);

        stepProgressBar = new StepProgressBar();
        JPanel progressArea = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        progressArea.setOpaque(false);
        progressArea.add(stepProgressBar);
        header.setOpaque(false);
        header.add(progressArea, BorderLayout.CENTER);
        header.add(statusChips, BorderLayout.EAST);
        return header;
    }

    private void installMouseListenerRecursively(Component component, MouseAdapter listener) {
        component.addMouseListener(listener);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                installMouseListenerRecursively(child, listener);
            }
        }
    }

    private void showRejectedReasons() {
        String borrower = JOptionPane.showInputDialog(
                this,
                "Enter the requester name used on your borrow request:",
                "Find Rejected Requests",
                JOptionPane.QUESTION_MESSAGE
        );
        if (borrower == null || borrower.isBlank()) {
            return;
        }
        try {
            List<BorrowRequest> rejected = system.getRequestsByBorrower(borrower).stream()
                    .filter(request -> request.getStatus() == BorrowRequest.Status.REJECTED)
                    .toList();
            if (rejected.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "No rejected requests were found for that name.",
                        "Request Status",
                        JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }
            String[] columns = {"Request #", "Item", "Qty", "Requested", "Rejection reason"};
            DefaultTableModel model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (BorrowRequest request : rejected) {
                model.addRow(new Object[]{
                        request.getId(),
                        request.getItem().getName(),
                        request.getQuantity(),
                        request.getRequestDate(),
                        request.getAdminNoteDisplay()
                });
            }
            JTable table = new JTable(model);
            table.setAutoCreateRowSorter(true);
            table.setFillsViewportHeight(true);
            table.setPreferredScrollableViewportSize(new Dimension(680, Math.min(280, 38 + rejected.size() * 28)));
            JOptionPane.showMessageDialog(
                    this,
                    new JScrollPane(table),
                    "Rejected Requests for " + borrower.trim(),
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Request Status Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static final class StatusCountChip extends JPanel {
        private final JLabel countLabel = new JLabel("0");
        private final String status;
        private final Color countColor;

        private StatusCountChip(String status, Color countColor) {
            super(new FlowLayout(FlowLayout.CENTER, 4, 0));
            this.status = status;
            this.countColor = countColor;
            setOpaque(true);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    UiStyles.roundedCardBorder(Color.WHITE, new Color(0xD1D5DB), 18),
                    BorderFactory.createEmptyBorder(6, 9, 6, 9)
            ));
            countLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
            countLabel.setForeground(countColor);
            JLabel statusLabel = new JLabel(status);
            statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            statusLabel.setForeground(new Color(0x374151));
            add(countLabel);
            add(statusLabel);
            setPreferredSize(new Dimension(status.length() > 7 ? 98 : 88, 34));
        }

        private void setCount(int count) {
            countLabel.setText(String.valueOf(count));
            getAccessibleContext().setAccessibleName(count + " " + status);
        }
    }

    private void itemSelectionChanged(Item item) {
        detailsStep.setSelection(item, itemCatalog.selectedQuantity());
        if (currentStep == 3 && selectionIsValid() && detailsStep.hasValidDetails()) {
            updateReviewSummary();
        }
        updateNavigation();
    }

    private void inputChanged() {
        if (itemCatalog != null && detailsStep != null) {
            detailsStep.setSelection(itemCatalog.selectedItem(), itemCatalog.selectedQuantity());
        }
        if (currentStep == 3 && selectionIsValid() && detailsStep.hasValidDetails()) {
            updateReviewSummary();
        }
        updateNavigation();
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
        if (currentStep == 2 && detailsStep != null) {
            detailsStep.onStepOpened();
        }
        updateNavigation();
    }

    private void updateNavigation() {
        if (itemCatalog != null) {
            itemCatalog.updateContinueButton();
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
            resetWizard();
            itemCatalog.showFeedback(
                    "Request #" + request.getId() + " submitted for approval.",
                    new Color(0x15803D)
            );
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
    }

    private void showWarning(String message) {
        if (itemCatalog != null) {
            itemCatalog.showFeedback(message, UiStyles.WARN_FG);
        }
    }

    private void clearFeedback() {
        if (itemCatalog != null) {
            itemCatalog.clearFeedback();
        }
    }
}
