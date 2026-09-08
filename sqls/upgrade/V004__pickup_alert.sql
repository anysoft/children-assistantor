CREATE TABLE pickup_plan (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, course_schedule_id BIGINT NULL, pickup_type VARCHAR(16) NOT NULL, pickup_location VARCHAR(255) NOT NULL,
 expected_pickup_time TIME NOT NULL, remind_before_minutes INT NOT NULL DEFAULT 20, grace_period_minutes INT NOT NULL DEFAULT 10, enabled TINYINT(1) NOT NULL DEFAULT 1, pickup_user_id BIGINT NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_pickup_plan_child(child_id,enabled,status,deleted), KEY idx_pickup_plan_schedule(course_schedule_id,deleted), CONSTRAINT fk_pickup_plan_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_pickup_plan_schedule FOREIGN KEY(course_schedule_id) REFERENCES course_schedule(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接送计划';
CREATE TABLE pickup_record (
 id BIGINT NOT NULL, pickup_plan_id BIGINT NOT NULL, child_id BIGINT NOT NULL, schedule_date DATE NOT NULL, expected_pickup_time DATETIME(3) NOT NULL, actual_pickup_time DATETIME(3) NULL, pickup_user_id BIGINT NULL, pickup_status VARCHAR(24) NOT NULL, confirmed_at DATETIME(3) NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_pickup_record_plan_date(pickup_plan_id,schedule_date,deleted), KEY idx_pickup_record_due(pickup_status,expected_pickup_time,deleted), KEY idx_pickup_record_child_date(child_id,schedule_date,deleted), CONSTRAINT fk_pickup_record_plan FOREIGN KEY(pickup_plan_id) REFERENCES pickup_plan(id), CONSTRAINT fk_pickup_record_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接送执行记录';
CREATE TABLE alert_rule (
 id BIGINT NOT NULL, child_id BIGINT NULL, alert_type VARCHAR(32) NOT NULL, source_type VARCHAR(32) NOT NULL, source_id BIGINT NULL, trigger_type VARCHAR(16) NOT NULL, minutes_before INT NULL, grace_period_minutes INT NULL, enabled TINYINT(1) NOT NULL DEFAULT 1, alert_level VARCHAR(16) NOT NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_alert_rule_source(source_type,source_id,enabled,status,deleted), KEY idx_alert_rule_child(child_id,enabled,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通用告警规则';
CREATE TABLE alert_event (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, alert_rule_id BIGINT NULL, alert_type VARCHAR(32) NOT NULL, source_type VARCHAR(32) NOT NULL, source_id BIGINT NULL, alert_level VARCHAR(16) NOT NULL, title VARCHAR(255) NOT NULL, content TEXT NOT NULL,
 scheduled_at DATETIME(3) NOT NULL, triggered_at DATETIME(3) NULL, acknowledged_at DATETIME(3) NULL, event_status VARCHAR(24) NOT NULL, dedup_key VARCHAR(191) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_alert_event_dedup(dedup_key), KEY idx_alert_event_trigger(event_status,scheduled_at,deleted), KEY idx_alert_event_child(child_id,event_status,scheduled_at,deleted), KEY idx_alert_event_source(source_type,source_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警事件';
INSERT INTO schema_version(version, description) VALUES ('V004', 'pickup and alert');
