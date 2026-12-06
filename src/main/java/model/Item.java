package model;

public class Item {
    public enum Condition {
        GOOD("Good"),
        NEEDS_CHECK("Needs Check"),
        DAMAGED("Damaged");

        private final String label;

        Condition(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public static Condition fromString(String raw) {
            if (raw == null || raw.isBlank()) {
                return GOOD;
            }
            String normalized = raw.trim().toUpperCase().replace(' ', '_').replace('-', '_');
            for (Condition c : values()) {
                if (c.name().equals(normalized) || c.label.equalsIgnoreCase(raw.trim())) {
                    return c;
                }
            }
            return GOOD;
        }
    }

    public enum AdminStatus {
        AVAILABLE("AVAILABLE"),
        UNDER_REPAIR("UNDER REPAIR");

        private final String label;

        AdminStatus(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public static AdminStatus fromString(String raw) {
            if (raw == null || raw.isBlank()) {
                return AVAILABLE;
            }
            String normalized = raw.trim().toUpperCase().replace(' ', '_').replace('-', '_');
            return "UNDER_REPAIR".equals(normalized) ? UNDER_REPAIR : AVAILABLE;
        }
    }

    private final int id;
    private final String name;
    private final String category;
    private final int totalQuantity;
    private int availableQuantity;
    private Condition condition;
    private String conditionNote;
    private AdminStatus adminStatus;

    public Item(int id, String name, String category, int totalQuantity) {
        this(id, name, category, totalQuantity, totalQuantity, Condition.GOOD, "", AdminStatus.AVAILABLE);
    }

    public Item(
            int id,
            String name,
            String category,
            int totalQuantity,
            int availableQuantity,
            Condition condition,
            String conditionNote
    ) {
        this(id, name, category, totalQuantity, availableQuantity, condition, conditionNote, AdminStatus.AVAILABLE);
    }

    public Item(
            int id,
            String name,
            String category,
            int totalQuantity,
            int availableQuantity,
            Condition condition,
            String conditionNote,
            AdminStatus adminStatus
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Item name is required.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Item category is required.");
        }
        if (totalQuantity < 1) {
            throw new IllegalArgumentException("Total quantity must be at least 1.");
        }
        this.id = id;
        this.name = name.trim();
        this.category = category.trim();
        this.totalQuantity = totalQuantity;
        this.condition = condition == null ? Condition.GOOD : condition;
        this.conditionNote = conditionNote == null ? "" : conditionNote.trim();
        this.adminStatus = adminStatus == null ? AdminStatus.AVAILABLE : adminStatus;
        setAvailableQuantity(availableQuantity);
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

    public Condition getCondition() {
        return condition;
    }

    public String getConditionLabel() {
        return condition == null ? Condition.GOOD.getLabel() : condition.getLabel();
    }

    public String getConditionNote() {
        return conditionNote;
    }

    public String getConditionNoteDisplay() {
        return (conditionNote == null || conditionNote.isBlank()) ? "-" : conditionNote.trim();
    }

    public AdminStatus getAdminStatus() {
        return adminStatus;
    }

    public String getAdminStatusLabel() {
        return adminStatus.getLabel();
    }

    public void setAdminStatus(AdminStatus adminStatus) {
        this.adminStatus = adminStatus == null ? AdminStatus.AVAILABLE : adminStatus;
    }

    public void setCondition(Condition condition, String conditionNote) {
        this.condition = condition == null ? Condition.GOOD : condition;
        this.conditionNote = conditionNote == null ? "" : conditionNote.trim();
        if (!this.condition.name().equals("GOOD") && this.availableQuantity > 0) {
            this.availableQuantity = 0;
        }
    }

    public void setAvailableQuantity(int availableQuantity) {
        int maxAllowed = getMaxBorrowableQuantity();
        if (availableQuantity < 0 || availableQuantity > maxAllowed) {
            throw new IllegalArgumentException(
                    "Available quantity must be between 0 and " + maxAllowed + " for condition " + getConditionLabel() + "."
            );
        }
        this.availableQuantity = availableQuantity;
    }

    public int getMaxBorrowableQuantity() {
        return condition == Condition.GOOD ? totalQuantity : 0;
    }

    public boolean isAvailable() {
        return condition == Condition.GOOD && availableQuantity > 0;
    }

    public String getStatus() {
        if (condition == Condition.DAMAGED) {
            return "DAMAGED";
        }
        if (condition == Condition.NEEDS_CHECK) {
            return "NEEDS CHECK";
        }
        return availableQuantity > 0 ? "AVAILABLE" : "UNAVAILABLE";
    }

    public void decrementAvailable(int qty) {
        if (qty < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        if (condition != Condition.GOOD) {
            throw new IllegalStateException(
                    "Item is marked '" + getConditionLabel() + "' and cannot be handed out as healthy stock."
            );
        }
        if (qty > availableQuantity) {
            throw new IllegalStateException("Not enough available stock.");
        }
        availableQuantity -= qty;
    }

    public void incrementAvailable(int qty) {
        if (qty < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        int maxAllowed = getMaxBorrowableQuantity();
        availableQuantity = Math.min(maxAllowed, availableQuantity + qty);
    }
}