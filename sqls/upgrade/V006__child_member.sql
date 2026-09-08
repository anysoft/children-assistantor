CREATE TABLE child_member (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, user_id BIGINT NOT NULL, relation_type VARCHAR(32) NOT NULL,
 member_role VARCHAR(24) NOT NULL, display_name VARCHAR(64) NULL, is_primary TINYINT(1) NOT NULL DEFAULT 0,
 joined_at DATETIME(3) NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 active_owner_child_id BIGINT GENERATED ALWAYS AS (CASE WHEN member_role='CHILD_OWNER' AND status='ACTIVE' AND deleted=0 THEN child_id ELSE NULL END) STORED COMMENT '保证每个儿童最多一个有效Owner',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_child_member(child_id,user_id,deleted), UNIQUE KEY uk_child_one_active_owner(active_owner_child_id),
 KEY idx_child_member_user(user_id,status,deleted), KEY idx_child_member_child(child_id,status,deleted),
 CONSTRAINT fk_child_member_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_child_member_user FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户与儿童成员关系；现实关系与儿童权限分离';
INSERT INTO schema_version(version,description) VALUES('V006','child member');
