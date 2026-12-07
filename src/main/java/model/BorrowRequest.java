package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class BorrowRequest {
    public enum ReturnCondition {
        GOOD("Good"),
        DAMAGED("Damaged"),
        MISSING_PARTS("Missing parts");

        private final String label;

        ReturnCondition(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum Status {
        PENDING,
        APPROVED,
        REJECTED,
        RETURNED
    }

    private final int id;
    private final User borrower;
    private final Item item;
    private final int quantity;
    private final String roomLab;
    private final LocalDate requestDate;
    private final LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private String returnTimestamp;
    private ReturnCondition returnCondition;
    private String returnNote = "";
    private String adminNote = "";
    private Status status = Status.PENDING;

    public BorrowRequest(int id, User borrower, Item item, int quantity, LocalDate requestDate, LocalDate dueDate) {
        this(id, borrower, item, quantity, "", requestDate, dueDate);
    }

    public BorrowRequest(
            int id,
            User borrower,
            Item item,
            int quantity,
            String roomLab,
            LocalDate requestDate,
            LocalDate dueDate
    ) {
        this(id, borrower, item, quantity, roomLab, requestDate, requestDate, dueDate);
    }

    public BorrowRequest(
            int id,
            User borrower,
            Item item,
            int quantity,
            String roomLab,
            LocalDate requestDate,
            LocalDate borrowDate,
            LocalDate dueDate
    ) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        this.id = id;
        this.borrower = borrower;
        this.item = item;
        this.quantity = quantity;
        this.roomLab = roomLab == null ? "" : roomLab.trim();
        this.requestDate = requestDate;
        this.borrowDate = borrowDate == null ? requestDate : borrowDate;
        this.dueDate = dueDate;
    }

    public int getId() {
        return id;
    }

    public User getBorrower() {
        return borrower;
    }

    public Item getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getRoomLab() {
        return roomLab;
    }

    public String getRoomLabDisplay() {
        return (roomLab == null || roomLab.isBlank()) ? "-" : roomLab.trim();
    }

    public String getAdminNote() {
        return adminNote;
    }

    public void setAdminNote(String adminNote) {
        this.adminNote = adminNote == null ? "" : adminNote.trim();
    }

    public String getAdminNoteDisplay() {
        return (adminNote == null || adminNote.isBlank()) ? "-" : adminNote.trim();
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public String getReturnTimestamp() {
        return returnTimestamp;
    }

    public ReturnCondition getReturnCondition() {
        return returnCondition;
    }

    public String getReturnConditionLabel() {
        return returnCondition == null ? "-" : returnCondition.getLabel();
    }

    public String getReturnNote() {
        return returnNote;
    }

    public String getReturnNoteDisplay() {
        return returnNote == null || returnNote.isBlank() ? "-" : returnNote;
    }

    public void setReturnDetails(ReturnCondition condition, String note, String timestamp) {
        this.returnCondition = condition;
        this.returnNote = note == null ? "" : note.trim();
        this.returnTimestamp = timestamp;
    }

    public boolean isDueToday() {
        return status == Status.APPROVED && dueDate != null && dueDate.isEqual(LocalDate.now());
    }

    public boolean isOverdue() {
        return status == Status.APPROVED && dueDate != null && dueDate.isBefore(LocalDate.now());
    }

    public long getDaysRemainingOrOverdue() {
        if (dueDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
    }

    public String getDueIndicator() {
        if (dueDate == null) {
            return "-";
        }
        if (status != Status.APPROVED) {
            return dueDate.toString();
        }
        long diff = getDaysRemainingOrOverdue();
        if (diff < 0) {
            long overdueDays = Math.abs(diff);
            return dueDate + " (OVERDUE by " + overdueDays + (overdueDays == 1 ? " day)" : " days)");
        }
        if (diff == 0) {
            return dueDate + " (DUE TODAY)";
        }
        return dueDate + " (" + diff + (diff == 1 ? " day left)" : " days left)");
    }

    public String getDueTooltip() {
        StringBuilder sb = new StringBuilder();
        if (dueDate == null) {
            sb.append("No return date set yet");
        } else if (status != Status.APPROVED) {
            sb.append("Status: ").append(status.name()).append(" | Scheduled return: ").append(dueDate);
        } else {
            long diff = getDaysRemainingOrOverdue();
            if (diff < 0) {
                long overdueDays = Math.abs(diff);
                sb.append("OVERDUE: Past due date (").append(dueDate).append(") by ")
                        .append(overdueDays).append(overdueDays == 1 ? " day. Follow up with borrower." : " days. Follow up with borrower.");
            } else if (diff == 0) {
                sb.append("DUE TODAY (").append(dueDate).append("): Expected back today.");
            } else {
                sb.append("Active loan: ").append(diff).append(diff == 1 ? " day remaining" : " days remaining")
                        .append(" (Due ").append(dueDate).append(").");
            }
        }
        if (roomLab != null && !roomLab.isBlank()) {
            sb.append(" | Room/Lab: ").append(roomLab);
        }
        if (adminNote != null && !adminNote.isBlank()) {
            sb.append(" | Admin Note: ").append(adminNote);
        }
        return sb.toString();
    }

    public void approve() {
        if (status != Status.PENDING) {
            throw new IllegalStateException("Request is not pending.");
        }
        item.decrementAvailable(quantity);
        status = Status.APPROVED;
    }

    public void reject() {
        if (status != Status.PENDING) {
            throw new IllegalStateException("Request is not pending.");
        }
        status = Status.REJECTED;
    }

    public void markReturned(LocalDate date) {
        if (status != Status.APPROVED) {
            throw new IllegalStateException("Request is not currently borrowed.");
        }
        item.incrementAvailable(quantity);
        status = Status.RETURNED;
        returnDate = date;
    }
}