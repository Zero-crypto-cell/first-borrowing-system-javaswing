package service;

import model.AdminActivityEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class ActivityLogService {
    private static final Set<String> ACTIONS = Set.of(
            "APPROVED", "REJECTED", "RETURNED", "EXTENDED",
            "ITEM_ADDED", "ITEM_EDITED", "LOGIN", "LOGOUT", "BACKUP"
    );

    void log(String adminUsername, String action, Integer requestId, String details) {
        if (adminUsername == null || adminUsername.isBlank()) {
            throw new IllegalArgumentException("Administrator username is required for activity logging.");
        }
        if (action == null || !ACTIONS.contains(action)) {
            throw new IllegalArgumentException("Unsupported activity action: " + action);
        }
        String sql = "INSERT INTO activity_log "
                + "(timestamp, admin_username, action, request_id, details) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = BorrowingDatabase.connect();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, Instant.now().toString());
            statement.setString(2, adminUsername.trim());
            statement.setString(3, action);
            if (requestId == null) {
                statement.setNull(4, java.sql.Types.INTEGER);
            } else {
                statement.setInt(4, requestId);
            }
            statement.setString(5, details == null ? "" : details.trim());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed recording administrator activity: " + e.getMessage(), e);
        }
    }

    List<AdminActivityEntry> getEntries() {
        String sql = "SELECT id, timestamp, admin_username, action, request_id, details "
                + "FROM activity_log ORDER BY timestamp DESC, id DESC";
        List<AdminActivityEntry> entries = new ArrayList<>();
        try (Connection conn = BorrowingDatabase.connect();
             PreparedStatement statement = conn.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                int requestId = rs.getInt("request_id");
                Integer nullableRequestId = rs.wasNull() ? null : requestId;
                entries.add(new AdminActivityEntry(
                        rs.getInt("id"),
                        rs.getString("timestamp"),
                        rs.getString("admin_username"),
                        rs.getString("action"),
                        nullableRequestId,
                        rs.getString("details")
                ));
            }
            return entries;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading administrator activity: " + e.getMessage(), e);
        }
    }
}
