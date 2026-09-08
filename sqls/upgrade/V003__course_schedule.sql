CREATE TABLE course (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, course_name VARCHAR(128) NOT NULL, course_type VARCHAR(16) NOT NULL,
 teacher_name VARCHAR(128) NULL, location VARCHAR(255) NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_course_child(child_id,status,deleted), CONSTRAINT fk_course_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程';
CREATE TABLE course_schedule (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, course_id BIGINT NOT NULL, day_of_week TINYINT NOT NULL COMMENT '1周一至7周日', start_time TIME NOT NULL, end_time TIME NOT NULL,
 valid_from DATE NOT NULL, valid_to DATE NULL, is_last_class_of_day TINYINT(1) NOT NULL DEFAULT 0, pickup_required TINYINT(1) NOT NULL DEFAULT 0, sort_order INT NOT NULL DEFAULT 0,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_schedule_child_day_valid(child_id,day_of_week,status,deleted,valid_from,valid_to), KEY idx_schedule_course(course_id,deleted),
 CONSTRAINT fk_schedule_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_schedule_course FOREIGN KEY(course_id) REFERENCES course(id),
 CONSTRAINT chk_schedule_time CHECK(start_time<end_time), CONSTRAINT chk_schedule_valid CHECK(valid_to IS NULL OR valid_to>=valid_from), CONSTRAINT chk_schedule_day CHECK(day_of_week BETWEEN 1 AND 7)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='每周课程安排';
INSERT INTO schema_version(version, description) VALUES ('V003', 'course schedule');
