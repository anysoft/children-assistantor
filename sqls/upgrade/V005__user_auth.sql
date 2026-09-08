CREATE TABLE sys_user (
 id BIGINT NOT NULL, username VARCHAR(64) NOT NULL, phone VARCHAR(32) NULL, email VARCHAR(128) NULL,
 password_hash VARCHAR(255) NOT NULL COMMENT 'BCrypt 密码哈希', nickname VARCHAR(64) NOT NULL, avatar_url VARCHAR(512) NULL,
 feishu_open_id VARCHAR(128) NULL COMMENT '飞书用户 Open ID，用于机器人身份映射', last_login_at DATETIME(3) NULL, last_login_ip VARCHAR(64) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_user_username(username,deleted), UNIQUE KEY uk_sys_user_phone(phone,deleted),
 UNIQUE KEY uk_sys_user_email(email,deleted), UNIQUE KEY uk_sys_user_feishu(feishu_open_id,deleted), KEY idx_sys_user_status_created(status,deleted,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户';

CREATE TABLE auth_refresh_token (
 id BIGINT NOT NULL, user_id BIGINT NOT NULL, token_hash CHAR(64) NOT NULL COMMENT 'SHA-256，不存储原始令牌',
 expires_at DATETIME(3) NOT NULL, revoked_at DATETIME(3) NULL, created_ip VARCHAR(64) NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(id), UNIQUE KEY uk_refresh_token_hash(token_hash), KEY idx_refresh_user_active(user_id,revoked_at,expires_at),
 CONSTRAINT fk_refresh_user FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Refresh Token';
INSERT INTO schema_version(version,description) VALUES('V005','user and authentication');
