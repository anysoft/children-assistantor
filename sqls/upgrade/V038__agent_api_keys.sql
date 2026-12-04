CREATE TABLE auth_api_key (
 id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 name VARCHAR(64) NOT NULL,
 prefix VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'Public display prefix only',
 token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256; never stores the original key',
 scopes VARCHAR(512) NOT NULL COMMENT 'Explicit comma-separated scope codes',
 child_ids TEXT NOT NULL COMMENT 'Explicit comma-separated child IDs; never a wildcard',
 expires_at DATETIME(3) NOT NULL COMMENT 'UTC',
 revoked_at DATETIME(3) NULL COMMENT 'UTC',
 created_at DATETIME(3) NOT NULL COMMENT 'UTC',
 last_used_at DATETIME(3) NULL COMMENT 'UTC',
 last_used_ip VARCHAR(64) NULL,
 PRIMARY KEY(id),
 UNIQUE KEY uk_api_key_hash(token_hash),
 KEY idx_api_key_user_created(user_id,created_at),
 KEY idx_api_key_user_active(user_id,revoked_at,expires_at),
 CONSTRAINT fk_api_key_user FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Scoped Agent API credentials';

INSERT INTO schema_version(version,description) VALUES('V038','Scoped Agent API keys');
