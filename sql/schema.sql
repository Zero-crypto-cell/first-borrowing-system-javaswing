PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    full_name TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('ADMIN', 'BORROWER'))
);

CREATE TABLE IF NOT EXISTS items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    category TEXT NOT NULL,
    total_quantity INTEGER NOT NULL CHECK (total_quantity >= 1),
    available_quantity INTEGER NOT NULL CHECK (available_quantity >= 0 AND available_quantity <= total_quantity)
);

CREATE TABLE IF NOT EXISTS borrow_requests (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    borrower_name TEXT NOT NULL,
    item_id INTEGER NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    request_date TEXT NOT NULL,
    due_date TEXT,
    return_date TEXT,
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'RETURNED')),
    FOREIGN KEY (item_id) REFERENCES items(id)
);

INSERT OR IGNORE INTO users (username, password, full_name, role)
VALUES ('admin', 'admin123', 'CCS Lab Admin', 'ADMIN');

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'HDMI Cable (2m)', 'Cables', 5, 5
WHERE NOT EXISTS (SELECT 1 FROM items);

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Arduino Uno R3 Kit', 'Microcontrollers', 3, 3
WHERE (SELECT COUNT(*) FROM items) = 1;

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Logitech Presenter', 'Peripherals', 2, 2
WHERE (SELECT COUNT(*) FROM items) = 2;