CREATE TABLE IF NOT EXISTS schema_version (
    version VARCHAR(32) NOT NULL COMMENT '数据库版本',
    description VARCHAR(255) NOT NULL COMMENT '变更说明',
    installed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据库版本记录';
INSERT INTO schema_version(version, description) VALUES ('V001', 'init base');
