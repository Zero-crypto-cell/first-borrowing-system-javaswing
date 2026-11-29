package model;

import java.time.LocalDate;

public class BorrowRequest {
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
    private final LocalDate requestDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private Status status = Status.PENDING;

    public BorrowRequest(int id, User borrower, Item item, int quantity, LocalDate requestDate, LocalDate dueDate) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        this.id = id;
        this.borrower = borrower;
        this.item = item;
        this.quantity = quantity;
        this.requestDate = requestDate;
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

    public LocalDate getRequestDate() {
        return requestDate;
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