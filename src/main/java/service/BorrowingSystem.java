package service;

import model.BorrowRequest;
import model.Item;
import model.Role;
import model.User;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BorrowingSystem {
    private static final String DB_URL = "jdbc:sqlite:ccs_borrowing.db?busy_timeout=5000";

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
                + "available_quantity INTEGER NOT NULL)";

        String sqlRequests = "CREATE TABLE IF NOT EXISTS borrow_requests ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "borrower_name TEXT NOT NULL, "
                + "item_id INTEGER NOT NULL, "
                + "quantity INTEGER NOT NULL, "
                + "request_date TEXT NOT NULL, "
                + "due_date TEXT, "
                + "return_date TEXT, "
                + "status TEXT NOT NULL, "
                + "FOREIGN KEY (item_id) REFERENCES items(id))";

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute(sqlUsers);
            stmt.execute(sqlItems);
            stmt.execute(sqlRequests);
        } catch (SQLException e) {
            throw new IllegalStateException("Database initialization failed: " + e.getMessage(), e);
        }
    }

    private void seedDefaultDataIfEmpty() {
        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) == 0) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO users (username, password, full_name, role) VALUES (?, ?, ?, ?)")) {
                    ps.setString(1, "admin");
                    ps.setString(2, "admin123");
                    ps.setString(3, "CCS Lab Admin");
                    ps.setString(4, Role.ADMIN.name());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed seeding admin user: " + e.getMessage(), e);
        }

        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM items")) {
            if (rs.next() && rs.getInt(1) == 0) {
                addItem("HDMI Cable (2m)", "Cables", 5);
                addItem("Arduino Uno R3 Kit", "Microcontrollers", 3);
                addItem("Logitech Presenter", "Peripherals", 2);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed seeding default items: " + e.getMessage(), e);
        }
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
        String sql = "SELECT id, name, category, total_quantity, available_quantity FROM items ORDER BY id";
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
        String sql = "SELECT id, name, category, total_quantity, available_quantity FROM items WHERE id = ?";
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
        String sql = "SELECT id, name, category, total_quantity, available_quantity FROM items "
                + "WHERE available_quantity > 0 "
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
        if (name == null || name.isBlank() || category == null || category.isBlank()) {
            throw new IllegalArgumentException("Name and category are required.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        String sql = "INSERT INTO items (name, category, total_quantity, available_quantity) VALUES (?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setString(2, category.trim());
            ps.setInt(3, quantity);
            ps.setInt(4, quantity);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed adding item: " + e.getMessage(), e);
        }
    }

    public void updateItem(int id, String newName, String newCategory, int newTotalQuantity) {
        if (newTotalQuantity < 1) {
            throw new IllegalArgumentException("Total quantity must be at least 1.");
        }
        String selectSql = "SELECT name, category, total_quantity, available_quantity FROM items WHERE id = ?";
        String updateSql = "UPDATE items SET name = ?, category = ?, total_quantity = ?, available_quantity = ? WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                String currentName;
                String currentCategory;
                int currentTotal;
                int currentAvail;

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
                    }
                }

                int borrowedCount = currentTotal - currentAvail;
                if (newTotalQuantity < borrowedCount) {
                    throw new IllegalStateException(
                            "Total quantity cannot be less than currently borrowed (" + borrowedCount + ").");
                }

                String finalName = (newName == null || newName.isBlank()) ? currentName : newName.trim();
                String finalCategory = (newCategory == null || newCategory.isBlank()) ? currentCategory : newCategory.trim();
                int finalAvail = newTotalQuantity - borrowedCount;

                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, finalName);
                    ps.setString(2, finalCategory);
                    ps.setInt(3, newTotalQuantity);
                    ps.setInt(4, finalAvail);
                    ps.setInt(5, id);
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
        return requestBorrow(borrowerName, itemId, quantity, null);
    }

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity, LocalDate dueDate) {
        if (borrowerName == null || borrowerName.isBlank()) {
            throw new IllegalArgumentException("Requester name is required.");
        }
        if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Return date cannot be in the past.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        Item item = findItem(itemId);
        if (quantity > item.getAvailableQuantity()) {
            throw new IllegalArgumentException(
                    "Requested quantity exceeds available stock (" + item.getAvailableQuantity() + ").");
        }

        LocalDate today = LocalDate.now();
        String insertSql = "INSERT INTO borrow_requests "
                + "(borrower_name, item_id, quantity, request_date, due_date, return_date, status) "
                + "VALUES (?, ?, ?, ?, ?, NULL, ?)";

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, borrowerName.trim());
            ps.setInt(2, itemId);
            ps.setInt(3, quantity);
            ps.setString(4, today.toString());
            if (dueDate == null) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, dueDate.toString());
            }
            ps.setString(6, BorrowRequest.Status.PENDING.name());
            ps.executeUpdate();

            int generatedId = 0;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    generatedId = keys.getInt(1);
                }
            }

            User borrower = new User(0, "", "", borrowerName.trim(), Role.BORROWER);
            return new BorrowRequest(generatedId, borrower, item, quantity, today, dueDate);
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
        String selectReq = "SELECT item_id, quantity, status FROM borrow_requests WHERE id = ?";
        String selectItem = "SELECT available_quantity FROM items WHERE id = ?";
        String updateItem = "UPDATE items SET available_quantity = available_quantity - ? WHERE id = ?";
        String updateReq = "UPDATE borrow_requests SET status = 'APPROVED' WHERE id = ?";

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

                if (!"PENDING".equals(status)) {
                    throw new IllegalStateException("Request is not pending.");
                }

                try (PreparedStatement ps = conn.prepareStatement(selectItem)) {
                    ps.setInt(1, itemId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Associated item not found.");
                        }
                        int available = rs.getInt("available_quantity");
                        if (qty > available) {
                            throw new IllegalStateException("Not enough available stock (" + available + ").");
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateItem)) {
                    ps.setInt(1, qty);
                    ps.setInt(2, itemId);
                    ps.executeUpdate();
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
        String selectSql = "SELECT status FROM borrow_requests WHERE id = ?";
        String updateSql = "UPDATE borrow_requests SET status = 'REJECTED' WHERE id = ?";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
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

                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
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
            throw new IllegalStateException("Failed rejecting request #" + requestId + ": " + e.getMessage(), e);
        }
    }

    public void recordReturn(int requestId) {
        String selectReq = "SELECT item_id, quantity, status FROM borrow_requests WHERE id = ?";
        String selectItem = "SELECT total_quantity, available_quantity FROM items WHERE id = ?";
        String updateItem = "UPDATE items SET available_quantity = ? WHERE id = ?";
        String updateReq = "UPDATE borrow_requests SET status = 'RETURNED', return_date = ? WHERE id = ?";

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
                        int restored = Math.min(total, avail + qty);

                        try (PreparedStatement ups = conn.prepareStatement(updateItem)) {
                            ups.setInt(1, restored);
                            ups.setInt(2, itemId);
                            ups.executeUpdate();
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateReq)) {
                    ps.setString(1, LocalDate.now().toString());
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
            throw new IllegalStateException("Failed recording return for request #" + requestId + ": " + e.getMessage(), e);
        }
    }

    private List<BorrowRequest> queryRequests(String whereAndOrderClause) {
        String sql = "SELECT r.id AS req_id, r.borrower_name, r.quantity, r.request_date, r.due_date, r.return_date, r.status, "
                + "i.id AS item_id, i.name AS item_name, i.category AS item_category, "
                + "i.total_quantity, i.available_quantity "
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

                String dueStr = rs.getString("due_date");
                LocalDate dueDate = (dueStr == null || dueStr.isBlank()) ? null : LocalDate.parse(dueStr);

                BorrowRequest req = new BorrowRequest(
                        rs.getInt("req_id"),
                        borrower,
                        item,
                        rs.getInt("quantity"),
                        LocalDate.parse(rs.getString("request_date")),
                        dueDate
                );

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
        String name = rs.getString(nameCol);
        String category = rs.getString(catCol);
        int total = rs.getInt("total_quantity");
        int available = rs.getInt("available_quantity");

        Item item = new Item(id, name, category, total);
        int borrowed = total - available;
        if (borrowed > 0) {
            item.decrementAvailable(borrowed);
        }
        return item;
    }
}