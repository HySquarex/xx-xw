CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nickname VARCHAR(64) NOT NULL,
    role VARCHAR(16) NOT NULL
);
CREATE TABLE IF NOT EXISTS note (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    content LONGTEXT NOT NULL,
    category VARCHAR(64) NOT NULL,
    tags TEXT NOT NULL,
    cover_url VARCHAR(2048),
    status VARCHAR(16) NOT NULL,
    comment_count INT NOT NULL DEFAULT 0,
    published_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_note_author FOREIGN KEY (author_id) REFERENCES app_user(id),
    INDEX idx_note_public (status,created_at,id),
    INDEX idx_note_author (author_id,status,id)
);
CREATE TABLE IF NOT EXISTS note_comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    note_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    root_id BIGINT NULL,
    reply_to_comment_id BIGINT NULL,
    content TEXT NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_comment_note FOREIGN KEY (note_id) REFERENCES note(id),
    CONSTRAINT fk_comment_author FOREIGN KEY (author_id) REFERENCES app_user(id),
    CONSTRAINT fk_comment_root FOREIGN KEY (root_id) REFERENCES note_comment(id),
    CONSTRAINT fk_comment_reply FOREIGN KEY (reply_to_comment_id) REFERENCES note_comment(id),
    INDEX idx_comment_floor (note_id,root_id,id)
);
CREATE TABLE IF NOT EXISTS sensitive_word (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    word VARCHAR(160) NOT NULL,
    kind VARCHAR(8) NOT NULL,
    category VARCHAR(64) NOT NULL,
    enabled BOOLEAN NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_sensitive_word UNIQUE (word, kind)
);
CREATE TABLE IF NOT EXISTS search_sync_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    note_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    last_error TEXT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_sync_note FOREIGN KEY (note_id) REFERENCES note(id),
    INDEX idx_sync_pending (status,id)
);

-- 维护窗口跨重启保留，防止重建未完成时意外恢复写入。
CREATE TABLE IF NOT EXISTS search_index_rebuild (
    id BIGINT PRIMARY KEY,
    target_version VARCHAR(100) NOT NULL,
    stage VARCHAR(20) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL
);
INSERT IGNORE INTO search_index_rebuild (id, target_version, stage, updated_at)
VALUES (1, '', 'IDLE', CURRENT_TIMESTAMP(6));
