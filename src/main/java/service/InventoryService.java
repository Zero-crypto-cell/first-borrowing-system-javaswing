package service;

import model.Item;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class InventoryService {
    private static final List<DefaultItem> DEFAULT_ITEMS = List.of(
            new DefaultItem("HDMI Cable (2m)", "Cables", 5),
            new DefaultItem("Arduino Uno R3 Kit", "Microcontrollers", 3),
            new DefaultItem("Logitech Presenter", "Peripherals", 2),
            new DefaultItem("USB-C to HDMI Adapter", "Adapters", 4),
            new DefaultItem("Wireless Mouse", "Peripherals", 5),
            new DefaultItem("USB Keyboard", "Peripherals", 5),
            new DefaultItem("1080p USB Webcam", "Classroom Equipment", 3),
            new DefaultItem("USB-C Charger (65W)", "Power", 4),
            new DefaultItem("Ethernet Cable (5m)", "Cables", 8),
            new DefaultItem("Raspberry Pi 4 Kit", "Microcontrollers", 2),
            new DefaultItem("Document Camera", "Classroom Equipment", 2),
            new DefaultItem("Portable Projector", "Classroom Equipment", 2),
            new DefaultItem("HDMI Splitter (1x4)", "Adapters", 3),
            new DefaultItem("USB Microphone", "Peripherals", 3),
            new DefaultItem("Tripod Stand", "Classroom Equipment", 2),
            new DefaultItem("Raspberry Pi Pico Kit", "Microcontrollers", 4),
            new DefaultItem("Solderless Breadboard", "Electronics", 10),
            new DefaultItem("USB Flash Drive (32GB)", "Storage", 6),
            new DefaultItem("Extension Cord (5m)", "Power", 4),
            new DefaultItem("Ethernet USB Adapter", "Adapters", 3),
            new DefaultItem("Laptop Cooling Pad", "Peripherals", 2)
    );

    private Connection connect() throws SQLException {
        return BorrowingDatabase.connect();
    }

    public int ensureDefaultItems() {
        try (Connection conn = connect()) {
            return seedDefaultItems(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed ensuring default inventory: " + e.getMessage(), e);
        }
    }

    static int seedDefaultItems(Connection conn) throws SQLException {
        Set<String> existingNames = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM items");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                existingNames.add(normalizeName(rs.getString("name")));
            }
        }

        String sql = "INSERT INTO items "
                + "(name, category, total_quantity, available_quantity, condition, item_note) "
                + "VALUES (?, ?, ?, ?, 'GOOD', 'Default CCS classroom and lab stock')";
        int added = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (DefaultItem item : DEFAULT_ITEMS) {
                if (!existingNames.add(normalizeName(item.name()))) {
                    continue;
                }
                ps.setString(1, item.name());
                ps.setString(2, item.category());
                ps.setInt(3, item.quantity());
                ps.setInt(4, item.quantity());
                ps.executeUpdate();
                added++;
            }
        }
        return added;
    }

    private static String normalizeName(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    public List<Item> getAllItems() {
        String sql = "SELECT id, name, category, total_quantity, available_quantity, condition, item_note, admin_status "
                + "FROM items ORDER BY id";
        List<Item> result = new ArrayList<>();
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapItemRow(rs, "id", "name", "category"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading items: " + e.getMessage(), e);
        }
        return result;
    }

    public Item findItem(int id) {
        String sql = "SELECT id, name, category, total_quantity, available_quantity, condition, item_note, admin_status "
                + "FROM items WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapItemRow(rs, "id", "name", "category");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed finding item #" + id + ": " + e.getMessage(), e);
        }
        throw new IllegalArgumentException("Item #" + id + " not found.");
    }

    public List<Item> searchAvailable(String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        String sql = "SELECT id, name, category, total_quantity, available_quantity, condition, item_note, admin_status "
                + "FROM items "
                + "WHERE condition = 'GOOD' AND available_quantity > 0 "
                + "AND (LOWER(name) LIKE ? OR LOWER(category) LIKE ?) "
                + "ORDER BY id";
        List<Item> result = new ArrayList<>();
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            String pattern = "%" + q + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapItemRow(rs, "id", "name", "category"));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed searching items: " + e.getMessage(), e);
        }
        return result;
    }

    public void addItem(String name, String category, int quantity) {
        addItem(name, category, quantity, Item.Condition.GOOD, "");
    }

    public void addItem(String name, String category, int quantity, Item.Condition condition, String itemNote) {
        if (name == null || name.isBlank() || category == null || category.isBlank()) {
            throw new IllegalArgumentException("Name and category are required.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        Item.Condition cond = condition == null ? Item.Condition.GOOD : condition;
        String note = itemNote == null ? "" : itemNote.trim();
        int initialAvail = cond == Item.Condition.GOOD ? quantity : 0;

        String sql = "INSERT INTO items "
                + "(name, category, total_quantity, available_quantity, condition, item_note) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, category.trim());
            ps.setInt(3, quantity);
            ps.setInt(4, initialAvail);
            ps.setString(5, cond.name());
            ps.setString(6, note);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed adding item: " + e.getMessage(), e);
        }
    }

    public void updateItem(int id, String newName, String newCategory, int newTotalQuantity) {
        Item existing = findItem(id);
        updateItem(id, newName, newCategory, newTotalQuantity, existing.getCondition(), existing.getConditionNote());
    }

    public void updateItem(
            int id,
            String newName,
            String newCategory,
            int newTotalQuantity,
            Item.Condition newCondition,
            String newItemNote
    ) {
        if (newTotalQuantity < 1) {
            throw new IllegalArgumentException("Total quantity must be at least 1.");
        }
        String selectSql = "SELECT name, category, total_quantity, available_quantity, condition, item_note "
                + "FROM items WHERE id = ?";
        String updateSql = "UPDATE items SET name = ?, category = ?, total_quantity = ?, "
                + "available_quantity = ?, condition = ?, item_note = ? WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                String currentName;
                String currentCategory;
                int currentTotal;
                int currentAvail;
                Item.Condition currentCondition;
                String currentNote;

                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Item #" + id + " not found.");
                        }
                        currentName = rs.getString("name");
                        currentCategory = rs.getString("category");
                        currentTotal = rs.getInt("total_quantity");
                        currentAvail = rs.getInt("available_quantity");
                        currentCondition = Item.Condition.fromString(rs.getString("condition"));
                        currentNote = rs.getString("item_note") == null ? "" : rs.getString("item_note");
                    }
                }

                Item.Condition targetCondition = newCondition == null ? currentCondition : newCondition;
                String targetNote = newItemNote == null ? currentNote : newItemNote.trim();
                int borrowedCount = Math.max(0, currentTotal - currentAvail);

                if (targetCondition != Item.Condition.GOOD && borrowedCount > 0) {
                    throw new IllegalStateException(
                            "Cannot mark item as " + targetCondition.getLabel()
                                    + " while " + borrowedCount + " unit(s) are still checked out.");
                }

                if (newTotalQuantity < borrowedCount) {
                    throw new IllegalStateException(
                            "Total quantity cannot be less than currently borrowed (" + borrowedCount + ").");
                }

                String finalName = (newName == null || newName.isBlank()) ? currentName : newName.trim();
                String finalCategory = (newCategory == null || newCategory.isBlank()) ? currentCategory : newCategory.trim();
                int finalAvail = targetCondition == Item.Condition.GOOD ? (newTotalQuantity - borrowedCount) : 0;

                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, finalName);
                    ps.setString(2, finalCategory);
                    ps.setInt(3, newTotalQuantity);
                    ps.setInt(4, finalAvail);
                    ps.setString(5, targetCondition.name());
                    ps.setString(6, targetNote);
                    ps.setInt(7, id);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed updating item #" + id + ": " + e.getMessage(), e);
        }
    }

    public void removeItem(int id) {
        String checkBorrowedSql = "SELECT "
                + "COUNT(CASE WHEN status = 'APPROVED' THEN 1 END) AS active_count, "
                + "COUNT(CASE WHEN status = 'PENDING' THEN 1 END) AS pending_count "
                + "FROM borrow_requests WHERE item_id = ?";
        String deleteSql = "DELETE FROM items WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(checkBorrowedSql)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            if (rs.getInt("active_count") > 0) {
                                throw new IllegalStateException("This item has active borrows");
                            }
                            if (rs.getInt("pending_count") > 0) {
                                throw new IllegalStateException("This item has pending requests");
                            }
                        }
                    }
                }

                int deleted;
                try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                    ps.setInt(1, id);
                    deleted = ps.executeUpdate();
                }
                if (deleted == 0) {
                    throw new IllegalArgumentException("Item #" + id + " not found.");
                }

                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed removing item #" + id + ": " + e.getMessage(), e);
        }
    }

    public void setAdminStatus(int id, Item.AdminStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Item status is required.");
        }
        String sql = "UPDATE items SET admin_status = ? WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Item #" + id + " not found.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed updating status for item #" + id + ": " + e.getMessage(), e);
        }
    }

    static Item mapItemRow(ResultSet rs, String idCol, String nameCol, String catCol) throws SQLException {
        int id = rs.getInt(idCol);
        return mapItemRow(rs, id, nameCol, catCol);
    }

    static Item mapItemRow(ResultSet rs, int id, String nameCol, String catCol) throws SQLException {
        String name = rs.getString(nameCol);
        String category = rs.getString(catCol);
        int total = rs.getInt("total_quantity");
        int available = rs.getInt("available_quantity");
        Item.Condition cond = Item.Condition.fromString(rs.getString("condition"));
        String note = rs.getString("item_note") == null ? "" : rs.getString("item_note");
        Item.AdminStatus adminStatus = Item.AdminStatus.AVAILABLE;
        ResultSetMetaData metadata = rs.getMetaData();
        for (int column = 1; column <= metadata.getColumnCount(); column++) {
            if ("admin_status".equalsIgnoreCase(metadata.getColumnLabel(column))) {
                adminStatus = Item.AdminStatus.fromString(rs.getString(column));
                break;
            }
        }

        return new Item(id, name, category, total, available, cond, note, adminStatus);
    }

    private record DefaultItem(String name, String category, int quantity) {
    }
}
