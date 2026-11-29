package model;

public class Item {
    public enum Status {
        AVAILABLE,
        OUT_OF_STOCK
    }

    private final int id;
    private String name;
    private String category;
    private int totalQuantity;
    private int availableQuantity;

    public Item(int id, String name, String category, int totalQuantity) {
        if (totalQuantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        this.id = id;
        this.name = name;
        this.category = category;
        this.totalQuantity = totalQuantity;
        this.availableQuantity = totalQuantity;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getBorrowedQuantity() {
        return totalQuantity - availableQuantity;
    }

    public Status getStatus() {
        return availableQuantity > 0 ? Status.AVAILABLE : Status.OUT_OF_STOCK;
    }

    public boolean isAvailable() {
        return availableQuantity > 0;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setTotalQuantity(int newTotal) {
        int borrowed = getBorrowedQuantity();
        if (newTotal < borrowed) {
            throw new IllegalStateException("Total quantity cannot be less than currently borrowed (" + borrowed + ").");
        }
        this.totalQuantity = newTotal;
        this.availableQuantity = newTotal - borrowed;
    }

    public void decrementAvailable(int qty) {
        if (qty < 1 || qty > availableQuantity) {
            throw new IllegalStateException("Not enough available stock.");
        }
        availableQuantity -= qty;
    }

    public void incrementAvailable(int qty) {
        if (qty < 1 || availableQuantity + qty > totalQuantity) {
            throw new IllegalStateException("Returned quantity exceeds total stock.");
        }
        availableQuantity += qty;
    }
}