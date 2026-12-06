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
    available_quantity INTEGER NOT NULL CHECK (available_quantity >= 0 AND available_quantity <= total_quantity),
    condition TEXT NOT NULL DEFAULT 'GOOD',
    item_note TEXT DEFAULT '',
    admin_status TEXT NOT NULL DEFAULT 'AVAILABLE'
);

CREATE TABLE IF NOT EXISTS borrow_requests (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    borrower_name TEXT NOT NULL,
    item_id INTEGER NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 1),
    room_lab TEXT DEFAULT '',
    request_date TEXT NOT NULL,
    borrow_date TEXT,
    due_date TEXT,
    return_date TEXT,
    admin_note TEXT DEFAULT '',
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'RETURNED')),
    FOREIGN KEY (item_id) REFERENCES items(id)
);

INSERT OR IGNORE INTO users (username, password, full_name, role)
VALUES ('admin', 'admin123', 'CCS Lab Admin', 'ADMIN');

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'HDMI Cable (2m)', 'Cables', 5, 5
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('HDMI Cable (2m)'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Arduino Uno R3 Kit', 'Microcontrollers', 3, 3
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Arduino Uno R3 Kit'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Logitech Presenter', 'Peripherals', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Logitech Presenter'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'USB-C to HDMI Adapter', 'Adapters', 4, 4
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('USB-C to HDMI Adapter'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Wireless Mouse', 'Peripherals', 5, 5
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Wireless Mouse'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'USB Keyboard', 'Peripherals', 5, 5
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('USB Keyboard'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT '1080p USB Webcam', 'Classroom Equipment', 3, 3
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('1080p USB Webcam'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'USB-C Charger (65W)', 'Power', 4, 4
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('USB-C Charger (65W)'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Ethernet Cable (5m)', 'Cables', 8, 8
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Ethernet Cable (5m)'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Raspberry Pi 4 Kit', 'Microcontrollers', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Raspberry Pi 4 Kit'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Document Camera', 'Classroom Equipment', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Document Camera'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Portable Projector', 'Classroom Equipment', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Portable Projector'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'HDMI Splitter (1x4)', 'Adapters', 3, 3
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('HDMI Splitter (1x4)'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'USB Microphone', 'Peripherals', 3, 3
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('USB Microphone'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Tripod Stand', 'Classroom Equipment', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Tripod Stand'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Raspberry Pi Pico Kit', 'Microcontrollers', 4, 4
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Raspberry Pi Pico Kit'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Solderless Breadboard', 'Electronics', 10, 10
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Solderless Breadboard'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'USB Flash Drive (32GB)', 'Storage', 6, 6
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('USB Flash Drive (32GB)'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Extension Cord (5m)', 'Power', 4, 4
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Extension Cord (5m)'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Ethernet USB Adapter', 'Adapters', 3, 3
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Ethernet USB Adapter'));

INSERT INTO items (name, category, total_quantity, available_quantity)
SELECT 'Laptop Cooling Pad', 'Peripherals', 2, 2
WHERE NOT EXISTS (SELECT 1 FROM items WHERE LOWER(TRIM(name)) = LOWER('Laptop Cooling Pad'));