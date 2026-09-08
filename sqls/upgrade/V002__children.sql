CREATE TABLE child (
 id BIGINT NOT NULL, family_id BIGINT NULL COMMENT '预留家庭ID', name VARCHAR(64) NOT NULL, nickname VARCHAR(64) NULL,
 gender VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN', birthday DATE NULL, avatar_url VARCHAR(512) NULL, timezone VARCHAR(64) NOT NULL,
 school_name VARCHAR(128) NULL, grade_name VARCHAR(64) NULL, class_name VARCHAR(64) NULL,
 birth_height_cm DECIMAL(5,2) NULL, birth_weight_kg DECIMAL(5,2) NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_child_family_status(family_id,status,deleted), KEY idx_child_name(name,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童档案';
INSERT INTO schema_version(version, description) VALUES ('V002', 'children');
