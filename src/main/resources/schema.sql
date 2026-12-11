CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    mail VARCHAR(254) NOT NULL UNIQUE,
    name VARCHAR(32) NOT NULL,
    password VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS memos (
    id SERIAL PRIMARY KEY,
    owner_id INTEGER NOT NULL REFERENCES users(id),
    title VARCHAR(100) NOT NULL,
    memo_text TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- ファイル本体は Backblaze B2 に置き、DB には情報と storage_key だけを持つ
CREATE TABLE IF NOT EXISTS files (
    id SERIAL PRIMARY KEY,
    owner_id INTEGER NOT NULL REFERENCES users(id),
    title VARCHAR(100) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    size_bytes INTEGER NOT NULL,
    storage_key VARCHAR(36) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- 閲覧回数と上限はリンク全体で数える。中身が全部削除されても持ち主が分かるように owner_id を持つ
CREATE TABLE IF NOT EXISTS share_links (
    id SERIAL PRIMARY KEY,
    owner_id INTEGER NOT NULL REFERENCES users(id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE,
    max_views INTEGER,
    view_count INTEGER NOT NULL DEFAULT 0,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS share_link_memos (
    id SERIAL PRIMARY KEY,
    share_link_id INTEGER NOT NULL REFERENCES share_links(id) ON DELETE CASCADE,
    memo_id INTEGER NOT NULL REFERENCES memos(id) ON DELETE CASCADE,
    UNIQUE (share_link_id, memo_id)
);

CREATE TABLE IF NOT EXISTS share_link_files (
    id SERIAL PRIMARY KEY,
    share_link_id INTEGER NOT NULL REFERENCES share_links(id) ON DELETE CASCADE,
    file_id INTEGER NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    UNIQUE (share_link_id, file_id)
);
