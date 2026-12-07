package service;

import model.BorrowRequest;
import model.BorrowRequest.ReturnCondition;
import model.Item;
import model.Role;
import model.RequestStatusCounts;
import model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

final class BorrowRequestService {
    private Connection connect() throws SQLException {
        return BorrowingDatabase.connect();
    }

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity) {
        return requestBorrow(borrowerName, itemId, quantity, "", LocalDate.now());
    }

    public BorrowRequest requestBorrow(String borrowerName, int itemId, int quantity, String roomLab) {
        return requestBorrow(borrowerName, itemId, quantity, roomLab, LocalDate.now());
    }

    public BorrowRequest requestBorrow(
            String borrowerName,
            int itemId,
            int quantity,
            String roomLab,
            LocalDate borrowDate
    ) {
        if (borrowerName == null || borrowerName.isBlank()) {
            throw new IllegalArgumentException("Requester name is required.");
        }
        if (borrowDate == null || borrowDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Borrow date cannot be in the past.");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        String cleanedRoom = roomLab == null ? "" : roomLab.trim();
        String selectItemSql = "SELECT name, category, total_quantity, available_quantity, condition, item_note "
                + "FROM items WHERE id = ?";
        String decrementItemSql = "UPDATE items SET available_quantity = available_quantity - ? WHERE id = ?";
        String insertReqSql = "INSERT INTO borrow_requests "
                + "(borrower_name, item_id, quantity, room_lab, request_date, borrow_date, due_date, return_date, admin_note, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, NULL, NULL, '', ?)";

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
                        item = InventoryService.mapItemRow(rs, itemId, "name", "category");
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
                    ps.setString(6, borrowDate.toString());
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
                return new BorrowRequest(
                        generatedId, borrower, updatedItem, quantity, cleanedRoom, today, borrowDate, null);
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

        String selectSql = "SELECT status, borrow_date, request_date FROM borrow_requests WHERE id = ?";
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
                        LocalDate borrowDate = parseDate(
                                rs.getString("borrow_date"),
                                LocalDate.parse(rs.getString("request_date"))
                        );
                        if (dueDate.isBefore(borrowDate)) {
                            throw new IllegalArgumentException("Return date cannot be before the borrow date.");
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

    public List<BorrowRequest> getRequestsByBorrower(String borrowerName) {
        if (borrowerName == null || borrowerName.isBlank()) {
            throw new IllegalArgumentException("Requester name is required to find requests.");
        }
        return queryRequests(
                "WHERE LOWER(TRIM(r.borrower_name)) = LOWER(?) "
                        + "AND r.status IN ('PENDING', 'APPROVED', 'REJECTED') ORDER BY r.id DESC",
                borrowerName.trim()
        );
    }

    public RequestStatusCounts getRequestStatusCounts() {
        String sql = "SELECT "
                + "COUNT(CASE WHEN status = 'PENDING' THEN 1 END) AS pending_count, "
                + "COUNT(CASE WHEN status = 'APPROVED' THEN 1 END) AS approved_count, "
                + "COUNT(CASE WHEN status = 'REJECTED' THEN 1 END) AS rejected_count "
                + "FROM borrow_requests";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("Request status counts were not returned.");
            }
            return new RequestStatusCounts(
                    rs.getInt("pending_count"),
                    rs.getInt("approved_count"),
                    rs.getInt("rejected_count")
            );
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading request status counts: " + e.getMessage(), e);
        }
    }

    public void approve(int requestId) {
        String selectReq = "SELECT status, due_date FROM borrow_requests WHERE id = ?";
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
                        String dueDate = rs.getString("due_date");
                        if (dueDate == null || dueDate.isBlank()) {
                            throw new IllegalStateException("Set a return date before approving the request.");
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

    public void recordReturn(int requestId, ReturnCondition returnCondition, String returnNote) {
        if (returnCondition == null) {
            throw new IllegalArgumentException("Select the returned item's condition.");
        }
        String cleanedNote = returnNote == null ? "" : returnNote.trim();
        if (cleanedNote.length() > 255) {
            throw new IllegalArgumentException("Return note must be 255 characters or fewer.");
        }
        if (returnCondition != ReturnCondition.GOOD && cleanedNote.isBlank()) {
            throw new IllegalArgumentException("A note is required for damaged or missing-parts returns.");
        }

        String selectReq = "SELECT item_id, quantity, status FROM borrow_requests WHERE id = ?";
        String selectItem = "SELECT total_quantity, available_quantity, condition FROM items WHERE id = ?";
        String updateItem = "UPDATE items SET available_quantity = ? WHERE id = ?";
        String updateReq = "UPDATE borrow_requests SET status = 'RETURNED', return_date = ?, "
                + "return_timestamp = ?, return_condition = ?, return_note = ? WHERE id = ?";
        String returnedAt = Instant.now().toString();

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
                        int restored = returnCondition == ReturnCondition.GOOD
                                ? Math.min(maxBorrowable, avail + qty)
                                : avail;

                        try (PreparedStatement ups = conn.prepareStatement(updateItem)) {
                            ups.setInt(1, restored);
                            ups.setInt(2, itemId);
                            ups.executeUpdate();
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateReq)) {
                    ps.setString(1, LocalDate.now().toString());
                    ps.setString(2, returnedAt);
                    ps.setString(3, returnCondition.name());
                    ps.setString(4, cleanedNote);
                    ps.setInt(5, requestId);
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
        return queryRequests(whereAndOrderClause, null);
    }

    private List<BorrowRequest> queryRequests(String whereAndOrderClause, String borrowerName) {
        String sql = "SELECT r.id AS req_id, r.borrower_name, r.quantity, r.room_lab, "
                + "r.request_date, r.borrow_date, r.due_date, r.return_date, r.return_timestamp, "
                + "r.return_condition, r.return_note, r.admin_note, r.status, "
                + "i.id AS item_id, i.name AS item_name, i.category AS item_category, "
                + "i.total_quantity, i.available_quantity, i.condition, i.item_note "
                + "FROM borrow_requests r "
                + "JOIN items i ON r.item_id = i.id "
                + whereAndOrderClause;

        List<BorrowRequest> list = new ArrayList<>();
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (borrowerName != null) {
                ps.setString(1, borrowerName);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Item item = InventoryService.mapItemRow(rs, "item_id", "item_name", "item_category");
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
                            parseDate(rs.getString("borrow_date"), LocalDate.parse(rs.getString("request_date"))),
                            dueDate
                    );

                    req.setAdminNote(rs.getString("admin_note"));
                    req.setStatus(BorrowRequest.Status.valueOf(rs.getString("status")));
                    String retDate = rs.getString("return_date");
                    if (retDate != null && !retDate.isBlank()) {
                        req.setReturnDate(LocalDate.parse(retDate));
                    }
                    String returnCondition = rs.getString("return_condition");
                    ReturnCondition parsedCondition = null;
                    if (returnCondition != null && !returnCondition.isBlank()) {
                        try {
                            parsedCondition = ReturnCondition.valueOf(returnCondition);
                        } catch (IllegalArgumentException e) {
                            throw new IllegalStateException(
                                    "Unknown return condition '" + returnCondition + "' for request #"
                                            + rs.getInt("req_id") + ".",
                                    e
                            );
                        }
                    }
                    req.setReturnDetails(
                            parsedCondition,
                            rs.getString("return_note"),
                            rs.getString("return_timestamp")
                    );

                    list.add(req);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed loading borrow requests: " + e.getMessage(), e);
        }
        return list;
    }

    private LocalDate parseDate(String value, LocalDate fallback) {
        return value == null || value.isBlank() ? fallback : LocalDate.parse(value);
    }

}
