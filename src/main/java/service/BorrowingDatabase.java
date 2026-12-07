package service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

final class BorrowingDatabase {
    static final String DB_FILE_NAME = "ccs_borrowing.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_FILE_NAME + "?busy_timeout=5000";

    private BorrowingDatabase() {
    }

    static Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    static void initialize() {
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
                + "item_note TEXT DEFAULT '', "
                + "admin_status TEXT NOT NULL DEFAULT 'AVAILABLE')";

        String sqlRequests = "CREATE TABLE IF NOT EXISTS borrow_requests ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "borrower_name TEXT NOT NULL, "
                + "item_id INTEGER NOT NULL, "
                + "quantity INTEGER NOT NULL, "
                + "room_lab TEXT DEFAULT '', "
                + "request_date TEXT NOT NULL, "
                + "borrow_date TEXT, "
                + "due_date TEXT, "
                + "return_date TEXT, "
                + "return_timestamp TEXT, "
                + "return_condition TEXT, "
                + "return_note TEXT DEFAULT '', "
                + "admin_note TEXT DEFAULT '', "
                + "status TEXT NOT NULL, "
                + "FOREIGN KEY (item_id) REFERENCES items(id))";
        String sqlActivity = "CREATE TABLE IF NOT EXISTS activity_log ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "timestamp TEXT NOT NULL, "
                + "admin_username TEXT NOT NULL, "
                + "action TEXT NOT NULL, "
                + "request_id INTEGER, "
                + "details TEXT NOT NULL DEFAULT '')";

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute(sqlUsers);
            stmt.execute(sqlItems);
            stmt.execute(sqlRequests);
            stmt.execute(sqlActivity);
            ensureItemColumns(conn);
            ensureBorrowRequestColumns(conn);
            InventoryService.seedDefaultItems(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Database initialization failed: " + e.getMessage(), e);
        }
    }

    private static void ensureItemColumns(Connection conn) throws SQLException {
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
        if (!existingCols.contains("admin_status")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE items ADD COLUMN admin_status TEXT NOT NULL DEFAULT 'AVAILABLE'");
            }
        }
    }

    private static void ensureBorrowRequestColumns(Connection conn) throws SQLException {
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
        if (!existingCols.contains("borrow_date")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE borrow_requests ADD COLUMN borrow_date TEXT");
            }
        }
        if (!existingCols.contains("return_timestamp")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE borrow_requests ADD COLUMN return_timestamp TEXT");
            }
        }
        if (!existingCols.contains("return_condition")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE borrow_requests ADD COLUMN return_condition TEXT");
            }
        }
        if (!existingCols.contains("return_note")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE borrow_requests ADD COLUMN return_note TEXT DEFAULT ''");
            }
        }
    }
}
