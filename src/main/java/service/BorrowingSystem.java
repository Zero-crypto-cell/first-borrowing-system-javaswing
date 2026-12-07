package service;

import model.BorrowRequest;
import model.BorrowRequest.ReturnCondition;
import model.AdminActivityEntry;
import model.Item;
import model.Role;
import model.RequestStatusCounts;
import model.User;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BorrowingSystem {
    private final InventoryService inventory = new InventoryService();
    private final BorrowRequestService requests = new BorrowRequestService();
    private final ActivityLogService activityLog = new ActivityLogService();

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
        BorrowingDatabase.initialize();
        ensureDefaultAdminExists();
    }

    private Connection connect() throws SQLException {
        return BorrowingDatabase.connect();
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
        return inventory.ensureDefaultItems();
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
            if (item.isAvailable() && item.getAdminStatus() == Item.AdminStatus.AVAILABLE) {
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
        return inventory.getAllItems();
    }

    public Item findItem(int id) {
        return inventory.findItem(id);
    }

    public List<Item> searchAvailable(String keyword) {
        return inventory.searchAvailable(keyword);
    }

    public void addItem(String name, String category, int quantity) {
        inventory.addItem(name, category, quantity);
    }

    public void addItem(String name, String category, int quantity, Item.Condition condition, String itemNote) {
        inventory.addItem(name, category, quantity, condition, itemNote);
    }

    public void updateItem(int id, String newName, String newCategory, int newTotalQuantity) {
        inventory.updateItem(id, newName, newCategory, newTotalQuantity);
    }

    public void updateItem(
            int id,
            String newName,
            String newCategory,
            int newTotalQuantity,
            Item.Condition newCondition,
            String newItemNote
    ) {
        inventory.updateItem(id, newName, newCategory, newTotalQuantity, newCondition, newItemNote);
    }

    public void removeItem(int id) {
        inventory.removeItem(id);
    }

    public void setItemAdminStatus(int id, Item.AdminStatus status) {
        inventory.setAdminStatus(id, status);
    }

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity) {
        return requests.requestBorrow(borrowerName, itemId, quantity);
    }

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity, String roomLab) {
        return requests.requestBorrow(borrowerName, itemId, quantity, roomLab);
    }

    public BorrowRequest requestBorrow(
            String borrowerName,
            int itemId,
            int quantity,
            String roomLab,
            LocalDate borrowDate
    ) {
        return requests.requestBorrow(borrowerName, itemId, quantity, roomLab, borrowDate);
    }

    public void setDueDate(int requestId, LocalDate dueDate) {
        requests.setDueDate(requestId, dueDate);
    }

    public List<BorrowRequest> getPendingRequests() {
        return requests.getPendingRequests();
    }

    public List<BorrowRequest> getBorrowedRecords() {
        return requests.getBorrowedRecords();
    }

    public List<BorrowRequest> getHistory() {
        return requests.getHistory();
    }

    public List<BorrowRequest> getReturnedRecords() {
        return requests.getHistory().stream()
                .filter(request -> request.getStatus() == BorrowRequest.Status.RETURNED)
                .toList();
    }

    public List<AdminActivityEntry> getActivityLog() {
        return activityLog.getEntries();
    }

    public void logActivity(String adminUsername, String action, Integer requestId, String details) {
        activityLog.log(adminUsername, action, requestId, details);
    }

    public List<BorrowRequest> getRequestsByBorrower(String borrowerName) {
        return requests.getRequestsByBorrower(borrowerName);
    }

    public RequestStatusCounts getRequestStatusCounts() {
        return requests.getRequestStatusCounts();
    }

    public void approve(int requestId) {
        requests.approve(requestId);
    }

    public void reject(int requestId) {
        requests.reject(requestId);
    }

    public void reject(int requestId, String adminNote) {
        requests.reject(requestId, adminNote);
    }

    public void recordReturn(int requestId, ReturnCondition condition, String note) {
        requests.recordReturn(requestId, condition, note);
    }

    public void exportDatabaseSnapshot(Path destination) {
        if (destination == null) {
            throw new IllegalArgumentException("Backup destination file is required.");
        }
        Path source = Path.of(BorrowingDatabase.DB_FILE_NAME).toAbsolutePath().normalize();
        Path target = destination.toAbsolutePath().normalize();
        if (source.equals(target)) {
            throw new IllegalArgumentException("The backup destination cannot be the active database file.");
        }
        if (!Files.exists(source)) {
            throw new IllegalStateException(
                    "Database file '" + BorrowingDatabase.DB_FILE_NAME + "' was not found.");
        }

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA wal_checkpoint(FULL)");
        } catch (SQLException e) {
            throw new IllegalStateException("Failed preparing database backup: " + e.getMessage(), e);
        }

        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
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


}