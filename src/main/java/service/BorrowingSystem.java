package service;

import model.BorrowRequest;
import model.Item;
import model.Role;
import model.User;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BorrowingSystem {
    private static final String DB_FILE_NAME = "ccs_borrowing.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_FILE_NAME + "?busy_timeout=5000";

    public static final class KpiSummary {
        public final int availableUnits;
        public final int pendingRequests;
        public final int activeBorrows;
        public final int overdueItems;

        public KpiSummary(int availableUnits, int pendingRequests, int activeBorrows, int overdueItems) {
            this.availableUnits = availableUnits;
            this.pendingRequests = pendingRequests;
            this.activeBorrows = activeBorrows;
            this.overdueItems = overdueItems;
        }
    }

    public BorrowingSystem() {
        initDatabase();
        seedDefaultDataIfEmpty();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void initDatabase() {
        String sqlUsers = "CREATE TABLE IF NOT EXISTS users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT NOT NULL UNIQUE, "
                + "password TEXT NOT NULL, "
                + "full_name TEXT NOT NULL, "
                + "role TEXT NOT NULL)";

        String sqlItems = "CREATE TABLE IF NOT EXISTS items ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "total_quantity INTEGER NOT NULL, "
                + "available_quantity INTEGER NOT NULL, "
                + "condition TEXT NOT NULL DEFAULT 'GOOD', "
                + "item_note TEXT DEFAULT '')";

        String sqlRequests = "CREATE TABLE IF NOT EXISTS borrow_requests ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "borrower_name TEXT NOT NULL, "
                + "item_id INTEGER NOT NULL, "
                + "quantity INTEGER NOT NULL, "
                + "room_lab TEXT DEFAULT '', "
                + "request_date TEXT NOT NULL, "
                + "due_date TEXT, "
                + "return_date TEXT, "
                + "admin_note TEXT DEFAULT '', "
                + "status TEXT NOT NULL, "
                + "FOREIGN KEY (item_id) REFERENCES items(id))";

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute(sqlUsers);
            stmt.execute(sqlItems);
            stmt.execute(sqlRequests);
            ensureItemColumns(conn);
            ensureBorrowRequestColumns(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Database initialization failed: " + e.getMessage(), e);
        }
    }

    private void ensureItemColumns(Connection conn) throws SQLException {
        Set<String> existingCols = new HashSet<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(items)")) {
            while (rs.next()) {
                existingCols.add(rs.getString("name").toLowerCase());
            }
        }
        if (!existingCols.contains("condition")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE items ADD COLUMN condition TEXT NOT NULL DEFAULT 'GOOD'");
            }
        }
        if (!existingCols.contains("item_note")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE items ADD COLUMN item_note TEXT DEFAULT ''");
            }
        }
    }

    private void ensureBorrowRequestColumns(Connection conn) throws SQLException {
        Set<String> existingCols = new HashSet<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(borrow_requests)")) {
            while (rs.next()) {
                existingCols.add(rs.getString("name").toLowerCase());
            }
        }
        if (!existingCols.contains("room_lab")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE borrow_requests ADD COLUMN room_lab TEXT DEFAULT ''");
            }
        }
        if (!existingCols.contains("admin_note")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE borrow_requests ADD COLUMN admin_note TEXT DEFAULT ''");
            }
        }
    }

    private void seedDefaultDataIfEmpty() {
        ensureDefaultAdminExists();
        seedSampleItemsIfEmpty();
    }

    public void ensureDefaultAdminExists() {
        String checkSql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER('admin')";
        String insertSql = "INSERT INTO users (username, password, full_name, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkSql)) {
            if (rs.next() && rs.getInt(1) == 0) {
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setString(1, "admin");
                    ps.setString(2, "admin123");
                    ps.setString(3, "CCS Lab Admin");
                    ps.setString(4, Role.ADMIN.name());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed ensuring default admin user: " + e.getMessage(), e);
        }
    }

    public int seedSampleItemsIfEmpty() {
        Object[][] defaults = {
                {"HDMI Cable (2m)", "Cables", 5},
                {"Arduino Uno R3 Kit", "Microcontrollers", 3},
                {"Logitech Presenter", "Peripherals", 2}
        };

        List<Item> existing = getAllItems();
        Set<String> existingNames = new HashSet<>();
        for (Item item : existing) {
            existingNames.add(item.getName().trim().toLowerCase());
        }

        int added = 0;
        for (Object[] row : defaults) {
            String name = (String) row[0];
            String category = (String) row[1];
            int qty = (Integer) row[2];
            if (!existingNames.contains(name.toLowerCase())) {
                addItem(name, category, qty, Item.Condition.GOOD, "Sample CCS demo item");
                added++;
            }
        }
        return added;
    }

    public void resetToCleanDemoState() {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("DELETE FROM borrow_requests");
                stmt.execute("DELETE FROM items");
                stmt.execute("DELETE FROM sqlite_sequence WHERE name IN ('items', 'borrow_requests')");
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed resetting demo state: " + e.getMessage(), e);
        }

        ensureDefaultAdminExists();
        seedSampleItemsIfEmpty();
    }

    public KpiSummary getKpiSummary() {
        int availableUnits = 0;
        for (Item item : getAllItems()) {
            if (item.isAvailable()) {
                availableUnits += item.getAvailableQuantity();
            }
        }

        List<BorrowRequest> pending = getPendingRequests();
        List<BorrowRequest> active = getBorrowedRecords();
        int overdueCount = 0;
        for (BorrowRequest req : active) {
            if (req.isOverdue()) {
                overdueCount++;
            }
        }

        return new KpiSummary(availableUnits, pending.size(), active.size(), overdueCount);
    }

    public User login(String username, String password) {
        String sql = "SELECT id, username, password, full_name, role FROM users "
                + "WHERE LOWER(username) = LOWER(?) AND password = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username == null ? "" : username.trim());
            ps.setString(2, password == null ? "" : password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("full_name"),
                            Role.valueOf(rs.getString("role"))
                    );
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Login query failed: " + e.getMessage(), e);
        }
        return null;
    }

    public List<Item> getAllItems() {
        String sql = "SELECT id, name, category, total_quantity, available_quantity, condition, item_note "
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
        String sql = "SELECT id, name, category, total_quantity, available_quantity, condition, item_note "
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
        String sql = "SELECT id, name, category, total_quantity, available_quantity, condition, item_note "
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
        String checkBorrowedSql = "SELECT COUNT(*) FROM borrow_requests WHERE item_id = ? AND status = 'APPROVED'";
        String deleteSql = "DELETE FROM items WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(checkBorrowedSql)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Cannot remove an item that currently has borrowed units.");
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

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity) {
        return requestBorrow(borrowerName, itemId, quantity, "", null);
    }

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity, String roomLab) {
        return requestBorrow(borrowerName, itemId, quantity, roomLab, null);
    }

    public BorrowRequest requestBorrow(
            String borrowerName,
            int itemId,
            int quantity,
            String roomLab,
            LocalDate dueDate
    ) {
        if (borrowerName == null || borrowerName.isBlank()) {
            throw new IllegalArgumentException("Requester name is required.");
        }
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Return date cannot be in the past.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        String cleanedRoom = roomLab == null ? "" : roomLab.trim();
        String selectItemSql = "SELECT name, category, total_quantity, available_quantity, condition, item_note "
                + "FROM items WHERE id = ?";
        String decrementItemSql = "UPDATE items SET available_quantity = available_quantity - ? WHERE id = ?";
        String insertReqSql = "INSERT INTO borrow_requests "
                + "(borrower_name, item_id, quantity, room_lab, request_date, due_date, return_date, admin_note, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, NULL, '', ?)";

        LocalDate today = LocalDate.now();

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                Item item;
                try (PreparedStatement ps = conn.prepareStatement(selectItemSql)) {
                    ps.setInt(1, itemId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Item #" + itemId + " not found.");
                        }
                        item = mapItemRow(rs, itemId, "name", "category");
                    }
                }

                if (item.getCondition() != Item.Condition.GOOD) {
                    throw new IllegalStateException(
                            "Item is marked '" + item.getConditionLabel()
                                    + "' and cannot be borrowed as healthy stock."
                    );
                }

                if (quantity > item.getAvailableQuantity()) {
                    throw new IllegalArgumentException(
                            "Requested quantity exceeds available stock (" + item.getAvailableQuantity() + ").");
                }

                try (PreparedStatement ps = conn.prepareStatement(decrementItemSql)) {
                    ps.setInt(1, quantity);
                    ps.setInt(2, itemId);
                    ps.executeUpdate();
                }

                int generatedId = 0;
                try (PreparedStatement ps = conn.prepareStatement(insertReqSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, borrowerName.trim());
                    ps.setInt(2, itemId);
                    ps.setInt(3, quantity);
                    ps.setString(4, cleanedRoom);
                    ps.setString(5, today.toString());
                    if (dueDate == null) {
                        ps.setNull(6, Types.VARCHAR);
                    } else {
                        ps.setString(6, dueDate.toString());
                    }
                    ps.setString(7, BorrowRequest.Status.PENDING.name());
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedId = keys.getInt(1);
                        }
                    }
                }

                conn.commit();

                int newAvailable = item.getAvailableQuantity() - quantity;
                Item updatedItem = new Item(
                        item.getId(),
                        item.getName(),
                        item.getCategory(),
                        item.getTotalQuantity(),
                        newAvailable,
                        item.getCondition(),
                        item.getConditionNote()
                );

                User borrower = new User(0, "", "", borrowerName.trim(), Role.BORROWER);
                return new BorrowRequest(generatedId, borrower, updatedItem, quantity, cleanedRoom, today, dueDate);
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed submitting borrow request: " + e.getMessage(), e);
        }
    }

    public void setDueDate(int requestId, LocalDate dueDate) {
        if (dueDate == null) {
            throw new IllegalArgumentException("Return date is required.");
        }
        if (dueDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Return date cannot be in the past.");
        }

        String selectSql = "SELECT status FROM borrow_requests WHERE id = ?";
        String updateSql = "UPDATE borrow_requests SET due_date = ? WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Request #" + requestId + " not found.");
                        }
                        String status = rs.getString("status");
                        if (!"PENDING".equals(status) && !"APPROVED".equals(status)) {
                            throw new IllegalStateException("Cannot update return date for a closed request.");
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, dueDate.toString());
                    ps.setInt(2, requestId);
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
            throw new IllegalStateException("Failed updating return date for request #" + requestId + ": " + e.getMessage(), e);
        }
    }

    public List<BorrowRequest> getPendingRequests() {
        return queryRequests("WHERE r.status = 'PENDING' ORDER BY r.id DESC");
    }

    public List<BorrowRequest> getBorrowedRecords() {
        return queryRequests("WHERE r.status = 'APPROVED' ORDER BY r.id DESC");
    }

    public List<BorrowRequest> getHistory() {
        return queryRequests("ORDER BY r.id DESC");
    }

    public void approve(int requestId) {
        String selectReq = "SELECT status FROM borrow_requests WHERE id = ?";
        String updateReq = "UPDATE borrow_requests SET status = 'APPROVED' WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(selectReq)) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Request #" + requestId + " not found.");
                        }
                        if (!"PENDING".equals(rs.getString("status"))) {
                            throw new IllegalStateException("Request is not pending.");
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateReq)) {
                    ps.setInt(1, requestId);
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
            throw new IllegalStateException("Failed approving request #" + requestId + ": " + e.getMessage(), e);
        }
    }

    public void reject(int requestId) {
        reject(requestId, "");
    }

    public void reject(int requestId, String adminNote) {
        String selectReq = "SELECT item_id, quantity, status FROM borrow_requests WHERE id = ?";
        String selectItem = "SELECT total_quantity, available_quantity, condition FROM items WHERE id = ?";
        String restoreItem = "UPDATE items SET available_quantity = ? WHERE id = ?";
        String updateReq = "UPDATE borrow_requests SET status = 'REJECTED', admin_note = ? WHERE id = ?";
        String cleanedNote = adminNote == null ? "" : adminNote.trim();

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                int itemId;
                int qty;

                try (PreparedStatement ps = conn.prepareStatement(selectReq)) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Request #" + requestId + " not found.");
                        }
                        if (!"PENDING".equals(rs.getString("status"))) {
                            throw new IllegalStateException("Request is not pending.");
                        }
                        itemId = rs.getInt("item_id");
                        qty = rs.getInt("quantity");
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(selectItem)) {
                    ps.setInt(1, itemId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int total = rs.getInt("total_quantity");
                            int avail = rs.getInt("available_quantity");
                            Item.Condition cond = Item.Condition.fromString(rs.getString("condition"));
                            int maxBorrowable = cond == Item.Condition.GOOD ? total : 0;
                            int restored = Math.min(maxBorrowable, avail + qty);
                            try (PreparedStatement ups = conn.prepareStatement(restoreItem)) {
                                ups.setInt(1, restored);
                                ups.setInt(2, itemId);
                                ups.executeUpdate();
                            }
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateReq)) {
                    ps.setString(1, cleanedNote);
                    ps.setInt(2, requestId);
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
            throw new IllegalStateException("Failed rejecting request #" + requestId + ": " + e.getMessage(), e);
        }
    }

    public void recordReturn(int requestId) {
        recordReturn(requestId, "");
    }

    public void recordReturn(int requestId, String adminNote) {
        String selectReq = "SELECT item_id, quantity, status FROM borrow_requests WHERE id = ?";
        String selectItem = "SELECT total_quantity, available_quantity, condition FROM items WHERE id = ?";
        String updateItem = "UPDATE items SET available_quantity = ? WHERE id = ?";
        String updateReq = "UPDATE borrow_requests SET status = 'RETURNED', return_date = ?, admin_note = ? WHERE id = ?";
        String cleanedNote = adminNote == null ? "" : adminNote.trim();

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                int itemId;
                int qty;
                String status;

                try (PreparedStatement ps = conn.prepareStatement(selectReq)) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Request #" + requestId + " not found.");
                        }
                        itemId = rs.getInt("item_id");
                        qty = rs.getInt("quantity");
                        status = rs.getString("status");
                    }
                }

                if (!"APPROVED".equals(status)) {
                    throw new IllegalStateException("Request is not currently borrowed.");
                }

                try (PreparedStatement ps = conn.prepareStatement(selectItem)) {
                    ps.setInt(1, itemId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Associated item not found.");
                        }
                        int total = rs.getInt("total_quantity");
                        int avail = rs.getInt("available_quantity");
                        Item.Condition cond = Item.Condition.fromString(rs.getString("condition"));
                        int maxBorrowable = cond == Item.Condition.GOOD ? total : 0;
                        int restored = Math.min(maxBorrowable, avail + qty);

                        try (PreparedStatement ups = conn.prepareStatement(updateItem)) {
                            ups.setInt(1, restored);
                            ups.setInt(2, itemId);
                            ups.executeUpdate();
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateReq)) {
                    ps.setString(1, LocalDate.now().toString());
                    ps.setString(2, cleanedNote);
                    ps.setInt(3, requestId);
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
            throw new IllegalStateException("Failed recording return for request #" + requestId + ": " + e.getMessage(), e);
        }
    }

    public void exportDatabaseSnapshot(Path destination) {
        if (destination == null) {
            throw new IllegalArgumentException("Backup destination file is required.");
        }
        Path source = Path.of(DB_FILE_NAME);
        if (!Files.exists(source)) {
            throw new IllegalStateException("Database file '" + DB_FILE_NAME + "' was not found.");
        }

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA wal_checkpoint(FULL)");
        } catch (SQLException ignored) {
            // Non-WAL journals do not require checkpointing
        }

        try {
            Path parent = destination.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Failed exporting database backup: " + e.getMessage(), e);
        }
    }

    public void clearBorrowHistory() {
        String deleteRequestsSql = "DELETE FROM borrow_requests";
        String resetItemsSql = "UPDATE items SET available_quantity = CASE WHEN condition = 'GOOD' THEN total_quantity ELSE 0 END";
        String resetSeqSql = "DELETE FROM sqlite_sequence WHERE name = 'borrow_requests'";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(deleteRequestsSql);
                stmt.execute(resetItemsSql);
                stmt.execute(resetSeqSql);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed clearing borrow history: " + e.getMessage(), e);
        }
    }

    private List<BorrowRequest> queryRequests(String whereAndOrderClause) {
        String sql = "SELECT r.id AS req_id, r.borrower_name, r.quantity, r.room_lab, "
                + "r.request_date, r.due_date, r.return_date, r.admin_note, r.status, "
                + "i.id AS item_id, i.name AS item_name, i.category AS item_category, "
                + "i.total_quantity, i.available_quantity, i.condition, i.item_note "
                + "FROM borrow_requests r "
                + "JOIN items i ON r.item_id = i.id "
                + whereAndOrderClause;

        List<BorrowRequest> list = new ArrayList<>();
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Item item = mapItemRow(rs, "item_id", "item_name", "item_category");
                User borrower = new User(0, "", "", rs.getString("borrower_name"), Role.BORROWER);
                String roomLab = rs.getString("room_lab");

                String dueStr = rs.getString("due_date");
                LocalDate dueDate = (dueStr == null || dueStr.isBlank()) ? null : LocalDate.parse(dueStr);

                BorrowRequest req = new BorrowRequest(
                        rs.getInt("req_id"),
                        borrower,
                        item,
                        rs.getInt("quantity"),
                        roomLab,
                        LocalDate.parse(rs.getString("request_date")),
                        dueDate
                );

                req.setAdminNote(rs.getString("admin_note"));
                req.setStatus(BorrowRequest.Status.valueOf(rs.getString("status")));
                String retDate = rs.getString("return_date");
                if (retDate != null && !retDate.isBlank()) {
                    req.setReturnDate(LocalDate.parse(retDate));
                }

                list.add(req);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading borrow requests: " + e.getMessage(), e);
        }
        return list;
    }

    private Item mapItemRow(ResultSet rs, String idCol, String nameCol, String catCol) throws SQLException {
        int id = rs.getInt(idCol);
        return mapItemRow(rs, id, nameCol, catCol);
    }

    private Item mapItemRow(ResultSet rs, int id, String nameCol, String catCol) throws SQLException {
        String name = rs.getString(nameCol);
        String category = rs.getString(catCol);
        int total = rs.getInt("total_quantity");
        int available = rs.getInt("available_quantity");
        Item.Condition cond = Item.Condition.fromString(rs.getString("condition"));
        String note = rs.getString("item_note") == null ? "" : rs.getString("item_note");

        return new Item(id, name, category, total, available, cond, note);
    }
}