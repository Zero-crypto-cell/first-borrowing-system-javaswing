-- Authenticate admin user
SELECT id, username, password, full_name, role
FROM users
WHERE LOWER(username) = LOWER(?) AND password = ?;

-- Search available items for instructor borrow form
SELECT id, name, category, total_quantity, available_quantity
FROM items
WHERE available_quantity > 0
  AND (LOWER(name) LIKE ? OR LOWER(category) LIKE ?)
ORDER BY id;

-- List all inventory items for admin view
SELECT id, name, category, total_quantity, available_quantity
FROM items
ORDER BY id;

-- Find single item by ID
SELECT id, name, category, total_quantity, available_quantity
FROM items
WHERE id = ?;

-- Insert a new inventory item
INSERT INTO items (name, category, total_quantity, available_quantity)
VALUES (?, ?, ?, ?);

-- Update item details and stock
UPDATE items
SET name = ?, category = ?, total_quantity = ?, available_quantity = ?
WHERE id = ?;

-- Check for active approved borrows before item removal
SELECT COUNT(*)
FROM borrow_requests
WHERE item_id = ? AND status = 'APPROVED';

-- Delete an item by ID
DELETE FROM items
WHERE id = ?;

-- Create a new PENDING borrow request
INSERT INTO borrow_requests (
    borrower_name, item_id, quantity, room_lab, request_date, borrow_date,
    due_date, return_date, admin_note, status
)
VALUES (?, ?, ?, ?, ?, ?, NULL, NULL, '', 'PENDING');

-- Fetch pending borrow requests
SELECT
    r.id AS req_id,
    r.borrower_name,
    r.quantity,
    r.room_lab,
    r.request_date,
    r.borrow_date,
    r.due_date,
    r.return_date,
    r.admin_note,
    r.status,
    i.id AS item_id,
    i.name AS item_name,
    i.category AS item_category,
    i.total_quantity,
    i.available_quantity
FROM borrow_requests r
JOIN items i ON r.item_id = i.id
WHERE r.status = 'PENDING'
ORDER BY r.id DESC;

-- Fetch currently borrowed (APPROVED) records
SELECT
    r.id AS req_id,
    r.borrower_name,
    r.quantity,
    r.room_lab,
    r.request_date,
    r.borrow_date,
    r.due_date,
    r.return_date,
    r.admin_note,
    r.status,
    i.id AS item_id,
    i.name AS item_name,
    i.category AS item_category,
    i.total_quantity,
    i.available_quantity
FROM borrow_requests r
JOIN items i ON r.item_id = i.id
WHERE r.status = 'APPROVED'
ORDER BY r.id DESC;

-- Fetch instructor-visible request statuses
SELECT
    r.id AS req_id,
    r.borrower_name,
    r.quantity,
    r.room_lab,
    r.request_date,
    r.borrow_date,
    r.due_date,
    r.return_date,
    r.admin_note,
    r.status,
    i.id AS item_id,
    i.name AS item_name,
    i.category AS item_category,
    i.total_quantity,
    i.available_quantity
FROM borrow_requests r
JOIN items i ON r.item_id = i.id
WHERE LOWER(TRIM(r.borrower_name)) = LOWER(?)
  AND r.status IN ('PENDING', 'APPROVED', 'REJECTED')
ORDER BY r.id DESC;

-- Approve a borrow request (inside a transaction)
BEGIN TRANSACTION;
UPDATE items
SET available_quantity = available_quantity - ?
WHERE id = ? AND available_quantity >= ?;

UPDATE borrow_requests
SET status = 'APPROVED'
WHERE id = ? AND status = 'PENDING';
COMMIT;

-- Reject a pending borrow request
UPDATE borrow_requests
SET status = 'REJECTED'
WHERE id = ? AND status = 'PENDING';

-- Record return of a borrowed item (inside a transaction)
BEGIN TRANSACTION;
UPDATE items
SET available_quantity = MIN(total_quantity, available_quantity + ?)
WHERE id = ?;

UPDATE borrow_requests
SET status = 'RETURNED', return_date = ?
WHERE id = ? AND status = 'APPROVED';
COMMIT;