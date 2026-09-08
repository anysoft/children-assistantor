-- children-assistantor 当前完整数据库结构（MySQL 8.0+），可独立初始化新库。
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS=0;

CREATE TABLE schema_version (
 version VARCHAR(32) NOT NULL COMMENT '数据库版本', description VARCHAR(255) NOT NULL COMMENT '变更说明',
 installed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), PRIMARY KEY(version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据库版本记录';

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

CREATE TABLE course (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, course_name VARCHAR(128) NOT NULL, course_type VARCHAR(16) NOT NULL,
 teacher_name VARCHAR(128) NULL, location VARCHAR(255) NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_course_child(child_id,status,deleted), CONSTRAINT fk_course_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程';

CREATE TABLE course_schedule (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, course_id BIGINT NOT NULL, day_of_week TINYINT NOT NULL COMMENT '1周一至7周日',
 start_time TIME NOT NULL, end_time TIME NOT NULL, valid_from DATE NOT NULL, valid_to DATE NULL,
 is_last_class_of_day TINYINT(1) NOT NULL DEFAULT 0 COMMENT '显式标记当天最后课程', pickup_required TINYINT(1) NOT NULL DEFAULT 0, sort_order INT NOT NULL DEFAULT 0,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_schedule_child_day_valid(child_id,day_of_week,status,deleted,valid_from,valid_to), KEY idx_schedule_course(course_id,deleted),
 CONSTRAINT fk_schedule_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_schedule_course FOREIGN KEY(course_id) REFERENCES course(id),
 CONSTRAINT chk_schedule_time CHECK(start_time<end_time), CONSTRAINT chk_schedule_valid CHECK(valid_to IS NULL OR valid_to>=valid_from), CONSTRAINT chk_schedule_day CHECK(day_of_week BETWEEN 1 AND 7)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='每周课程安排';

CREATE TABLE pickup_plan (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, course_schedule_id BIGINT NULL, pickup_type VARCHAR(16) NOT NULL,
 pickup_location VARCHAR(255) NOT NULL, expected_pickup_time TIME NOT NULL, remind_before_minutes INT NOT NULL DEFAULT 20,
 grace_period_minutes INT NOT NULL DEFAULT 10, enabled TINYINT(1) NOT NULL DEFAULT 1, pickup_user_id BIGINT NULL COMMENT '预留家庭成员ID', remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_pickup_plan_child(child_id,enabled,status,deleted), KEY idx_pickup_plan_schedule(course_schedule_id,deleted),
 CONSTRAINT fk_pickup_plan_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_pickup_plan_schedule FOREIGN KEY(course_schedule_id) REFERENCES course_schedule(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接送计划';

CREATE TABLE pickup_record (
 id BIGINT NOT NULL, pickup_plan_id BIGINT NOT NULL, child_id BIGINT NOT NULL, schedule_date DATE NOT NULL,
 expected_pickup_time DATETIME(3) NOT NULL, actual_pickup_time DATETIME(3) NULL, pickup_user_id BIGINT NULL,
 pickup_status VARCHAR(24) NOT NULL, confirmed_at DATETIME(3) NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_pickup_record_plan_date(pickup_plan_id,schedule_date,deleted),
 KEY idx_pickup_record_due(pickup_status,expected_pickup_time,deleted), KEY idx_pickup_record_child_date(child_id,schedule_date,deleted),
 CONSTRAINT fk_pickup_record_plan FOREIGN KEY(pickup_plan_id) REFERENCES pickup_plan(id), CONSTRAINT fk_pickup_record_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='接送执行记录';

CREATE TABLE alert_rule (
 id BIGINT NOT NULL, child_id BIGINT NULL, alert_type VARCHAR(32) NOT NULL, source_type VARCHAR(32) NOT NULL,
 source_id BIGINT NULL, trigger_type VARCHAR(16) NOT NULL, minutes_before INT NULL, grace_period_minutes INT NULL,
 enabled TINYINT(1) NOT NULL DEFAULT 1, alert_level VARCHAR(16) NOT NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), KEY idx_alert_rule_source(source_type,source_id,enabled,status,deleted), KEY idx_alert_rule_child(child_id,enabled,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通用告警规则';

CREATE TABLE alert_event (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, alert_rule_id BIGINT NULL, alert_type VARCHAR(32) NOT NULL,
 source_type VARCHAR(32) NOT NULL, source_id BIGINT NULL, alert_level VARCHAR(16) NOT NULL,
 title VARCHAR(255) NOT NULL, content TEXT NOT NULL, scheduled_at DATETIME(3) NOT NULL, triggered_at DATETIME(3) NULL,
 acknowledged_at DATETIME(3) NULL, event_status VARCHAR(24) NOT NULL, dedup_key VARCHAR(191) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_alert_event_dedup(dedup_key), KEY idx_alert_event_trigger(event_status,scheduled_at,deleted),
 KEY idx_alert_event_child(child_id,event_status,scheduled_at,deleted), KEY idx_alert_event_source(source_type,source_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='告警事件';

CREATE TABLE sys_user (
 id BIGINT NOT NULL, username VARCHAR(64) NOT NULL, phone VARCHAR(32) NULL, email VARCHAR(128) NULL, password_hash VARCHAR(255) NOT NULL,
 nickname VARCHAR(64) NOT NULL, avatar_url VARCHAR(512) NULL, feishu_open_id VARCHAR(128) NULL, last_login_at DATETIME(3) NULL, last_login_ip VARCHAR(64) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_user_username(username,deleted), UNIQUE KEY uk_sys_user_phone(phone,deleted), UNIQUE KEY uk_sys_user_email(email,deleted), UNIQUE KEY uk_sys_user_feishu(feishu_open_id,deleted), KEY idx_sys_user_status_created(status,deleted,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户';
CREATE TABLE auth_refresh_token (
 id BIGINT NOT NULL, user_id BIGINT NOT NULL, token_hash CHAR(64) NOT NULL, expires_at DATETIME(3) NOT NULL, revoked_at DATETIME(3) NULL, created_ip VARCHAR(64) NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(id), UNIQUE KEY uk_refresh_token_hash(token_hash), KEY idx_refresh_user_active(user_id,revoked_at,expires_at), CONSTRAINT fk_refresh_user FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Refresh Token';
CREATE TABLE child_member (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, user_id BIGINT NOT NULL, relation_type VARCHAR(32) NOT NULL, member_role VARCHAR(24) NOT NULL, display_name VARCHAR(64) NULL, is_primary TINYINT(1) NOT NULL DEFAULT 0, joined_at DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, active_owner_child_id BIGINT GENERATED ALWAYS AS (CASE WHEN member_role='CHILD_OWNER' AND status='ACTIVE' AND deleted=0 THEN child_id ELSE NULL END) STORED,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_child_member(child_id,user_id,deleted), UNIQUE KEY uk_child_one_active_owner(active_owner_child_id), KEY idx_child_member_user(user_id,status,deleted), KEY idx_child_member_child(child_id,status,deleted),
 CONSTRAINT fk_child_member_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_child_member_user FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户与儿童成员关系';
CREATE TABLE child_member_invitation (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, inviter_user_id BIGINT NOT NULL, invitee_user_id BIGINT NULL, invite_phone VARCHAR(32) NULL, invite_email VARCHAR(128) NULL,
 relation_type VARCHAR(32) NOT NULL, member_role VARCHAR(24) NOT NULL, invite_token_hash CHAR(64) NOT NULL, expires_at DATETIME(3) NOT NULL, accepted_at DATETIME(3) NULL, invite_status VARCHAR(16) NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 PRIMARY KEY(id), UNIQUE KEY uk_invitation_token(invite_token_hash), KEY idx_invitation_child_status(child_id,invite_status,expires_at), KEY idx_invitation_invitee(invitee_user_id,invite_status),
 CONSTRAINT fk_invitation_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_invitation_inviter FOREIGN KEY(inviter_user_id) REFERENCES sys_user(id), CONSTRAINT fk_invitation_invitee FOREIGN KEY(invitee_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童成员邀请';
CREATE TABLE sys_role (
 id BIGINT NOT NULL, role_code VARCHAR(64) NOT NULL, role_name VARCHAR(64) NOT NULL, description VARCHAR(255) NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_role_code(role_code,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台系统角色';
CREATE TABLE sys_permission (
 id BIGINT NOT NULL, permission_code VARCHAR(128) NOT NULL, permission_name VARCHAR(128) NOT NULL, description VARCHAR(255) NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_permission_code(permission_code,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台系统权限';
CREATE TABLE sys_user_role (
 id BIGINT NOT NULL, user_id BIGINT NOT NULL, role_id BIGINT NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_user_role(user_id,role_id), KEY idx_sys_user_role_role(role_id), CONSTRAINT fk_user_role_user FOREIGN KEY(user_id) REFERENCES sys_user(id), CONSTRAINT fk_user_role_role FOREIGN KEY(role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户平台角色';
CREATE TABLE sys_role_permission (
 id BIGINT NOT NULL, role_id BIGINT NOT NULL, permission_id BIGINT NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_role_permission(role_id,permission_id), KEY idx_role_permission_permission(permission_id), CONSTRAINT fk_role_permission_role FOREIGN KEY(role_id) REFERENCES sys_role(id), CONSTRAINT fk_role_permission_permission FOREIGN KEY(permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台角色权限';
CREATE TABLE sys_audit_log (
 id BIGINT NOT NULL, operator_user_id BIGINT NULL, operator_type VARCHAR(16) NOT NULL, action VARCHAR(64) NOT NULL, resource_type VARCHAR(64) NOT NULL,
 resource_id VARCHAR(64) NULL, child_id BIGINT NULL, request_method VARCHAR(16) NULL, request_path VARCHAR(512) NULL, ip VARCHAR(64) NULL, result VARCHAR(16) NOT NULL, detail TEXT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), PRIMARY KEY(id), KEY idx_audit_operator_time(operator_user_id,created_at), KEY idx_audit_child_time(child_id,created_at), KEY idx_audit_resource(resource_type,resource_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统与儿童业务审计日志';

INSERT INTO sys_role(id,role_code,role_name,description) VALUES
(1001,'SUPER_ADMIN','超级管理员','平台全部管理权限'),(1002,'SYSTEM_ADMIN','系统管理员','用户和业务数据管理'),(1003,'OPERATOR','运营人员','平台只读与运营查看'),(1004,'AUDITOR','审计员','审计只读');
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES
(2001,'ADMIN_DASHBOARD','后台概览'),(2002,'USER_READ','查看用户'),(2003,'USER_WRITE','管理用户'),(2004,'CHILD_READ','查看儿童'),(2005,'MEMBER_READ','查看成员关系'),(2006,'RBAC_READ','查看系统权限'),(2007,'RBAC_WRITE','管理系统权限'),(2008,'AUDIT_READ','查看审计'),(2009,'SYSTEM_INFO_READ','查看系统信息');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES
(3001,1001,2001),(3002,1001,2002),(3003,1001,2003),(3004,1001,2004),(3005,1001,2005),(3006,1001,2006),(3007,1001,2007),(3008,1001,2008),(3009,1001,2009),
(3010,1002,2001),(3011,1002,2002),(3012,1002,2003),(3013,1002,2004),(3014,1002,2005),(3015,1002,2006),(3016,1002,2008),(3017,1002,2009),
(3018,1003,2001),(3019,1003,2002),(3020,1003,2004),(3021,1003,2005),(3022,1003,2009),(3023,1004,2008);

CREATE TABLE child_daily_record (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, record_date DATE NOT NULL,
 breakfast_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', lunch_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', dinner_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', morning_snack_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', afternoon_snack_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', milk_ml INT NULL, water_ml INT NULL, egg_count DECIMAL(4,1) NULL, fruit_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', vegetable_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED', sleep_minutes INT NULL, nap_minutes INT NULL, exercise_minutes INT NULL, outdoor_minutes INT NULL, screen_minutes INT NULL, appetite_level VARCHAR(16) NULL, energy_level VARCHAR(16) NULL, mood_level VARCHAR(16) NULL, stool_status VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED', stool_count INT NULL, has_symptom TINYINT(1) NOT NULL DEFAULT 0, symptom_note VARCHAR(1000) NULL, has_fever TINYINT(1) NOT NULL DEFAULT 0, temperature_celsius DECIMAL(4,1) NULL, remark VARCHAR(2000) NULL, record_status VARCHAR(16) NOT NULL DEFAULT 'DRAFT', milk_source_type VARCHAR(16) NULL, sleep_source_type VARCHAR(16) NULL, exercise_source_type VARCHAR(16) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, active_child_id BIGINT GENERATED ALWAYS AS (CASE WHEN deleted=0 THEN child_id ELSE NULL END) STORED, active_record_date DATE GENERATED ALWAYS AS (CASE WHEN deleted=0 THEN record_date ELSE NULL END) STORED, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_daily_record_active(active_child_id,active_record_date), KEY idx_daily_record_child_date(child_id,record_date,deleted), CONSTRAINT fk_daily_record_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT chk_daily_minutes CHECK((sleep_minutes IS NULL OR sleep_minutes BETWEEN 0 AND 1440) AND (nap_minutes IS NULL OR nap_minutes BETWEEN 0 AND 720) AND (exercise_minutes IS NULL OR exercise_minutes BETWEEN 0 AND 1440) AND (outdoor_minutes IS NULL OR outdoor_minutes BETWEEN 0 AND 1440) AND (screen_minutes IS NULL OR screen_minutes BETWEEN 0 AND 1440)), CONSTRAINT chk_daily_liquid CHECK((milk_ml IS NULL OR milk_ml BETWEEN 0 AND 5000) AND (water_ml IS NULL OR water_ml BETWEEN 0 AND 10000)), CONSTRAINT chk_daily_temperature CHECK(temperature_celsius IS NULL OR temperature_celsius BETWEEN 30.0 AND 45.0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童每日健康摘要';
CREATE TABLE child_daily_setting (id BIGINT NOT NULL,child_id BIGINT NOT NULL,daily_checkin_enabled TINYINT(1) NOT NULL DEFAULT 1,daily_checkin_remind_time TIME NOT NULL DEFAULT '20:00:00',missing_data_alert_enabled TINYINT(1) NOT NULL DEFAULT 1,timezone VARCHAR(64) NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,active_child_id BIGINT GENERATED ALWAYS AS (CASE WHEN deleted=0 THEN child_id ELSE NULL END) STORED,created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,PRIMARY KEY(id),UNIQUE KEY uk_daily_setting_active(active_child_id),CONSTRAINT fk_daily_setting_child FOREIGN KEY(child_id) REFERENCES child(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='每日记录提醒设置';
CREATE TABLE child_daily_task_template (id BIGINT NOT NULL,child_id BIGINT NOT NULL,task_type VARCHAR(24) NOT NULL,title VARCHAR(128) NOT NULL,description VARCHAR(500) NULL,target_value DECIMAL(10,2) NULL,target_unit VARCHAR(32) NULL,days_of_week VARCHAR(32) NOT NULL,start_date DATE NOT NULL,end_date DATE NULL,enabled TINYINT(1) NOT NULL DEFAULT 1,sort_order INT NOT NULL DEFAULT 0,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,PRIMARY KEY(id),KEY idx_task_template_child(child_id,enabled,deleted),CONSTRAINT fk_task_template_child FOREIGN KEY(child_id) REFERENCES child(id),CONSTRAINT chk_task_template_dates CHECK(end_date IS NULL OR end_date>=start_date)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童每日任务模板';
CREATE TABLE child_daily_task (id BIGINT NOT NULL,child_id BIGINT NOT NULL,template_id BIGINT NULL,task_date DATE NOT NULL,task_type VARCHAR(24) NOT NULL,title VARCHAR(128) NOT NULL,description VARCHAR(500) NULL,target_value DECIMAL(10,2) NULL,target_unit VARCHAR(32) NULL,completed_value DECIMAL(10,2) NULL,completed_at DATETIME(3) NULL,task_status VARCHAR(24) NOT NULL,source_type VARCHAR(32) NULL,source_id BIGINT NULL,dedup_key VARCHAR(191) NOT NULL,sort_order INT NOT NULL DEFAULT 0,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,PRIMARY KEY(id),UNIQUE KEY uk_daily_task_dedup(dedup_key),KEY idx_daily_task_child_date_status(child_id,task_date,task_status,deleted),KEY idx_daily_task_source(source_type,source_id),CONSTRAINT fk_daily_task_child FOREIGN KEY(child_id) REFERENCES child(id),CONSTRAINT fk_daily_task_template FOREIGN KEY(template_id) REFERENCES child_daily_task_template(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童每日任务';
CREATE TABLE child_timeline_event (id BIGINT NOT NULL,child_id BIGINT NOT NULL,event_date DATE NOT NULL,event_time TIME NOT NULL,event_at DATETIME(3) NOT NULL,event_type VARCHAR(24) NOT NULL,title VARCHAR(255) NOT NULL,summary VARCHAR(1000) NULL,source_type VARCHAR(32) NULL,source_id BIGINT NULL,actor_user_id BIGINT NULL,event_level VARCHAR(16) NOT NULL DEFAULT 'INFO',visibility VARCHAR(24) NOT NULL DEFAULT 'ALL_MEMBERS',dedup_key VARCHAR(191) NOT NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,PRIMARY KEY(id),UNIQUE KEY uk_timeline_dedup(dedup_key),KEY idx_timeline_child_at(child_id,event_at,deleted),KEY idx_timeline_child_type_at(child_id,event_type,event_at,deleted),KEY idx_timeline_source(source_type,source_id),CONSTRAINT fk_timeline_child FOREIGN KEY(child_id) REFERENCES child(id),CONSTRAINT fk_timeline_actor FOREIGN KEY(actor_user_id) REFERENCES sys_user(id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童统一成长时间轴展示快照';

INSERT INTO schema_version(version,description) VALUES
 ('V001','init base'),('V002','children'),('V003','course schedule'),('V004','pickup and alert'),
 ('V005','user and authentication'),('V006','child member'),('V007','child member invitation'),('V008','platform system rbac'),('V009','audit log'),
 ('V010','daily record and setting'),('V011','daily task framework'),('V012','child timeline');
SET FOREIGN_KEY_CHECKS=1;

CREATE TABLE child_growth_record (
 id BIGINT NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 child_id BIGINT NOT NULL,measurement_date DATE NOT NULL,height_cm DECIMAL(5,2) NOT NULL,weight_kg DECIMAL(5,2) NOT NULL,bmi DECIMAL(7,2) NOT NULL,
 head_circumference_cm DECIMAL(5,2),waist_circumference_cm DECIMAL(5,2),body_fat_percent DECIMAL(5,2),measurement_source VARCHAR(24) NOT NULL,measurement_note VARCHAR(1000),
 PRIMARY KEY(id),KEY idx_growth_child_date(child_id,measurement_date,deleted),KEY idx_growth_child_created(child_id,created_at),
 CONSTRAINT fk_growth_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_growth_height CHECK(height_cm BETWEEN 20 AND 250),CONSTRAINT chk_growth_weight CHECK(weight_kg BETWEEN 0.5 AND 300)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_growth_analysis (
 id BIGINT NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 growth_record_id BIGINT NOT NULL,child_id BIGINT NOT NULL,standard_code VARCHAR(16) NOT NULL,standard_version VARCHAR(64),source VARCHAR(255),age_months BIGINT NOT NULL,
 height_z_score DECIMAL(9,3),height_percentile DECIMAL(6,3),weight_z_score DECIMAL(9,3),weight_percentile DECIMAL(6,3),bmi_z_score DECIMAL(9,3),bmi_percentile DECIMAL(6,3),
 analysis_status VARCHAR(24) NOT NULL,calculated_at DATETIME(3) NOT NULL,note VARCHAR(1000),
 PRIMARY KEY(id),UNIQUE KEY uk_growth_analysis(growth_record_id,standard_code),KEY idx_growth_analysis_child(child_id,standard_code),
 CONSTRAINT fk_growth_analysis_record FOREIGN KEY(growth_record_id) REFERENCES child_growth_record(id),CONSTRAINT fk_growth_analysis_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO schema_version(version,description) VALUES('V013','growth records and analysis');

ALTER TABLE child_daily_record ADD evening_snack_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED';
ALTER TABLE child_daily_task_template ADD reminder_enabled TINYINT(1) NOT NULL DEFAULT 0,ADD reminder_time TIME NULL,ADD KEY idx_daily_template_scheduler(enabled,status,id);
ALTER TABLE child_daily_task ADD completed_by BIGINT NULL,ADD completion_mode VARCHAR(16) NULL,ADD UNIQUE KEY uk_daily_task_template_date(template_id,task_date);
ALTER TABLE child_daily_setting ADD daily_checkin_reminder_enabled TINYINT(1) NOT NULL DEFAULT 1,ADD task_auto_generate_enabled TINYINT(1) NOT NULL DEFAULT 1,ADD timezone_override VARCHAR(64) NULL,ADD KEY idx_daily_reminder_scheduler(daily_checkin_enabled,daily_checkin_reminder_enabled,missing_data_alert_enabled,status,id);
UPDATE child_daily_setting SET timezone_override=timezone WHERE timezone IS NOT NULL AND timezone<>'';
UPDATE child_daily_setting SET timezone=NULL;
INSERT INTO schema_version(version,description) VALUES('V014','daily evaluation collaboration and scheduler');

-- V015: preserve unknown observations; historical false values are not reinterpreted.
ALTER TABLE child_daily_record MODIFY has_symptom TINYINT(1) NULL DEFAULT NULL, MODIFY has_fever TINYINT(1) NULL DEFAULT NULL;
CREATE INDEX idx_daily_template_reminder ON child_daily_task_template(reminder_enabled,enabled,status,id);
INSERT INTO schema_version(version,description) VALUES('V015','Unknown observations and bounded task reminder scan');
-- Nutrition Core V1. All amounts are normalized decimals; NULL means unknown.
CREATE TABLE nutrient_definition (
    id BIGINT NOT NULL PRIMARY KEY,
    nutrient_code VARCHAR(64) NOT NULL,
    nutrient_name_cn VARCHAR(200) NULL,
    nutrient_name_en VARCHAR(200) NULL,
    category VARCHAR(64) NULL,
    default_unit VARCHAR(64) NULL,
    display_precision INT NULL,
    sort_order INT NULL,
    is_core TINYINT(1) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_nutrient_code(nutrient_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;


CREATE TABLE food_item (
    id BIGINT NOT NULL PRIMARY KEY,
    food_code VARCHAR(64) NOT NULL,
    name_cn VARCHAR(200) NULL,
    name_en VARCHAR(200) NULL,
    food_category VARCHAR(64) NULL,
    food_type VARCHAR(64) NULL,
    brand_name VARCHAR(200) NULL,
    barcode VARCHAR(64) NULL,
    description VARCHAR(1000) NULL,
    default_basis_type VARCHAR(64) NULL,
    default_basis_amount DECIMAL(20,6) NULL,
    edible_portion_percent DECIMAL(20,6) NULL,
    data_source VARCHAR(1000) NULL,
    data_source_version VARCHAR(64) NULL,
    version_label VARCHAR(200) NULL,
    verified TINYINT(1) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_food_code(food_code), KEY idx_food_name(name_cn), KEY idx_food_barcode(barcode), KEY idx_food_category(food_category,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE food_nutrient_value (
    id BIGINT NOT NULL PRIMARY KEY,
    food_id BIGINT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    amount DECIMAL(20,6) NULL,
    basis_type VARCHAR(64) NOT NULL,
    basis_amount DECIMAL(20,6) NULL,
    data_quality VARCHAR(64) NULL,
    data_source VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_food_nutrient_basis(food_id,nutrient_id,basis_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE food_serving (
    id BIGINT NOT NULL PRIMARY KEY,
    food_id BIGINT NOT NULL,
    serving_name VARCHAR(200) NULL,
    serving_unit VARCHAR(64) NULL,
    grams_equivalent DECIMAL(20,6) NULL,
    ml_equivalent DECIMAL(20,6) NULL,
    is_default TINYINT(1) NULL,
    data_quality VARCHAR(64) NULL,
    sort_order INT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_serving_food(food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE food_preparation_rule (
    id BIGINT NOT NULL PRIMARY KEY,
    food_id BIGINT NOT NULL,
    powder_grams DECIMAL(20,6) NULL,
    water_ml DECIMAL(20,6) NULL,
    prepared_volume_ml DECIMAL(20,6) NULL,
    rule_description VARCHAR(1000) NULL,
    is_default TINYINT(1) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_preparation_food(food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_record (
    id BIGINT NOT NULL PRIMARY KEY,
    child_id BIGINT NOT NULL,
    meal_date DATE NOT NULL,
    meal_time TIME NULL,
    meal_type VARCHAR(64) NULL,
    title VARCHAR(64) NULL,
    remark VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_meal_child_date(child_id,meal_date,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_item (
    id BIGINT NOT NULL PRIMARY KEY,
    meal_id BIGINT NOT NULL,
    child_id BIGINT NOT NULL,
    food_id BIGINT NOT NULL,
    input_amount DECIMAL(20,6) NULL,
    input_unit VARCHAR(64) NULL,
    serving_id BIGINT NULL,
    preparation_rule_id BIGINT NULL,
    calculated_grams DECIMAL(20,6) NULL,
    calculated_ml DECIMAL(20,6) NULL,
    quantity_quality VARCHAR(64) NULL,
    food_name VARCHAR(200) NULL,
    food_type VARCHAR(64) NULL,
    food_category VARCHAR(64) NULL,
    version_label VARCHAR(200) NULL,
    data_source VARCHAR(1000) NULL,
    remark VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_item_meal(meal_id,deleted), KEY idx_item_child_food(child_id,food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_item_nutrient (
    id BIGINT NOT NULL PRIMARY KEY,
    meal_item_id BIGINT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    amount DECIMAL(20,6) NULL,
    source_food_nutrient_id BIGINT NULL,
    data_quality VARCHAR(64) NULL,
    calculation_version VARCHAR(64) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_meal_item_nutrient(meal_item_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE supplement_product (
    id BIGINT NOT NULL PRIMARY KEY,
    brand_name VARCHAR(200) NULL,
    product_name VARCHAR(200) NULL,
    product_type VARCHAR(64) NULL,
    barcode VARCHAR(64) NULL,
    serving_description VARCHAR(1000) NULL,
    version_label VARCHAR(200) NULL,
    data_source VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_supplement_name(product_name), KEY idx_supplement_barcode(barcode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE supplement_nutrient_value (
    id BIGINT NOT NULL PRIMARY KEY,
    supplement_product_id BIGINT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    amount_per_serving DECIMAL(20,6) NULL,
    unit VARCHAR(64) NULL,
    label_value DECIMAL(20,6) NULL,
    label_unit VARCHAR(200) NULL,
    data_quality VARCHAR(64) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_supplement_nutrient(supplement_product_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_supplement_intake (
    id BIGINT NOT NULL PRIMARY KEY,
    child_id BIGINT NOT NULL,
    supplement_product_id BIGINT NOT NULL,
    intake_date DATE NOT NULL,
    intake_time TIME NULL,
    serving_amount DECIMAL(20,6) NULL,
    product_name VARCHAR(200) NULL,
    version_label VARCHAR(200) NULL,
    data_source VARCHAR(1000) NULL,
    remark VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_intake_child_date(child_id,intake_date,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_supplement_intake_nutrient (
    id BIGINT NOT NULL PRIMARY KEY,
    intake_id BIGINT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    amount DECIMAL(20,6) NULL,
    source_supplement_nutrient_id BIGINT NULL,
    data_quality VARCHAR(64) NULL,
    calculation_version VARCHAR(64) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_intake_nutrient(intake_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE nutrition_reference_standard (
    id BIGINT NOT NULL PRIMARY KEY,
    standard_code VARCHAR(64) NOT NULL,
    standard_name VARCHAR(200) NULL,
    version VARCHAR(64) NULL,
    source_name VARCHAR(200) NULL,
    source_url VARCHAR(1000) NULL,
    effective_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_standard_code(standard_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE nutrition_dri_reference (
    id BIGINT NOT NULL PRIMARY KEY,
    standard_id BIGINT NOT NULL,
    gender VARCHAR(64) NOT NULL,
    age_min_months INT NOT NULL,
    age_max_months INT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    reference_type VARCHAR(64) NOT NULL,
    reference_value DECIMAL(20,6) NULL,
    unit VARCHAR(64) NULL,
    notes VARCHAR(1000) NULL,
    source_url VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dri(standard_id,gender,age_min_months,age_max_months,nutrient_id,reference_type), KEY idx_dri_age(standard_id,gender,age_min_months,age_max_months)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_nutrition_target (
    id BIGINT NOT NULL PRIMARY KEY,
    child_id BIGINT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    target_type VARCHAR(64) NULL,
    target_value DECIMAL(20,6) NULL,
    valid_from DATE NULL,
    valid_to DATE NULL,
    reason VARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    KEY idx_target_child(child_id,nutrient_id,valid_from,valid_to)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_nutrition_daily (
    id BIGINT NOT NULL PRIMARY KEY,
    child_id BIGINT NOT NULL,
    summary_date DATE NOT NULL,
    energy_kcal DECIMAL(20,6) NULL,
    calculation_status VARCHAR(64) NULL,
    calculation_version VARCHAR(64) NULL,
    food_item_count INT NULL,
    meal_count INT NULL,
    supplement_count INT NULL,
    recording_complete TINYINT(1) NULL,
    milk_managed TINYINT(1) NULL,
    milk_ml DECIMAL(20,6) NULL,
    calculated_at DATETIME(6) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_nutrition_day(child_id,summary_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_nutrition_daily_value (
    id BIGINT NOT NULL PRIMARY KEY,
    nutrition_daily_id BIGINT NOT NULL,
    nutrient_id BIGINT NOT NULL,
    food_amount DECIMAL(20,6) NULL,
    milk_amount DECIMAL(20,6) NULL,
    supplement_amount DECIMAL(20,6) NULL,
    total_amount DECIMAL(20,6) NULL,
    coverage_percent DECIMAL(20,6) NULL,
    target_amount DECIMAL(20,6) NULL,
    upper_limit DECIMAL(20,6) NULL,
    completion_percent DECIMAL(20,6) NULL,
    reference_type VARCHAR(64) NULL,
    custom_target TINYINT(1) NULL,
    known_item_count INT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    created_by BIGINT NOT NULL DEFAULT 0,
    updated_by BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_day_nutrient(nutrition_daily_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE child_daily_task_template ADD source_type VARCHAR(32) NULL, ADD source_id BIGINT NULL, ADD KEY idx_template_source(source_type,source_id);

INSERT INTO nutrient_definition(id,nutrient_code,nutrient_name_cn,nutrient_name_en,category,default_unit,display_precision,sort_order,is_core,status,deleted,created_by,updated_by) VALUES
(1600000000000000001,'ENERGY_KCAL','能量','Energy','MACRO','KCAL',0,1,1,'ACTIVE',0,0,0),
(1600000000000000002,'PROTEIN_G','蛋白质','Protein','MACRO','G',1,2,1,'ACTIVE',0,0,0),
(1600000000000000003,'FAT_G','脂肪','Fat','MACRO','G',1,3,1,'ACTIVE',0,0,0),
(1600000000000000004,'CARBOHYDRATE_G','碳水化合物','Carbohydrate','MACRO','G',1,4,1,'ACTIVE',0,0,0),
(1600000000000000005,'DIETARY_FIBER_G','膳食纤维','Dietary Fiber','MACRO','G',1,5,1,'ACTIVE',0,0,0),
(1600000000000000006,'TOTAL_SUGAR_G','总糖','Total Sugar','MACRO','G',1,6,1,'ACTIVE',0,0,0),
(1600000000000000007,'ADDED_SUGAR_G','添加糖','Added Sugar','MACRO','G',1,7,1,'ACTIVE',0,0,0),
(1600000000000000008,'CALCIUM_MG','钙','Calcium','MINERAL','MG',1,8,1,'ACTIVE',0,0,0),
(1600000000000000009,'IRON_MG','铁','Iron','MINERAL','MG',1,9,1,'ACTIVE',0,0,0),
(1600000000000000010,'ZINC_MG','锌','Zinc','MINERAL','MG',1,10,1,'ACTIVE',0,0,0),
(1600000000000000011,'IODINE_UG','碘','Iodine','MINERAL','UG',1,11,1,'ACTIVE',0,0,0),
(1600000000000000012,'MAGNESIUM_MG','镁','Magnesium','MINERAL','MG',1,12,1,'ACTIVE',0,0,0),
(1600000000000000013,'PHOSPHORUS_MG','磷','Phosphorus','MINERAL','MG',1,13,1,'ACTIVE',0,0,0),
(1600000000000000014,'POTASSIUM_MG','钾','Potassium','MINERAL','MG',1,14,1,'ACTIVE',0,0,0),
(1600000000000000015,'SODIUM_MG','钠','Sodium','MINERAL','MG',1,15,1,'ACTIVE',0,0,0),
(1600000000000000016,'SELENIUM_UG','硒','Selenium','MINERAL','UG',1,16,1,'ACTIVE',0,0,0),
(1600000000000000017,'VITAMIN_A_UG_RAE','维生素A','Vitamin A','VITAMIN','UG',1,17,1,'ACTIVE',0,0,0),
(1600000000000000018,'VITAMIN_D_UG','维生素D','Vitamin D','VITAMIN','UG',1,18,1,'ACTIVE',0,0,0),
(1600000000000000019,'VITAMIN_E_MG','维生素E','Vitamin E','VITAMIN','MG',1,19,1,'ACTIVE',0,0,0),
(1600000000000000020,'VITAMIN_K_UG','维生素K','Vitamin K','VITAMIN','UG',1,20,1,'ACTIVE',0,0,0),
(1600000000000000021,'VITAMIN_B1_MG','维生素B1','Thiamin','VITAMIN','MG',1,21,1,'ACTIVE',0,0,0),
(1600000000000000022,'VITAMIN_B2_MG','维生素B2','Riboflavin','VITAMIN','MG',1,22,1,'ACTIVE',0,0,0),
(1600000000000000023,'VITAMIN_B6_MG','维生素B6','Vitamin B6','VITAMIN','MG',1,23,1,'ACTIVE',0,0,0),
(1600000000000000024,'VITAMIN_B12_UG','维生素B12','Vitamin B12','VITAMIN','UG',1,24,1,'ACTIVE',0,0,0),
(1600000000000000025,'FOLATE_UG','叶酸','Folate DFE','VITAMIN','UG',1,25,1,'ACTIVE',0,0,0),
(1600000000000000026,'VITAMIN_C_MG','维生素C','Vitamin C','VITAMIN','MG',1,26,1,'ACTIVE',0,0,0),
(1600000000000000027,'DHA_MG','DHA','DHA','FATTY_ACID','MG',1,27,1,'ACTIVE',0,0,0),
(1600000000000000028,'EPA_MG','EPA','EPA','FATTY_ACID','MG',1,28,1,'ACTIVE',0,0,0);

INSERT INTO nutrition_reference_standard(id,standard_code,standard_name,version,source_name,source_url,effective_date,status,deleted,created_by,updated_by) VALUES (1600000000000000100,'CHINA_DRI_2023','中国居民膳食营养素参考摄入量','2023','中国营养学会','https://www.cnsoc.org/drpostand/','2023-09-01','ACTIVE',0,0,0);

INSERT INTO nutrition_dri_reference(id,standard_id,gender,age_min_months,age_max_months,nutrient_id,reference_type,reference_value,unit,notes,source_url,status,deleted,created_by,updated_by) VALUES
(1600000000000001000,1600000000000000100,'BOTH',12,48,1600000000000000008,'RNI',500,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001001,1600000000000000100,'BOTH',12,48,1600000000000000008,'UL',1500,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001002,1600000000000000100,'BOTH',12,48,1600000000000000018,'RNI',10,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001003,1600000000000000100,'BOTH',12,48,1600000000000000018,'UL',20,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001004,1600000000000000100,'BOTH',12,48,1600000000000000009,'RNI',10,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001005,1600000000000000100,'BOTH',12,48,1600000000000000009,'UL',25,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001006,1600000000000000100,'BOTH',12,48,1600000000000000010,'RNI',4,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001007,1600000000000000100,'BOTH',12,48,1600000000000000010,'UL',9,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001008,1600000000000000100,'BOTH',12,48,1600000000000000011,'RNI',90,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001009,1600000000000000100,'BOTH',12,48,1600000000000000012,'RNI',140,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001010,1600000000000000100,'BOTH',12,48,1600000000000000013,'RNI',300,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001011,1600000000000000100,'BOTH',12,48,1600000000000000016,'RNI',25,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001012,1600000000000000100,'BOTH',12,48,1600000000000000016,'UL',80,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001013,1600000000000000100,'BOTH',12,48,1600000000000000026,'RNI',40,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001014,1600000000000000100,'BOTH',12,48,1600000000000000026,'UL',400,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001015,1600000000000000100,'BOTH',12,48,1600000000000000024,'RNI',1,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001016,1600000000000000100,'BOTH',12,48,1600000000000000025,'RNI',160,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001017,1600000000000000100,'MALE',12,48,1600000000000000017,'RNI',340,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001018,1600000000000000100,'FEMALE',12,48,1600000000000000017,'RNI',330,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001019,1600000000000000100,'BOTH',48,84,1600000000000000008,'RNI',600,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001020,1600000000000000100,'BOTH',48,84,1600000000000000008,'UL',2000,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001021,1600000000000000100,'BOTH',48,84,1600000000000000018,'RNI',10,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001022,1600000000000000100,'BOTH',48,84,1600000000000000018,'UL',30,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001023,1600000000000000100,'BOTH',48,84,1600000000000000009,'RNI',10,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001024,1600000000000000100,'BOTH',48,84,1600000000000000009,'UL',30,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001025,1600000000000000100,'BOTH',48,84,1600000000000000010,'RNI',5.5,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001026,1600000000000000100,'BOTH',48,84,1600000000000000010,'UL',13,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001027,1600000000000000100,'BOTH',48,84,1600000000000000011,'RNI',90,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001028,1600000000000000100,'BOTH',48,84,1600000000000000011,'UL',200,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001029,1600000000000000100,'BOTH',48,84,1600000000000000012,'RNI',160,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001030,1600000000000000100,'BOTH',48,84,1600000000000000013,'RNI',350,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001031,1600000000000000100,'BOTH',48,84,1600000000000000015,'AI',800,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001032,1600000000000000100,'BOTH',48,84,1600000000000000016,'RNI',30,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001033,1600000000000000100,'BOTH',48,84,1600000000000000016,'UL',120,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001034,1600000000000000100,'BOTH',48,84,1600000000000000026,'RNI',50,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001035,1600000000000000100,'BOTH',48,84,1600000000000000026,'UL',600,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001036,1600000000000000100,'BOTH',48,84,1600000000000000024,'RNI',1.2,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001037,1600000000000000100,'BOTH',48,84,1600000000000000025,'RNI',190,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001038,1600000000000000100,'MALE',48,84,1600000000000000017,'RNI',390,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001039,1600000000000000100,'FEMALE',48,84,1600000000000000017,'RNI',380,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001040,1600000000000000100,'BOTH',84,108,1600000000000000002,'RNI',40,'G','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001041,1600000000000000100,'BOTH',84,108,1600000000000000008,'RNI',800,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001042,1600000000000000100,'BOTH',84,108,1600000000000000008,'UL',2000,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001043,1600000000000000100,'BOTH',84,108,1600000000000000018,'RNI',10,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001044,1600000000000000100,'BOTH',84,108,1600000000000000018,'UL',45,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001045,1600000000000000100,'BOTH',84,108,1600000000000000009,'RNI',12,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001046,1600000000000000100,'BOTH',84,108,1600000000000000009,'UL',35,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001047,1600000000000000100,'BOTH',84,108,1600000000000000010,'RNI',7,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001048,1600000000000000100,'BOTH',84,108,1600000000000000010,'UL',21,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001049,1600000000000000100,'BOTH',84,108,1600000000000000011,'RNI',90,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001050,1600000000000000100,'BOTH',84,108,1600000000000000011,'UL',250,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001051,1600000000000000100,'BOTH',84,108,1600000000000000012,'RNI',200,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001052,1600000000000000100,'BOTH',84,108,1600000000000000013,'RNI',440,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001053,1600000000000000100,'BOTH',84,108,1600000000000000015,'AI',900,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001054,1600000000000000100,'BOTH',84,108,1600000000000000016,'RNI',40,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001055,1600000000000000100,'BOTH',84,108,1600000000000000016,'UL',150,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001056,1600000000000000100,'BOTH',84,108,1600000000000000026,'RNI',60,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001057,1600000000000000100,'BOTH',84,108,1600000000000000026,'UL',800,'MG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001058,1600000000000000100,'BOTH',84,108,1600000000000000024,'RNI',1.4,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001059,1600000000000000100,'BOTH',84,108,1600000000000000025,'RNI',240,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001060,1600000000000000100,'MALE',84,108,1600000000000000017,'RNI',430,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001061,1600000000000000100,'FEMALE',84,108,1600000000000000017,'RNI',390,'UG','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001062,1600000000000000100,'MALE',12,24,1600000000000000001,'ENERGY_REFERENCE',901.03,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001063,1600000000000000100,'FEMALE',12,24,1600000000000000001,'ENERGY_REFERENCE',800.65,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001064,1600000000000000100,'MALE',24,36,1600000000000000001,'ENERGY_REFERENCE',1099.4,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001065,1600000000000000100,'FEMALE',24,36,1600000000000000001,'ENERGY_REFERENCE',999.02,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001066,1600000000000000100,'MALE',36,48,1600000000000000001,'ENERGY_REFERENCE',1249.97,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001067,1600000000000000100,'FEMALE',36,48,1600000000000000001,'ENERGY_REFERENCE',1149.59,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001068,1600000000000000100,'MALE',48,60,1600000000000000001,'ENERGY_REFERENCE',1300.16,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001069,1600000000000000100,'FEMALE',48,60,1600000000000000001,'ENERGY_REFERENCE',1249.97,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001070,1600000000000000100,'MALE',60,72,1600000000000000001,'ENERGY_REFERENCE',1400.54,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001071,1600000000000000100,'FEMALE',60,72,1600000000000000001,'ENERGY_REFERENCE',1300.16,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001072,1600000000000000100,'MALE',72,84,1600000000000000001,'ENERGY_REFERENCE',1598.91,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001073,1600000000000000100,'FEMALE',72,84,1600000000000000001,'ENERGY_REFERENCE',1450.73,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001074,1600000000000000100,'MALE',84,96,1600000000000000001,'ENERGY_REFERENCE',1699.29,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001075,1600000000000000100,'FEMALE',84,96,1600000000000000001,'ENERGY_REFERENCE',1551.11,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001076,1600000000000000100,'MALE',96,108,1600000000000000001,'ENERGY_REFERENCE',1849.86,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001077,1600000000000000100,'FEMALE',96,108,1600000000000000001,'ENERGY_REFERENCE',1699.29,'KCAL','按公开表 MJ/d × 239 kcal/MJ 换算','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001078,1600000000000000100,'BOTH',12,36,1600000000000000002,'RNI',25,'G','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001079,1600000000000000100,'BOTH',36,48,1600000000000000002,'RNI',30,'G','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001080,1600000000000000100,'BOTH',48,72,1600000000000000002,'RNI',30,'G','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0),
(1600000000000001081,1600000000000000100,'BOTH',72,84,1600000000000000002,'RNI',35,'G','中国营养学会公开年龄分组表逐项核验','https://www.cnsoc.org/drpostand/','ACTIVE',0,0,0);

INSERT INTO schema_version(version,description) VALUES('V016','Nutrition Core V1');
-- Allergy & Meal Planning Core V1
CREATE TABLE allergen_definition (
 id BIGINT NOT NULL PRIMARY KEY,
 allergen_code VARCHAR(64) NOT NULL,
 name_cn VARCHAR(500) NULL,
 name_en VARCHAR(500) NULL,
 category VARCHAR(64) NULL,
 description TEXT NULL,
 sort_order INT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_allergen_code(allergen_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE food_allergen_mapping (
 id BIGINT NOT NULL PRIMARY KEY,
 food_id BIGINT NOT NULL,
 allergen_id BIGINT NOT NULL,
 relation_type VARCHAR(64) NOT NULL,
 data_source VARCHAR(64) NULL,
 data_quality VARCHAR(64) NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_food_allergen(food_id,allergen_id), KEY idx_food_allergen(allergen_id,relation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_allergy (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 allergen_id BIGINT NOT NULL,
 allergy_status VARCHAR(64) NOT NULL,
 severity_level VARCHAR(64) NOT NULL,
 diagnosis_source VARCHAR(64) NOT NULL,
 diagnosed_at DATE NULL,
 avoidance_level VARCHAR(64) NOT NULL,
 medical_note TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_child_allergen(child_id,allergen_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_allergy_reaction (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 event_at DATETIME(6) NULL,
 food_id BIGINT NULL,
 meal_id BIGINT NULL,
 allergen_id BIGINT NULL,
 suspected_food_text VARCHAR(64) NULL,
 symptom_summary VARCHAR(500) NULL,
 severity_level VARCHAR(64) NOT NULL,
 treatment_note TEXT NULL,
 medical_visit_required TINYINT(1) NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_reaction_child_time(child_id,event_at,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_food_preference (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 food_id BIGINT NULL,
 food_category VARCHAR(64) NULL,
 preference_type VARCHAR(64) NULL,
 preference_level INT NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_preference_child_food(child_id,food_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recipe (
 id BIGINT NOT NULL PRIMARY KEY,
 recipe_code VARCHAR(64) NULL,
 name_cn VARCHAR(500) NULL,
 name_en VARCHAR(500) NULL,
 recipe_type VARCHAR(64) NULL,
 description TEXT NULL,
 instructions TEXT NULL,
 prep_minutes INT NULL,
 cook_minutes INT NULL,
 difficulty VARCHAR(64) NULL,
 serving_count DECIMAL(20,6) NULL,
 source_type VARCHAR(64) NULL,
 source_reference TEXT NULL,
 owner_user_id BIGINT NULL,
 visibility VARCHAR(64) NULL,
 verified TINYINT(1) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_recipe_code(recipe_code), KEY idx_recipe_type(recipe_type,status,verified)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recipe_ingredient (
 id BIGINT NOT NULL PRIMARY KEY,
 recipe_id BIGINT NOT NULL,
 food_id BIGINT NOT NULL,
 amount DECIMAL(20,6) NULL,
 unit VARCHAR(64) NULL,
 serving_id BIGINT NULL,
 grams_equivalent DECIMAL(20,6) NULL,
 ml_equivalent DECIMAL(20,6) NULL,
 is_optional TINYINT(1) NULL,
 sort_order INT NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_recipe_ingredient(recipe_id,food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recipe_nutrition_value (
 id BIGINT NOT NULL PRIMARY KEY,
 recipe_id BIGINT NOT NULL,
 nutrient_id BIGINT NOT NULL,
 amount_per_serving DECIMAL(20,6) NULL,
 coverage_percent DECIMAL(20,6) NULL,
 calculation_version VARCHAR(64) NULL,
 calculated_at DATETIME(6) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_recipe_nutrient(recipe_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_setting (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 enabled TINYINT(1) NULL,
 default_plan_days INT NULL,
 target_strategy VARCHAR(64) NULL,
 allergen_policy VARCHAR(64) NULL,
 max_recipe_repeat_per_week INT NULL,
 max_food_repeat_per_day INT NULL,
 prefer_recent_deficit_compensation TINYINT(1) NULL,
 prefer_favorite_food TINYINT(1) NULL,
 avoid_disliked_food TINYINT(1) NULL,
 max_prep_minutes INT NULL,
 max_cook_minutes INT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_plan_setting_child(child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan (
 id BIGINT NOT NULL PRIMARY KEY,
 child_id BIGINT NOT NULL,
 plan_type VARCHAR(64) NOT NULL,
 start_date DATE NOT NULL,
 end_date DATE NOT NULL,
 plan_status VARCHAR(64) NOT NULL,
 generation_type VARCHAR(64) NOT NULL,
 nutrition_standard_code VARCHAR(64) NULL,
 based_on_start_date DATE NULL,
 based_on_end_date DATE NULL,
 version INT NULL,
 generation_explanation TEXT NULL,
 validation_warnings TEXT NULL,
 remark TEXT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_plan_child_dates(child_id,start_date,end_date,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_day (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_id BIGINT NOT NULL,
 plan_date DATE NOT NULL,
 target_energy_kcal DECIMAL(20,6) NULL,
 nutrition_score DECIMAL(20,6) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_plan_day(meal_plan_id,plan_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_meal (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_day_id BIGINT NOT NULL,
 meal_type VARCHAR(64) NOT NULL,
 planned_time TIME NULL,
 sort_order INT NULL,
 remark TEXT NULL,
 actual_meal_id BIGINT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_plan_meal_day(meal_plan_day_id,sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_item (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_meal_id BIGINT NOT NULL,
 recipe_id BIGINT NULL,
 food_id BIGINT NULL,
 planned_serving_amount DECIMAL(20,6) NULL,
 planned_grams DECIMAL(20,6) NULL,
 planned_ml DECIMAL(20,6) NULL,
 item_source VARCHAR(64) NULL,
 locked TINYINT(1) NULL,
 sort_order INT NULL,
 remark TEXT NULL,
 food_name VARCHAR(500) NULL,
 recipe_name VARCHAR(500) NULL,
 source_version VARCHAR(64) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_plan_item_meal(meal_plan_meal_id,sort_order), KEY idx_plan_item_food(food_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_meal_plan_nutrition (
 id BIGINT NOT NULL PRIMARY KEY,
 meal_plan_day_id BIGINT NOT NULL,
 nutrient_id BIGINT NOT NULL,
 planned_amount DECIMAL(20,6) NULL,
 target_amount DECIMAL(20,6) NULL,
 completion_percent DECIMAL(20,6) NULL,
 coverage_percent DECIMAL(20,6) NULL,
 reference_type VARCHAR(64) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),created_by BIGINT NOT NULL DEFAULT 0,updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_plan_day_nutrient(meal_plan_day_id,nutrient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO allergen_definition(id,allergen_code,name_cn,name_en,category,description,sort_order,status,deleted,created_by,updated_by) VALUES
(1700000000000000001,'MILK','牛奶','MILK','COMMON','标准化过敏原定义',1,'ACTIVE',0,0,0),
(1700000000000000002,'EGG','蛋','EGG','COMMON','标准化过敏原定义',2,'ACTIVE',0,0,0),
(1700000000000000003,'PEANUT','花生','PEANUT','COMMON','标准化过敏原定义',3,'ACTIVE',0,0,0),
(1700000000000000004,'TREE_NUT','树坚果','TREE_NUT','COMMON','标准化过敏原定义',4,'ACTIVE',0,0,0),
(1700000000000000005,'SOY','大豆','SOY','COMMON','标准化过敏原定义',5,'ACTIVE',0,0,0),
(1700000000000000006,'WHEAT','小麦','WHEAT','COMMON','标准化过敏原定义',6,'ACTIVE',0,0,0),
(1700000000000000007,'FISH','鱼','FISH','COMMON','标准化过敏原定义',7,'ACTIVE',0,0,0),
(1700000000000000008,'SHELLFISH','甲壳类/贝类','SHELLFISH','COMMON','标准化过敏原定义',8,'ACTIVE',0,0,0),
(1700000000000000009,'SESAME','芝麻','SESAME','COMMON','标准化过敏原定义',9,'ACTIVE',0,0,0),
(1700000000000000010,'OTHER','其他','OTHER','COMMON','标准化过敏原定义',10,'ACTIVE',0,0,0);
INSERT INTO schema_version(version,description) VALUES('V017','Allergy and Meal Planning Core V1');
