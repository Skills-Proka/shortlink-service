CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_uuid VARCHAR(36) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS shortened_links (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    short_code VARCHAR(10) NOT NULL,
    original_url VARCHAR(2048) NOT NULL,
    max_clicks INTEGER,
    current_clicks INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    is_active BOOLEAN DEFAULT 1,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE(user_id, short_code)
);

CREATE INDEX IF NOT EXISTS idx_user_uuid ON users(user_uuid);
CREATE INDEX IF NOT EXISTS idx_short_code ON shortened_links(short_code);
CREATE INDEX IF NOT EXISTS idx_user_id ON shortened_links(user_id);
CREATE INDEX IF NOT EXISTS idx_expires_at ON shortened_links(expires_at);
CREATE INDEX IF NOT EXISTS idx_is_active ON shortened_links(is_active);