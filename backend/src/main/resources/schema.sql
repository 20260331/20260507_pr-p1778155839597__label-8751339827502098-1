CREATE TABLE IF NOT EXISTS users (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    username    TEXT    NOT NULL UNIQUE,
    password    TEXT    NOT NULL,
    nickname    TEXT,
    role        TEXT    DEFAULT 'USER',
    status      INTEGER DEFAULT 1,
    created_at  TEXT    DEFAULT (datetime('now','localtime')),
    updated_at  TEXT    DEFAULT (datetime('now','localtime'))
);

CREATE TABLE IF NOT EXISTS categories (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT    NOT NULL UNIQUE,
    description TEXT,
    sort_order  INTEGER DEFAULT 0,
    created_at  TEXT    DEFAULT (datetime('now','localtime'))
);

CREATE TABLE IF NOT EXISTS books (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    title           TEXT    NOT NULL,
    author          TEXT,
    isbn            TEXT,
    publisher       TEXT,
    category_id     INTEGER,
    total_stock     INTEGER DEFAULT 0,
    available_stock INTEGER DEFAULT 0,
    description     TEXT,
    cover_url       TEXT,
    created_at      TEXT    DEFAULT (datetime('now','localtime')),
    updated_at      TEXT    DEFAULT (datetime('now','localtime'))
);

CREATE TABLE IF NOT EXISTS borrow_records (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id     INTEGER NOT NULL,
    book_id     INTEGER NOT NULL,
    borrow_date TEXT,
    due_date    TEXT,
    return_date TEXT,
    status      TEXT    DEFAULT 'BORROWED',
    renew_count INTEGER DEFAULT 0,
    created_at  TEXT    DEFAULT (datetime('now','localtime'))
);

CREATE TABLE IF NOT EXISTS operation_logs (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id     INTEGER,
    username    TEXT,
    operation   TEXT,
    method      TEXT,
    params      TEXT,
    ip          TEXT,
    created_at  TEXT    DEFAULT (datetime('now','localtime'))
);

-- 兼容已有数据库：为 borrow_records 添加 renew_count 列（如果不存在）
-- SQLite 不支持 IF NOT EXISTS，通过 PRAGMA 检查后忽略错误
ALTER TABLE borrow_records ADD COLUMN renew_count INTEGER DEFAULT 0;

CREATE TABLE IF NOT EXISTS reservations (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL,
    book_id         INTEGER NOT NULL,
    status          TEXT    DEFAULT 'PENDING',
    queue_position  INTEGER DEFAULT 0,
    created_at      TEXT    DEFAULT (datetime('now','localtime')),
    updated_at      TEXT    DEFAULT (datetime('now','localtime')),
    notified_at     TEXT
);
