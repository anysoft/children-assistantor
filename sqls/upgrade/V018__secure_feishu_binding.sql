CREATE TABLE feishu_bind_code (
 id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 code_hash CHAR(64) NOT NULL COMMENT '一次性绑定码 SHA-256，不保存原文',
 expires_at DATETIME(3) NOT NULL,
 consumed_at DATETIME(3) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(id),
 UNIQUE KEY uk_feishu_bind_code_hash(code_hash),
 KEY idx_feishu_bind_user_active(user_id,consumed_at,expires_at),
 CONSTRAINT fk_feishu_bind_user FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='飞书账号一次性绑定码';

INSERT INTO schema_version(version,description) VALUES('V018','secure Feishu account binding');
