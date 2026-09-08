CREATE TABLE sys_audit_log (
 id BIGINT NOT NULL, operator_user_id BIGINT NULL, operator_type VARCHAR(16) NOT NULL, action VARCHAR(64) NOT NULL,
 resource_type VARCHAR(64) NOT NULL, resource_id VARCHAR(64) NULL, child_id BIGINT NULL, request_method VARCHAR(16) NULL,
 request_path VARCHAR(512) NULL, ip VARCHAR(64) NULL, result VARCHAR(16) NOT NULL, detail TEXT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), PRIMARY KEY(id),
 KEY idx_audit_operator_time(operator_user_id,created_at), KEY idx_audit_child_time(child_id,created_at), KEY idx_audit_resource(resource_type,resource_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统与儿童业务审计日志';
INSERT INTO schema_version(version,description) VALUES('V009','audit log');
