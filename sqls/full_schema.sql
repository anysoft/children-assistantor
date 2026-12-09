SET NAMES utf8mb4;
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
 breakfast BOOLEAN NOT NULL DEFAULT FALSE,
 main_meal BOOLEAN NOT NULL DEFAULT FALSE,
 school BOOLEAN NOT NULL DEFAULT FALSE,
 home BOOLEAN NOT NULL DEFAULT FALSE,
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
-- Sleep Core V1. Session local timestamps retain their timezone snapshot; UTC bounds support overlap checks.
CREATE TABLE child_sleep_session (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, sleep_type VARCHAR(24) NOT NULL,
 sleep_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL,
 bed_time DATETIME(3) NULL, sleep_attempt_at DATETIME(3) NULL,
 sleep_onset_at DATETIME(3) NOT NULL, wake_up_at DATETIME(3) NOT NULL, out_of_bed_at DATETIME(3) NULL,
 onset_utc DATETIME(3) NOT NULL, wake_utc DATETIME(3) NOT NULL,
 calculated_sleep_minutes INT NOT NULL, time_in_bed_minutes INT NULL, sleep_latency_minutes INT NULL,
 awake_minutes INT NOT NULL DEFAULT 0, sleep_efficiency_percent DECIMAL(6,2) NULL, awakening_count INT NOT NULL DEFAULT 0,
 sleep_quality VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED', fall_asleep_difficulty VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED',
 wake_mood VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED', nightmare VARCHAR(16) NOT NULL DEFAULT 'NOT_RECORDED', snoring VARCHAR(16) NOT NULL DEFAULT 'NOT_RECORDED',
 remark VARCHAR(2000) NULL, data_source VARCHAR(32) NOT NULL DEFAULT 'PARENT_REPORTED', external_source_id VARCHAR(191) NULL,
 data_quality VARCHAR(24) NOT NULL DEFAULT 'USER_REPORTED',
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_sleep_child_date(child_id,sleep_date,deleted), KEY idx_sleep_child_onset(child_id,sleep_onset_at),
 KEY idx_sleep_child_type_date(child_id,sleep_type,sleep_date), KEY idx_sleep_overlap(child_id,onset_utc,wake_utc,deleted),
 UNIQUE KEY uk_sleep_external(child_id,data_source,external_source_id),
 CONSTRAINT fk_sleep_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_sleep_bounds CHECK(onset_utc<wake_utc AND calculated_sleep_minutes>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_sleep_awakening (
 id BIGINT NOT NULL PRIMARY KEY, sleep_session_id BIGINT NOT NULL, child_id BIGINT NOT NULL,
 awakened_at DATETIME(3) NULL, back_to_sleep_at DATETIME(3) NULL, duration_minutes INT NOT NULL,
 data_quality VARCHAR(24) NOT NULL, reason VARCHAR(255) NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_awakening_session(sleep_session_id,deleted),
 CONSTRAINT fk_awakening_session FOREIGN KEY(sleep_session_id) REFERENCES child_sleep_session(id),
 CONSTRAINT fk_awakening_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_awakening_duration CHECK(duration_minutes>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_sleep_daily (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, summary_date DATE NOT NULL,
 night_sleep_minutes INT NOT NULL, nap_minutes INT NOT NULL, other_sleep_minutes INT NOT NULL, total_sleep_minutes INT NOT NULL,
 night_session_count INT NOT NULL, nap_session_count INT NOT NULL, other_session_count INT NOT NULL,
 awakening_count INT NOT NULL, awake_minutes INT NOT NULL, snoring_count INT NOT NULL,
 bed_time TIME NULL, sleep_onset_time TIME NULL, wake_up_time TIME NULL,
 sleep_latency_minutes DECIMAL(8,2) NULL, sleep_efficiency_percent DECIMAL(6,2) NULL,
 calculation_status VARCHAR(24) NOT NULL, calculation_version VARCHAR(32) NOT NULL, calculated_at DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_sleep_daily(child_id,summary_date), CONSTRAINT fk_sleep_daily_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE sleep_reference_standard (
 id BIGINT NOT NULL PRIMARY KEY, standard_code VARCHAR(32) NOT NULL, standard_version VARCHAR(64) NOT NULL,
 name VARCHAR(255) NOT NULL, source VARCHAR(1000) NOT NULL, retrieved_at DATE NOT NULL, note VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_sleep_standard(standard_code,standard_version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE sleep_duration_reference (
 id BIGINT NOT NULL PRIMARY KEY, standard_id BIGINT NOT NULL,
 min_age_months INT NOT NULL, max_age_months_exclusive INT NOT NULL,
 min_recommended_minutes INT NOT NULL, max_recommended_minutes INT NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_sleep_age(standard_id,min_age_months,max_age_months_exclusive),
 CONSTRAINT fk_sleep_ref_standard FOREIGN KEY(standard_id) REFERENCES sleep_reference_standard(id),
 CONSTRAINT chk_sleep_ref CHECK(min_age_months<max_age_months_exclusive AND min_recommended_minutes<=max_recommended_minutes)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO sleep_reference_standard(id,standard_code,standard_version,name,source,retrieved_at,note)
VALUES(71001,'AASM','2016','AASM Recommended Amount of Sleep for Pediatric Populations',
'https://aasm.org/resources/pdf/pediatricsleepdurationconsensus.pdf','2026-09-08',
'J Clin Sleep Med 2016;12(6):785-786. DOI 10.5664/jcsm.5866. Total sleep per 24 hours including naps. Age bands use completed months, upper bound exclusive; under 4 months unsupported.');
INSERT INTO sleep_duration_reference(id,standard_id,min_age_months,max_age_months_exclusive,min_recommended_minutes,max_recommended_minutes) VALUES
(71101,71001,4,12,720,960),(71102,71001,12,36,660,840),(71103,71001,36,72,600,780),
(71104,71001,72,156,540,720),(71105,71001,156,228,480,600);

CREATE TABLE child_sleep_target (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, target_sleep_minutes INT NULL,
 target_bed_time TIME NULL, target_sleep_onset_time TIME NULL, target_wake_time TIME NULL,
 valid_from DATE NOT NULL, valid_to DATE NULL, source_type VARCHAR(32) NOT NULL DEFAULT 'PARENT_DEFINED',
 remark VARCHAR(1000) NULL, reminder_enabled TINYINT(1) NOT NULL DEFAULT 0, remind_before_minutes INT NOT NULL DEFAULT 20,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_sleep_target_dates(child_id,valid_from,valid_to,deleted), KEY idx_sleep_target_reminder(reminder_enabled,status,id),
 CONSTRAINT fk_sleep_target_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_sleep_target_dates CHECK(valid_to IS NULL OR valid_to>=valid_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Preserve historical night-only values rather than silently reinterpreting them.
ALTER TABLE child_daily_record ADD sleep_minutes_basis VARCHAR(24) NOT NULL DEFAULT 'LEGACY_NIGHT';
INSERT INTO schema_version(version,description) VALUES('V019','Sleep Core V1 sessions awakenings references targets and daily integration');

-- Activity Core V1: exact UTC intervals and explicitly estimated durations.
CREATE TABLE activity_type_definition (
 id BIGINT NOT NULL PRIMARY KEY, activity_code VARCHAR(64) NOT NULL, name_cn VARCHAR(100) NOT NULL, name_en VARCHAR(100) NULL,
 category VARCHAR(32) NOT NULL, default_intensity VARCHAR(24) NOT NULL DEFAULT 'UNKNOWN',
 is_exercise_default TINYINT(1) NOT NULL DEFAULT 0, is_outdoor_default TINYINT(1) NOT NULL DEFAULT 0,
 is_mvpa_default TINYINT(1) NOT NULL DEFAULT 0, is_bone_strengthening_default TINYINT(1) NOT NULL DEFAULT 0,
 description VARCHAR(1000) NULL, icon VARCHAR(100) NULL, sort_order INT NOT NULL DEFAULT 0,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_activity_type_code(activity_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_activity_session (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, activity_type_id BIGINT NOT NULL,
 activity_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL,
 started_at DATETIME(3) NULL, ended_at DATETIME(3) NULL, start_utc DATETIME(3) NULL, end_utc DATETIME(3) NULL,
 duration_minutes INT NOT NULL, intensity_level VARCHAR(24) NOT NULL,
 is_exercise TINYINT(1) NOT NULL, is_outdoor TINYINT(1) NOT NULL, is_mvpa TINYINT(1) NOT NULL,
 is_bone_strengthening TINYINT(1) NOT NULL DEFAULT 0, activity_type_name VARCHAR(100) NOT NULL,
 location_text VARCHAR(255) NULL, source_type VARCHAR(32) NOT NULL DEFAULT 'PARENT_REPORTED',
 source_id BIGINT NULL, external_source_id VARCHAR(191) NULL, data_quality VARCHAR(24) NOT NULL,
 remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_activity_child_date(child_id,activity_date,deleted),
 KEY idx_activity_child_start(child_id,start_utc,end_utc,deleted),
 KEY idx_activity_child_type_date(child_id,activity_type_id,activity_date),
 KEY idx_activity_child_outdoor_date(child_id,is_outdoor,activity_date),
 UNIQUE KEY uk_activity_external(child_id,source_type,external_source_id),
 CONSTRAINT fk_activity_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_activity_type FOREIGN KEY(activity_type_id) REFERENCES activity_type_definition(id),
 CONSTRAINT chk_activity_duration CHECK(duration_minutes BETWEEN 1 AND 1440),
 CONSTRAINT chk_activity_time CHECK(
  (started_at IS NULL AND ended_at IS NULL AND start_utc IS NULL AND end_utc IS NULL AND data_quality IN ('ESTIMATED','DEVICE','IMPORTED'))
  OR (started_at IS NOT NULL AND ended_at IS NOT NULL AND start_utc IS NOT NULL AND end_utc IS NOT NULL AND end_utc>start_utc AND data_quality IN ('EXACT','USER_REPORTED','DEVICE','IMPORTED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_screen_session (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, screen_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL,
 device_type VARCHAR(32) NOT NULL, usage_type VARCHAR(32) NOT NULL,
 started_at DATETIME(3) NULL, ended_at DATETIME(3) NULL, start_utc DATETIME(3) NULL, end_utc DATETIME(3) NULL,
 reported_zero TINYINT(1) NOT NULL DEFAULT 0, duration_minutes INT NOT NULL, is_educational TINYINT(1) NOT NULL DEFAULT 0, is_background_screen TINYINT(1) NOT NULL DEFAULT 0,
 source_type VARCHAR(32) NOT NULL DEFAULT 'PARENT_REPORTED', external_source_id VARCHAR(191) NULL,
 data_quality VARCHAR(24) NOT NULL, remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_screen_child_date(child_id,screen_date,deleted), KEY idx_screen_child_start(child_id,start_utc,end_utc,deleted),
 UNIQUE KEY uk_screen_external(child_id,source_type,external_source_id),
 CONSTRAINT fk_screen_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_screen_duration CHECK(duration_minutes BETWEEN 0 AND 1440 AND ((reported_zero=1 AND duration_minutes=0 AND is_background_screen=0 AND data_quality='REPORTED_ZERO') OR (reported_zero=0 AND duration_minutes>0))),
 CONSTRAINT chk_screen_time CHECK(
  (started_at IS NULL AND ended_at IS NULL AND start_utc IS NULL AND end_utc IS NULL AND data_quality IN ('ESTIMATED','DEVICE','IMPORTED','REPORTED_ZERO'))
  OR (started_at IS NOT NULL AND ended_at IS NOT NULL AND start_utc IS NOT NULL AND end_utc IS NOT NULL AND end_utc>start_utc AND data_quality IN ('EXACT','USER_REPORTED','DEVICE','IMPORTED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_activity_daily (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, summary_date DATE NOT NULL,
 total_activity_minutes INT NULL, exercise_minutes INT NULL, mvpa_minutes INT NULL, vigorous_minutes INT NULL,
 outdoor_minutes INT NULL, bone_strengthening_minutes INT NULL, screen_minutes INT NULL,
 educational_screen_minutes INT NULL, background_screen_minutes INT NULL,
 activity_session_count INT NOT NULL DEFAULT 0, screen_session_count INT NOT NULL DEFAULT 0,
 activity_contains_estimates TINYINT(1) NOT NULL DEFAULT 0, screen_contains_estimates TINYINT(1) NOT NULL DEFAULT 0,
 calculation_status VARCHAR(24) NOT NULL, calculation_version VARCHAR(32) NOT NULL, calculated_at DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_activity_daily(child_id,summary_date),
 CONSTRAINT fk_activity_daily_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE activity_reference_standard (
 id BIGINT NOT NULL PRIMARY KEY, standard_code VARCHAR(32) NOT NULL, standard_version VARCHAR(64) NOT NULL,
 name VARCHAR(255) NOT NULL, source VARCHAR(1000) NOT NULL, retrieved_at DATE NOT NULL, note VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_activity_standard(standard_code,standard_version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE activity_duration_reference (
 id BIGINT NOT NULL PRIMARY KEY, standard_id BIGINT NOT NULL, min_age_months INT NOT NULL, max_age_months_exclusive INT NOT NULL,
 recommended_activity_minutes INT NULL, recommended_mvpa_minutes INT NULL,
 recommended_outdoor_minutes INT NULL, recommended_screen_max_minutes INT NULL,
 activity_basis VARCHAR(32) NOT NULL DEFAULT 'DAILY', mvpa_basis VARCHAR(32) NOT NULL DEFAULT 'DAILY',
 screen_basis VARCHAR(32) NOT NULL DEFAULT 'SEDENTARY_SCREEN', note VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_activity_reference_age(standard_id,min_age_months,max_age_months_exclusive),
 CONSTRAINT fk_activity_ref_standard FOREIGN KEY(standard_id) REFERENCES activity_reference_standard(id),
 CONSTRAINT chk_activity_ref_age CHECK(min_age_months>=0 AND min_age_months<max_age_months_exclusive)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_activity_target (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, target_type VARCHAR(32) NOT NULL,
 target_value_minutes INT NOT NULL, valid_from DATE NOT NULL, valid_to DATE NULL,
 source_type VARCHAR(32) NOT NULL DEFAULT 'PARENT_DEFINED', remark VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_activity_target_dates(child_id,target_type,valid_from,valid_to,deleted),
 CONSTRAINT fk_activity_target_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_activity_target_value CHECK(target_value_minutes BETWEEN 0 AND 1440),
 CONSTRAINT chk_activity_target_dates CHECK(valid_to IS NULL OR valid_to>=valid_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_activity_setting (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL,
 screen_reminder_enabled TINYINT(1) NOT NULL DEFAULT 0,
 outdoor_reminder_enabled TINYINT(1) NOT NULL DEFAULT 0,
 trend_alert_enabled TINYINT(1) NOT NULL DEFAULT 1,
 screen_warning_percent INT NOT NULL DEFAULT 80, outdoor_remind_time TIME NOT NULL DEFAULT '17:00:00',
 last_rule_date DATE NULL, last_task_date DATE NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_activity_setting(child_id),
 CONSTRAINT fk_activity_setting_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_activity_screen_warning CHECK(screen_warning_percent BETWEEN 1 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Numeric values retain their original guidance scope, not invented universal family goals.
INSERT INTO activity_reference_standard(id,standard_code,standard_version,name,source,retrieved_at,note) VALUES
(81001,'WHO','2019','WHO under-five movement and sedentary screen guidance',
'https://www.who.int/news-room/detail/24-04-2019-to-grow-up-healthy-children-need-to-sit-less-and-play-more','2026-09-08',
'ISBN 9789241550536. No universal infant total-activity or outdoor-minute target.'),
(81002,'WHO','2020','WHO physical activity and sedentary behaviour: children aged 5-17',
'https://www.who.int/europe/news-room/fact-sheets/item/physical-activity','2026-09-08',
'ISBN 9789240014886. MVPA 60 minutes is an average across the week; vigorous and muscle/bone-strengthening activities at least 3 days/week. No numeric screen maximum loaded.');
INSERT INTO activity_duration_reference(id,standard_id,min_age_months,max_age_months_exclusive,recommended_activity_minutes,recommended_mvpa_minutes,recommended_screen_max_minutes,mvpa_basis,note) VALUES
(81101,81001,0,12,NULL,NULL,0,'DAILY','Screen not recommended; no general exercise minute target. Infant tummy time is not a general activity target.'),
(81102,81001,12,24,180,NULL,0,'DAILY','All-intensity movement throughout day; sedentary screen not recommended.'),
(81103,81001,24,36,180,NULL,60,'DAILY','All-intensity movement throughout day; less sedentary screen is better.'),
(81104,81001,36,60,180,60,60,'DAILY','At least 60 of the 180 activity minutes at moderate-to-vigorous intensity.'),
(81105,81002,60,216,NULL,60,NULL,'WEEKLY_DAILY_AVERAGE','Do not turn a single low day into a WHO noncompliance warning.');

INSERT INTO activity_type_definition(id,activity_code,name_cn,name_en,category,default_intensity,is_exercise_default,is_outdoor_default,is_mvpa_default,is_bone_strengthening_default,sort_order) VALUES
(81201,'WALKING','步行','Walking','DAILY_ACTIVITY','LIGHT',0,1,0,0,1),
(81202,'RUNNING','跑步','Running','AEROBIC','MODERATE',1,1,1,1,2),
(81203,'CYCLING','骑行','Cycling','AEROBIC','MODERATE',1,1,1,0,3),
(81204,'FOOTBALL','足球','Football','BALL_SPORT','MODERATE',1,1,1,1,4),
(81205,'BASKETBALL','篮球','Basketball','BALL_SPORT','MODERATE',1,1,1,1,5),
(81206,'BADMINTON','羽毛球','Badminton','BALL_SPORT','MODERATE',1,0,1,1,6),
(81207,'TABLE_TENNIS','乒乓球','Table tennis','BALL_SPORT','MODERATE',1,0,1,0,7),
(81208,'TENNIS','网球','Tennis','BALL_SPORT','MODERATE',1,0,1,1,8),
(81209,'SWIMMING','游泳','Swimming','SWIMMING','MODERATE',1,0,1,0,9),
(81210,'JUMP_ROPE','跳绳','Jump rope','BONE_STRENGTHENING','MODERATE',1,0,1,1,10),
(81211,'DANCE','舞蹈','Dance','AEROBIC','MODERATE',1,0,1,1,11),
(81212,'GYMNASTICS','体操','Gymnastics','FLEXIBILITY','LIGHT',1,0,0,0,12),
(81213,'MARTIAL_ARTS','武术','Martial arts','STRENGTH','MODERATE',1,0,1,0,13),
(81214,'PLAYGROUND','游乐场活动','Playground','FREE_PLAY','LIGHT',0,1,0,0,14),
(81215,'PE_CLASS','体育课','PE class','SCHOOL_PE','UNKNOWN',1,0,0,0,15),
(81216,'HIKING','徒步','Hiking','AEROBIC','MODERATE',1,1,1,0,16),
(81217,'FREE_PLAY','自由玩耍','Free play','FREE_PLAY','LIGHT',0,0,0,0,17),
(81218,'OUTDOOR_GENERAL','普通户外活动','Outdoor activity','DAILY_ACTIVITY','VERY_LIGHT',0,1,0,0,18),
(81219,'OTHER','其他活动','Other activity','OTHER','UNKNOWN',0,0,0,0,19);

ALTER TABLE child_daily_record ADD outdoor_source_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL', ADD screen_source_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL';
ALTER TABLE child_daily_task ADD comparison_type VARCHAR(24) NOT NULL DEFAULT 'MIN_TARGET';
ALTER TABLE child_daily_task_template ADD comparison_type VARCHAR(24) NOT NULL DEFAULT 'MIN_TARGET';
UPDATE child_daily_task SET comparison_type='MAX_TARGET' WHERE task_type='SCREEN';
UPDATE child_daily_task_template SET comparison_type='MAX_TARGET' WHERE task_type='SCREEN';
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES(82001,'ACTIVITY_TYPE_MANAGE','管理活动类型');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(82011,1001,82001),(82012,1002,82001);
INSERT INTO schema_version(version,description) VALUES('V020','Activity Core V1 sessions screen daily references targets settings');

-- children-assistantor Phase 9 Health Event Core V1. No clinical threshold seeds.
SET NAMES utf8mb4;

CREATE TABLE symptom_definition (
 id BIGINT NOT NULL PRIMARY KEY, symptom_code VARCHAR(64) NOT NULL, name_cn VARCHAR(100) NOT NULL, name_en VARCHAR(100) NULL,
 category VARCHAR(32) NOT NULL, description VARCHAR(2000) NULL,
 supports_severity TINYINT(1) NOT NULL DEFAULT 1, supports_frequency TINYINT(1) NOT NULL DEFAULT 0, supports_duration TINYINT(1) NOT NULL DEFAULT 1,
 icon VARCHAR(64) NULL, sort_order INT NOT NULL DEFAULT 0,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_symptom_code(symptom_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_health_episode (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, episode_type VARCHAR(32) NOT NULL, title VARCHAR(200) NOT NULL,
 timezone VARCHAR(64) NOT NULL, started_at DATETIME(3) NOT NULL, ended_at DATETIME(3) NULL, start_utc DATETIME(3) NOT NULL, end_utc DATETIME(3) NULL,
 episode_status VARCHAR(24) NOT NULL, reported_diagnosis_text VARCHAR(2000) NULL, diagnosis_source VARCHAR(32) NULL,
 primary_symptom_id BIGINT NULL, severity_level VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED', requires_medical_followup TINYINT(1) NOT NULL DEFAULT 0, remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_health_episode_child(id,child_id), KEY idx_health_episode_child_start(child_id,start_utc), KEY idx_health_episode_child_status(child_id,episode_status,deleted),
 CONSTRAINT fk_health_episode_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_health_episode_primary_symptom FOREIGN KEY(primary_symptom_id) REFERENCES symptom_definition(id),
 CONSTRAINT chk_health_episode_end CHECK((ended_at IS NULL AND end_utc IS NULL AND episode_status IN ('OPEN','OBSERVING','IMPROVING')) OR (ended_at IS NOT NULL AND end_utc IS NOT NULL AND end_utc>=start_utc AND episode_status IN ('RECOVERED','CLOSED'))),
 CONSTRAINT chk_health_diagnosis_source CHECK((reported_diagnosis_text IS NULL AND diagnosis_source IS NULL) OR (reported_diagnosis_text IS NOT NULL AND diagnosis_source IS NOT NULL AND diagnosis_source IN ('PARENT_REPORTED','DOCTOR_REPORTED','HOSPITAL_REPORTED','OTHER')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_symptom_record (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, health_episode_id BIGINT NULL, symptom_id BIGINT NOT NULL, symptom_name VARCHAR(100) NOT NULL,
 symptom_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL, started_at DATETIME(3) NULL, ended_at DATETIME(3) NULL, start_utc DATETIME(3) NULL, end_utc DATETIME(3) NULL,
 severity_level VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED', initial_severity_level VARCHAR(24) NOT NULL DEFAULT 'NOT_RECORDED', frequency_value DECIMAL(10,2) NULL, frequency_unit VARCHAR(32) NULL, duration_minutes INT NULL,
 is_ongoing TINYINT(1) NOT NULL, symptom_status VARCHAR(24) NOT NULL,
 description VARCHAR(2000) NULL, trigger_note VARCHAR(2000) NULL, data_source VARCHAR(32) NOT NULL DEFAULT 'PARENT_REPORTED', data_quality VARCHAR(24) NOT NULL DEFAULT 'USER_REPORTED',
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_health_symptom_child(id,child_id), KEY idx_health_symptom_child_date(child_id,symptom_date,deleted), KEY idx_health_symptom_status(child_id,symptom_id,symptom_status), KEY idx_health_symptom_episode(health_episode_id,child_id),
 CONSTRAINT fk_health_symptom_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_health_symptom_definition FOREIGN KEY(symptom_id) REFERENCES symptom_definition(id),
 CONSTRAINT fk_health_symptom_episode FOREIGN KEY(health_episode_id,child_id) REFERENCES child_health_episode(id,child_id),
 CONSTRAINT chk_health_symptom_frequency CHECK(frequency_value IS NULL OR frequency_value>=0),
 CONSTRAINT chk_health_symptom_duration CHECK(duration_minutes IS NULL OR duration_minutes>=0),
 CONSTRAINT chk_health_symptom_time CHECK(((started_at IS NULL AND start_utc IS NULL) OR (started_at IS NOT NULL AND start_utc IS NOT NULL)) AND ((ended_at IS NULL AND end_utc IS NULL) OR (ended_at IS NOT NULL AND end_utc IS NOT NULL)) AND (end_utc IS NULL OR start_utc IS NULL OR end_utc>=start_utc)),
 CONSTRAINT chk_health_symptom_resolved CHECK((symptom_status='RESOLVED' AND is_ongoing=0 AND ended_at IS NOT NULL) OR (symptom_status<>'RESOLVED' AND ended_at IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_symptom_observation (
 id BIGINT NOT NULL PRIMARY KEY, symptom_record_id BIGINT NOT NULL, child_id BIGINT NOT NULL,
 timezone VARCHAR(64) NOT NULL, observed_at DATETIME(3) NOT NULL, observed_utc DATETIME(3) NOT NULL,
 severity_level VARCHAR(24) NOT NULL, symptom_status VARCHAR(24) NOT NULL, frequency_value DECIMAL(10,2) NULL, note VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_symptom_observation_time(symptom_record_id,observed_utc), CONSTRAINT fk_symptom_observation_record FOREIGN KEY(symptom_record_id,child_id) REFERENCES child_symptom_record(id,child_id), CONSTRAINT chk_symptom_observation_frequency CHECK(frequency_value IS NULL OR frequency_value>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_temperature_record (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, health_episode_id BIGINT NULL,
 temperature_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL, measured_at DATETIME(3) NOT NULL, measured_utc DATETIME(3) NOT NULL,
 temperature_celsius DECIMAL(4,1) NOT NULL, measurement_site VARCHAR(24) NOT NULL, measurement_method VARCHAR(100) NULL, device_name VARCHAR(100) NULL,
 is_estimated TINYINT(1) NOT NULL DEFAULT 0, remark VARCHAR(2000) NULL, data_source VARCHAR(32) NOT NULL DEFAULT 'PARENT_REPORTED',
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_temperature_child_time(child_id,measured_utc,deleted), KEY idx_temperature_child_date(child_id,temperature_date,deleted), KEY idx_temperature_episode_time(health_episode_id,child_id,measured_utc),
 CONSTRAINT fk_temperature_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_temperature_episode FOREIGN KEY(health_episode_id,child_id) REFERENCES child_health_episode(id,child_id),
 CONSTRAINT chk_temperature_range CHECK(temperature_celsius BETWEEN 30.0 AND 45.0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_health_observation (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, health_episode_id BIGINT NULL,
 observation_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL, observed_at DATETIME(3) NOT NULL, observed_utc DATETIME(3) NOT NULL,
 appetite_level VARCHAR(24) NULL, energy_level VARCHAR(24) NULL, mood_level VARCHAR(24) NULL,
 hydration_note VARCHAR(1000) NULL, sleep_impact_level VARCHAR(24) NULL, activity_impact_level VARCHAR(24) NULL, remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_health_observation_child_date(child_id,observation_date,deleted), KEY idx_health_observation_episode(health_episode_id,child_id,observed_utc), CONSTRAINT fk_health_observation_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_health_observation_episode FOREIGN KEY(health_episode_id,child_id) REFERENCES child_health_episode(id,child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_bowel_record (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, health_episode_id BIGINT NULL,
 bowel_date DATE NOT NULL, timezone VARCHAR(64) NOT NULL, occurred_at DATETIME(3) NOT NULL, occurred_utc DATETIME(3) NOT NULL,
 stool_type VARCHAR(24) NOT NULL, count_value INT NULL, blood_observed TINYINT(1) NULL, mucus_observed TINYINT(1) NULL, pain_associated TINYINT(1) NULL, remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 KEY idx_bowel_child_time(child_id,occurred_utc,deleted), KEY idx_bowel_child_date(child_id,bowel_date,deleted), KEY idx_bowel_episode(health_episode_id,child_id), CONSTRAINT fk_bowel_child FOREIGN KEY(child_id) REFERENCES child(id), CONSTRAINT fk_bowel_episode FOREIGN KEY(health_episode_id,child_id) REFERENCES child_health_episode(id,child_id), CONSTRAINT chk_bowel_count CHECK(count_value IS NULL OR count_value BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_health_daily (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, summary_date DATE NOT NULL,
 has_active_symptom TINYINT(1) NULL, active_symptom_count INT NULL, max_symptom_severity VARCHAR(24) NULL,
 has_temperature_record TINYINT(1) NULL, max_temperature_celsius DECIMAL(4,1) NULL, latest_temperature_celsius DECIMAL(4,1) NULL, latest_temperature_at DATETIME(3) NULL, latest_temperature_site VARCHAR(24) NULL, temperature_record_count INT NULL,
 has_fever_record TINYINT(1) NULL, appetite_level VARCHAR(24) NULL, energy_level VARCHAR(24) NULL, mood_level VARCHAR(24) NULL, stool_status VARCHAR(24) NULL, stool_count INT NULL, open_episode_count INT NULL,
 calculation_status VARCHAR(24) NOT NULL DEFAULT 'EMPTY', calculation_version VARCHAR(32) NOT NULL, calculated_at DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_health_daily_child_date(child_id,summary_date), CONSTRAINT fk_health_daily_child FOREIGN KEY(child_id) REFERENCES child(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO symptom_definition(id,symptom_code,name_cn,category,supports_frequency,sort_order) VALUES
(83001,'FEVER','发热','GENERAL',0,1),
(83002,'COUGH','咳嗽','RESPIRATORY',1,2),
(83003,'RUNNY_NOSE','流鼻涕','RESPIRATORY',0,3),
(83004,'NASAL_CONGESTION','鼻塞','RESPIRATORY',0,4),
(83005,'SORE_THROAT','咽痛','RESPIRATORY',0,5),
(83006,'SNEEZING','打喷嚏','RESPIRATORY',0,6),
(83007,'HEADACHE','头痛','NEUROLOGICAL',0,7),
(83008,'DIZZINESS','头晕','NEUROLOGICAL',0,8),
(83009,'ABDOMINAL_PAIN','腹痛','DIGESTIVE',0,9),
(83010,'NAUSEA','恶心','DIGESTIVE',0,10),
(83011,'VOMITING','呕吐','DIGESTIVE',1,11),
(83012,'DIARRHEA','腹泻','DIGESTIVE',1,12),
(83013,'CONSTIPATION','便秘','DIGESTIVE',0,13),
(83014,'RASH','皮疹','SKIN',0,14),
(83015,'ITCHING','瘙痒','SKIN',0,15),
(83016,'LOSS_OF_APPETITE','食欲下降','GENERAL',0,16),
(83017,'LOW_ENERGY','精神不佳','GENERAL',0,17),
(83018,'EAR_PAIN','耳痛','ENT',0,18),
(83019,'EYE_DISCOMFORT','眼部不适','EYE',0,19),
(83020,'MUSCLE_PAIN','肌肉痛','MUSCULOSKELETAL',0,20),
(83021,'JOINT_PAIN','关节痛','MUSCULOSKELETAL',0,21),
(83022,'SHORTNESS_OF_BREATH','呼吸困难','RESPIRATORY',0,22),
(83023,'OTHER','其他','OTHER',0,23);
ALTER TABLE child_daily_record
 ADD COLUMN symptom_source_type VARCHAR(24) NULL,
 ADD COLUMN fever_source_type VARCHAR(24) NULL,
 ADD COLUMN temperature_source_type VARCHAR(24) NULL,
 ADD COLUMN stool_source_type VARCHAR(24) NULL,
 ADD COLUMN appetite_source_type VARCHAR(24) NULL,
 ADD COLUMN energy_source_type VARCHAR(24) NULL,
 ADD COLUMN mood_source_type VARCHAR(24) NULL;
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES(83101,'SYMPTOM_DEFINITION_MANAGE','管理症状定义');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(83111,1001,83101),(83112,1002,83101);
INSERT INTO schema_version(version,description) VALUES('V021','Health Event Core V1 structured records and lifecycle');

-- children-assistantor Phase 10: actual visits, distinct from health episodes.
CREATE TABLE child_medical_visit (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, health_episode_id BIGINT NULL,
 visit_date DATE NOT NULL, visit_started_at DATETIME(3) NULL, visit_ended_at DATETIME(3) NULL,
 start_utc DATETIME(3) NULL, end_utc DATETIME(3) NULL, timezone VARCHAR(64) NOT NULL,
 visit_type VARCHAR(32) NOT NULL, hospital_name VARCHAR(200) NOT NULL, hospital_code VARCHAR(100) NULL,
 department_name VARCHAR(200) NOT NULL, department_code VARCHAR(100) NULL, doctor_name VARCHAR(100) NULL,
 visit_reason VARCHAR(2000) NOT NULL, chief_complaint VARCHAR(4000) NULL, visit_summary VARCHAR(4000) NULL,
 medical_record_number VARCHAR(100) NULL, visit_status VARCHAR(24) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_medical_visit_child(id,child_id),
 KEY idx_medical_visit_child_date(child_id,visit_date,deleted),
 KEY idx_medical_visit_episode_date(health_episode_id,child_id,visit_date),
 CONSTRAINT fk_medical_visit_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_medical_visit_episode FOREIGN KEY(health_episode_id,child_id) REFERENCES child_health_episode(id,child_id),
 CONSTRAINT chk_medical_visit_time CHECK(
  ((visit_started_at IS NULL AND start_utc IS NULL) OR (visit_started_at IS NOT NULL AND start_utc IS NOT NULL))
  AND ((visit_ended_at IS NULL AND end_utc IS NULL) OR (visit_ended_at IS NOT NULL AND end_utc IS NOT NULL AND start_utc IS NOT NULL AND end_utc>=start_utc))),
 CONSTRAINT chk_medical_visit_status CHECK(visit_status IN ('PLANNED','IN_PROGRESS','COMPLETED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO schema_version(version,description) VALUES('V022','Medical Core V1 visit records');

-- children-assistantor Phase 11: vaccine reference provenance and actual records.
-- No clinical schedule seeds. Publishing requires explicit human source verification.
CREATE TABLE vaccine_definition (
 id BIGINT NOT NULL PRIMARY KEY, vaccine_code VARCHAR(100) NOT NULL,
 name_cn VARCHAR(200) NOT NULL, name_en VARCHAR(200) NULL, disease_name_cn VARCHAR(200) NULL,
 vaccine_type VARCHAR(32) NOT NULL, manufacturer VARCHAR(200) NULL, description VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_vaccine_code(vaccine_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE vaccination_schedule_standard (
 id BIGINT NOT NULL PRIMARY KEY, standard_code VARCHAR(100) NOT NULL, standard_name VARCHAR(200) NOT NULL,
 country_code VARCHAR(16) NOT NULL, region_code VARCHAR(100) NOT NULL DEFAULT '',
 version VARCHAR(100) NOT NULL, source_name VARCHAR(300) NOT NULL, source_url VARCHAR(2000) NOT NULL,
 effective_from DATE NOT NULL, effective_to DATE NULL,
 verified_by BIGINT NOT NULL, verified_at DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_vaccination_standard_version(standard_code,country_code,region_code,version),
 CONSTRAINT chk_vaccination_standard_dates CHECK(effective_to IS NULL OR effective_to>=effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE vaccination_schedule_entry (
 id BIGINT NOT NULL PRIMARY KEY, schedule_standard_id BIGINT NOT NULL, vaccine_id BIGINT NOT NULL,
 dose_number INT NOT NULL, recommended_age_min_days INT NULL, recommended_age_max_days INT NULL,
 recommended_interval_days INT NULL, is_required BOOLEAN NOT NULL, notes VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', sort_order INT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_vaccination_entry_dose(schedule_standard_id,vaccine_id,dose_number),
 UNIQUE KEY uk_vaccination_entry_vaccine(id,vaccine_id),
 CONSTRAINT fk_vaccination_entry_standard FOREIGN KEY(schedule_standard_id) REFERENCES vaccination_schedule_standard(id),
 CONSTRAINT fk_vaccination_entry_vaccine FOREIGN KEY(vaccine_id) REFERENCES vaccine_definition(id),
 CONSTRAINT chk_vaccination_entry_window CHECK(dose_number>0
  AND (recommended_age_min_days IS NULL OR recommended_age_min_days>=0)
  AND (recommended_age_max_days IS NULL OR recommended_age_max_days>=0)
  AND (recommended_age_min_days IS NULL OR recommended_age_max_days IS NULL OR recommended_age_max_days>=recommended_age_min_days)
  AND (recommended_interval_days IS NULL OR (recommended_interval_days>=0 AND dose_number>1)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_vaccination_setting (
 child_id BIGINT NOT NULL PRIMARY KEY, schedule_standard_id BIGINT NOT NULL,
 reminder_enabled BOOLEAN NOT NULL DEFAULT FALSE, remind_days_before INT NOT NULL DEFAULT 7,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 CONSTRAINT fk_vaccination_setting_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_vaccination_setting_standard FOREIGN KEY(schedule_standard_id) REFERENCES vaccination_schedule_standard(id),
 CONSTRAINT chk_vaccination_reminder_days CHECK(remind_days_before BETWEEN 0 AND 365)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_vaccination_record (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, vaccine_id BIGINT NOT NULL,
 schedule_entry_id BIGINT NULL, dose_number INT NULL, vaccinated_at DATE NOT NULL, timezone VARCHAR(64) NOT NULL,
 institution_name VARCHAR(200) NULL, doctor_name VARCHAR(100) NULL, manufacturer VARCHAR(200) NULL,
 product_name VARCHAR(200) NULL, batch_number VARCHAR(100) NULL, expiry_date DATE NULL,
 injection_site VARCHAR(100) NULL, administration_route VARCHAR(100) NULL, record_source VARCHAR(32) NOT NULL,
 remark VARCHAR(2000) NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL, updated_by BIGINT NOT NULL,
 KEY idx_vaccination_child_date(child_id,vaccinated_at,deleted), KEY idx_vaccination_vaccine_dose(vaccine_id,dose_number),
 CONSTRAINT fk_vaccination_record_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_vaccination_record_vaccine FOREIGN KEY(vaccine_id) REFERENCES vaccine_definition(id),
 CONSTRAINT fk_vaccination_record_entry FOREIGN KEY(schedule_entry_id,vaccine_id) REFERENCES vaccination_schedule_entry(id,vaccine_id),
 CONSTRAINT chk_vaccination_dose CHECK(dose_number IS NULL OR dose_number>0),
 CONSTRAINT chk_vaccination_source CHECK(record_source IN ('PARENT_REPORTED','DOCTOR','HOSPITAL','SCHOOL','COMMUNITY','IMPORTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO sys_permission(id,permission_code,permission_name)
VALUES(84001,'VACCINATION_STANDARD_MANAGE','管理疫苗字典及版本化接种计划');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(84011,1001,84001),(84012,1002,84001);
INSERT INTO schema_version(version,description) VALUES('V023','Preventive Care V1 vaccine references and vaccination records');

-- Phase 11 vision examinations. No diagnostic cutoffs or fabricated clinical reference.
CREATE TABLE child_vision_exam (
 id BIGINT NOT NULL PRIMARY KEY, child_id BIGINT NOT NULL, exam_date DATE NOT NULL,
 timezone VARCHAR(64) NOT NULL, exam_type VARCHAR(32) NOT NULL, acuity_scale VARCHAR(24) NOT NULL,
 institution_name VARCHAR(200) NULL, doctor_name VARCHAR(100) NULL,
 uncorrected_visual_acuity_right DECIMAL(6,3) NULL, uncorrected_visual_acuity_left DECIMAL(6,3) NULL,
 corrected_visual_acuity_right DECIMAL(6,3) NULL, corrected_visual_acuity_left DECIMAL(6,3) NULL,
 medical_visit_id BIGINT NULL, record_source VARCHAR(32) NOT NULL, next_followup_date DATE NULL,
 remark VARCHAR(2000) NULL, status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL, updated_by BIGINT NOT NULL,
 UNIQUE KEY uk_vision_exam_child(id,child_id), KEY idx_vision_child_date(child_id,exam_date,deleted),
 CONSTRAINT fk_vision_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_vision_medical FOREIGN KEY(medical_visit_id,child_id) REFERENCES child_medical_visit(id,child_id),
 CONSTRAINT chk_vision_scale CHECK(acuity_scale IN ('DECIMAL','LOGMAR','FIVE_POINT')),
 CONSTRAINT chk_vision_followup CHECK(next_followup_date IS NULL OR next_followup_date>=exam_date),
 CONSTRAINT chk_vision_source CHECK(record_source IN ('PARENT_REPORTED','DOCTOR','HOSPITAL','SCHOOL','COMMUNITY','IMPORTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE child_refraction_record (
 id BIGINT NOT NULL PRIMARY KEY, vision_exam_id BIGINT NOT NULL, child_id BIGINT NOT NULL,
 eye VARCHAR(8) NOT NULL, sphere_diopter DECIMAL(6,3) NULL, cylinder_diopter DECIMAL(6,3) NULL,
 axis_degree INT NULL, spherical_equivalent DECIMAL(8,4) NULL,
 measurement_method VARCHAR(100) NOT NULL, cycloplegic VARCHAR(8) NOT NULL, remark VARCHAR(2000) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_refraction_exam_eye(vision_exam_id,eye), KEY idx_refraction_child_created(child_id,created_at),
 CONSTRAINT fk_refraction_exam FOREIGN KEY(vision_exam_id,child_id) REFERENCES child_vision_exam(id,child_id),
 CONSTRAINT chk_refraction_eye CHECK(eye IN ('RIGHT','LEFT')),
 CONSTRAINT chk_refraction_cycloplegic CHECK(cycloplegic IN ('YES','NO','UNKNOWN')),
 CONSTRAINT chk_refraction_axis CHECK(axis_degree IS NULL OR axis_degree BETWEEN 0 AND 180)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO schema_version(version,description) VALUES('V024','Preventive Care vision examinations and refraction');

-- Phase 11: raw ocular measurements and explicitly recorded prescriptions, no clinical inference.
CREATE TABLE child_axial_length_record (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,vision_exam_id BIGINT NULL,
 measured_at DATE NOT NULL,timezone VARCHAR(64) NOT NULL,right_eye_mm DECIMAL(6,3) NULL,left_eye_mm DECIMAL(6,3) NULL,
 device_name VARCHAR(200) NULL,institution_name VARCHAR(200) NULL,record_source VARCHAR(32) NOT NULL,remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 KEY idx_axial_child_date(child_id,measured_at,deleted),
 CONSTRAINT fk_axial_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_axial_exam FOREIGN KEY(vision_exam_id,child_id) REFERENCES child_vision_exam(id,child_id),
 CONSTRAINT chk_axial_value CHECK((right_eye_mm IS NOT NULL OR left_eye_mm IS NOT NULL)
 AND (right_eye_mm IS NULL OR right_eye_mm>0) AND (left_eye_mm IS NULL OR left_eye_mm>0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_glasses_prescription (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,vision_exam_id BIGINT NULL,
 prescribed_at DATE NOT NULL,timezone VARCHAR(64) NOT NULL,
 right_sphere DECIMAL(6,3) NULL,right_cylinder DECIMAL(6,3) NULL,right_axis INT NULL,
 left_sphere DECIMAL(6,3) NULL,left_cylinder DECIMAL(6,3) NULL,left_axis INT NULL,pd_mm DECIMAL(6,3) NULL,
 valid_from DATE NULL,valid_to DATE NULL,institution_name VARCHAR(200) NULL,record_source VARCHAR(32) NOT NULL,remark VARCHAR(2000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 KEY idx_glasses_child_date(child_id,prescribed_at,deleted),
 CONSTRAINT fk_glasses_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_glasses_exam FOREIGN KEY(vision_exam_id,child_id) REFERENCES child_vision_exam(id,child_id),
 CONSTRAINT chk_glasses_axis CHECK((right_axis IS NULL OR right_axis BETWEEN 0 AND 180) AND (left_axis IS NULL OR left_axis BETWEEN 0 AND 180)),
 CONSTRAINT chk_glasses_validity CHECK(valid_from IS NULL OR valid_to IS NULL OR valid_to>=valid_from),
 CONSTRAINT chk_glasses_pd CHECK(pd_mm IS NULL OR pd_mm>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO schema_version(version,description) VALUES('V025','Vision axial length and glasses prescriptions');

-- FDI identifiers verified against Australian Dental Association, 13th edition, Tooth Identification p14 (PDF p16).
-- These are tooth identifiers, not clinical thresholds or inferred tooth health.
CREATE TABLE tooth_definition (
 tooth_code VARCHAR(2) NOT NULL PRIMARY KEY,dentition_type VARCHAR(16) NOT NULL,name_cn VARCHAR(100) NOT NULL,
 quadrant INT NOT NULL,position INT NOT NULL,source_name VARCHAR(300) NOT NULL,source_url VARCHAR(2000) NOT NULL,
 CONSTRAINT chk_tooth_position CHECK((dentition_type='PERMANENT' AND quadrant BETWEEN 1 AND 4 AND position BETWEEN 1 AND 8)
 OR (dentition_type='PRIMARY' AND quadrant BETWEEN 5 AND 8 AND position BETWEEN 1 AND 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_dental_visit (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,visit_date DATE NOT NULL,timezone VARCHAR(64) NOT NULL,
 visit_type VARCHAR(32) NOT NULL,institution_name VARCHAR(200) NULL,dentist_name VARCHAR(100) NULL,
 medical_visit_id BIGINT NULL,summary VARCHAR(2000) NULL,recommendation VARCHAR(2000) NULL,
 next_followup_date DATE NULL,record_source VARCHAR(32) NOT NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 UNIQUE KEY uk_dental_child(id,child_id),KEY idx_dental_child_date(child_id,visit_date,deleted),
 CONSTRAINT fk_dental_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_dental_medical FOREIGN KEY(medical_visit_id,child_id) REFERENCES child_medical_visit(id,child_id),
 CONSTRAINT chk_dental_followup CHECK(next_followup_date IS NULL OR next_followup_date>=visit_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_tooth_event (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,tooth_code VARCHAR(2) NOT NULL,
 event_type VARCHAR(32) NOT NULL,event_date DATE NOT NULL,timezone VARCHAR(64) NOT NULL,
 dental_visit_id BIGINT NULL,detail VARCHAR(2000) NULL,record_source VARCHAR(32) NOT NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 KEY idx_tooth_child_date(child_id,tooth_code,event_date,deleted),
 CONSTRAINT fk_tooth_event_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_tooth_definition FOREIGN KEY(tooth_code) REFERENCES tooth_definition(tooth_code),
 CONSTRAINT fk_tooth_dental FOREIGN KEY(dental_visit_id,child_id) REFERENCES child_dental_visit(id,child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO tooth_definition(tooth_code,dentition_type,name_cn,quadrant,position,source_name,source_url) VALUES
('11','PERMANENT','恒牙·右上·FDI 11',1,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('12','PERMANENT','恒牙·右上·FDI 12',1,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('13','PERMANENT','恒牙·右上·FDI 13',1,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('14','PERMANENT','恒牙·右上·FDI 14',1,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('15','PERMANENT','恒牙·右上·FDI 15',1,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('16','PERMANENT','恒牙·右上·FDI 16',1,6,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('17','PERMANENT','恒牙·右上·FDI 17',1,7,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('18','PERMANENT','恒牙·右上·FDI 18',1,8,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('21','PERMANENT','恒牙·左上·FDI 21',2,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('22','PERMANENT','恒牙·左上·FDI 22',2,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('23','PERMANENT','恒牙·左上·FDI 23',2,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('24','PERMANENT','恒牙·左上·FDI 24',2,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('25','PERMANENT','恒牙·左上·FDI 25',2,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('26','PERMANENT','恒牙·左上·FDI 26',2,6,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('27','PERMANENT','恒牙·左上·FDI 27',2,7,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('28','PERMANENT','恒牙·左上·FDI 28',2,8,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('31','PERMANENT','恒牙·左下·FDI 31',3,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('32','PERMANENT','恒牙·左下·FDI 32',3,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('33','PERMANENT','恒牙·左下·FDI 33',3,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('34','PERMANENT','恒牙·左下·FDI 34',3,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('35','PERMANENT','恒牙·左下·FDI 35',3,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('36','PERMANENT','恒牙·左下·FDI 36',3,6,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('37','PERMANENT','恒牙·左下·FDI 37',3,7,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('38','PERMANENT','恒牙·左下·FDI 38',3,8,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('41','PERMANENT','恒牙·右下·FDI 41',4,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('42','PERMANENT','恒牙·右下·FDI 42',4,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('43','PERMANENT','恒牙·右下·FDI 43',4,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('44','PERMANENT','恒牙·右下·FDI 44',4,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('45','PERMANENT','恒牙·右下·FDI 45',4,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('46','PERMANENT','恒牙·右下·FDI 46',4,6,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('47','PERMANENT','恒牙·右下·FDI 47',4,7,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('48','PERMANENT','恒牙·右下·FDI 48',4,8,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('51','PRIMARY','乳牙·右上·FDI 51',5,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('52','PRIMARY','乳牙·右上·FDI 52',5,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('53','PRIMARY','乳牙·右上·FDI 53',5,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('54','PRIMARY','乳牙·右上·FDI 54',5,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('55','PRIMARY','乳牙·右上·FDI 55',5,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('61','PRIMARY','乳牙·左上·FDI 61',6,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('62','PRIMARY','乳牙·左上·FDI 62',6,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('63','PRIMARY','乳牙·左上·FDI 63',6,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('64','PRIMARY','乳牙·左上·FDI 64',6,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('65','PRIMARY','乳牙·左上·FDI 65',6,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('71','PRIMARY','乳牙·左下·FDI 71',7,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('72','PRIMARY','乳牙·左下·FDI 72',7,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('73','PRIMARY','乳牙·左下·FDI 73',7,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('74','PRIMARY','乳牙·左下·FDI 74',7,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('75','PRIMARY','乳牙·左下·FDI 75',7,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('81','PRIMARY','乳牙·右下·FDI 81',8,1,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('82','PRIMARY','乳牙·右下·FDI 82',8,2,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('83','PRIMARY','乳牙·右下·FDI 83',8,3,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('84','PRIMARY','乳牙·右下·FDI 84',8,4,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf'),
('85','PRIMARY','乳牙·右下·FDI 85',8,5,'Australian Dental Association, Schedule and Glossary 13th edition, Tooth Identification','https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf');
INSERT INTO schema_version(version,description) VALUES('V026','Dental visits and sourced FDI tooth events');

-- Physical exams reference Growth and Vision; no duplicated measurements.
CREATE TABLE physical_exam_metric_definition (
 id BIGINT NOT NULL PRIMARY KEY,metric_code VARCHAR(100) NOT NULL,name_cn VARCHAR(200) NOT NULL,name_en VARCHAR(200) NULL,
 category VARCHAR(100) NOT NULL,value_type VARCHAR(16) NOT NULL,default_unit VARCHAR(50) NULL,
 description VARCHAR(2000) NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',sort_order INT NOT NULL DEFAULT 0,
 UNIQUE KEY uk_physical_metric_code(metric_code),CONSTRAINT chk_physical_metric_type CHECK(value_type IN ('NUMERIC','TEXT','BOOLEAN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_physical_exam (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,exam_date DATE NOT NULL,timezone VARCHAR(64) NOT NULL,
 exam_type VARCHAR(32) NOT NULL,institution_name VARCHAR(200) NULL,doctor_name VARCHAR(100) NULL,medical_visit_id BIGINT NULL,
 overall_result VARCHAR(2000) NULL,recommendation VARCHAR(2000) NULL,next_exam_date DATE NULL,
 growth_record_id BIGINT NULL,vision_exam_id BIGINT NULL,record_source VARCHAR(32) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 KEY idx_physical_child_date(child_id,exam_date,deleted),
 CONSTRAINT fk_physical_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_physical_medical FOREIGN KEY(medical_visit_id,child_id) REFERENCES child_medical_visit(id,child_id),
 CONSTRAINT fk_physical_growth FOREIGN KEY(growth_record_id) REFERENCES child_growth_record(id),
 CONSTRAINT fk_physical_vision FOREIGN KEY(vision_exam_id,child_id) REFERENCES child_vision_exam(id,child_id),
 CONSTRAINT chk_physical_followup CHECK(next_exam_date IS NULL OR next_exam_date>=exam_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_physical_exam_metric (
 id BIGINT NOT NULL PRIMARY KEY,physical_exam_id BIGINT NOT NULL,metric_definition_id BIGINT NOT NULL,
 numeric_value DECIMAL(14,4) NULL,text_value VARCHAR(2000) NULL,boolean_value BOOLEAN NULL,
 unit VARCHAR(50) NULL,reference_range_text VARCHAR(1000) NULL,result_flag VARCHAR(24) NOT NULL,remark VARCHAR(2000) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_physical_metric(physical_exam_id,metric_definition_id),
 CONSTRAINT fk_physical_metric_exam FOREIGN KEY(physical_exam_id) REFERENCES child_physical_exam(id),
 CONSTRAINT fk_physical_metric_definition FOREIGN KEY(metric_definition_id) REFERENCES physical_exam_metric_definition(id),
 CONSTRAINT chk_physical_metric_value CHECK((numeric_value IS NOT NULL)+(text_value IS NOT NULL)+(boolean_value IS NOT NULL)=1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES(84101,'PHYSICAL_METRIC_MANAGE','管理体检项目定义');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(84111,1001,84101),(84112,1002,84101);
INSERT INTO schema_version(version,description) VALUES('V027','Physical exams and typed metrics with Growth and Vision references');

-- Unified private health attachment metadata, shared with Medical Visit.
CREATE TABLE child_health_attachment (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,owner_type VARCHAR(32) NOT NULL,owner_id BIGINT NOT NULL,
 storage_key VARCHAR(36) NOT NULL,original_name VARCHAR(200) NOT NULL,media_type VARCHAR(100) NOT NULL,byte_size BIGINT NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 UNIQUE KEY uk_health_attachment_key(storage_key),KEY idx_health_attachment_owner(child_id,owner_type,owner_id,deleted),
 CONSTRAINT fk_health_attachment_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_health_attachment_size CHECK(byte_size BETWEEN 1 AND 10485760)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO schema_version(version,description) VALUES('V028','Shared authorized private health attachments');
-- Phase 12: structured development observations; no clinical milestone or assessment-question seeds.
CREATE TABLE development_reference_standard (
 id BIGINT NOT NULL PRIMARY KEY,standard_code VARCHAR(100) NOT NULL,standard_name VARCHAR(200) NOT NULL,
 organization VARCHAR(200) NOT NULL,version VARCHAR(100) NOT NULL,source_name VARCHAR(300) NOT NULL,source_url VARCHAR(2000) NOT NULL,
 license_note VARCHAR(2000) NULL,effective_date DATE NULL,source_verified BOOLEAN NOT NULL,
 verified_by BIGINT NOT NULL,verified_at DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_development_standard(standard_code,version),CHECK(source_verified=TRUE)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE development_domain_definition (
 id BIGINT NOT NULL PRIMARY KEY,domain_code VARCHAR(100) NOT NULL,name_cn VARCHAR(200) NOT NULL,name_en VARCHAR(200) NULL,
 applicable_age_min_months INT NULL,applicable_age_max_months INT NULL,description VARCHAR(2000) NULL,
 sort_order INT NOT NULL DEFAULT 0,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_development_domain(domain_code),
 CHECK(applicable_age_min_months IS NULL OR applicable_age_min_months>=0),
 CHECK(applicable_age_max_months IS NULL OR applicable_age_max_months>=COALESCE(applicable_age_min_months,0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE development_milestone_definition (
 id BIGINT NOT NULL PRIMARY KEY,milestone_code VARCHAR(100) NOT NULL,domain_id BIGINT NOT NULL,name_cn VARCHAR(300) NOT NULL,name_en VARCHAR(300) NULL,
 description VARCHAR(2000) NULL,applicable_age_min_months INT NOT NULL,applicable_age_max_months INT NOT NULL,
 reference_standard_id BIGINT NOT NULL,sort_order INT NOT NULL DEFAULT 0,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_milestone_version(reference_standard_id,milestone_code),
 KEY idx_milestone_domain_age(domain_id,applicable_age_min_months,applicable_age_max_months),
 FOREIGN KEY(domain_id) REFERENCES development_domain_definition(id),
 FOREIGN KEY(reference_standard_id) REFERENCES development_reference_standard(id),
 CHECK(applicable_age_min_months BETWEEN 0 AND 216 AND applicable_age_max_months BETWEEN applicable_age_min_months AND 216)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE subject_definition (
 id BIGINT NOT NULL PRIMARY KEY,subject_code VARCHAR(100) NOT NULL,name_cn VARCHAR(200) NOT NULL,
 description VARCHAR(2000) NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_development_subject(subject_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
ALTER TABLE course ADD UNIQUE KEY uk_course_development_child(id,child_id);
ALTER TABLE child_physical_exam ADD UNIQUE KEY uk_physical_development_child(id,child_id);
CREATE TABLE child_milestone_observation (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 milestone_id BIGINT NOT NULL,
 observed_date DATE NOT NULL,
 observation_status VARCHAR(24) NOT NULL,
 confidence_level VARCHAR(16) NOT NULL,
 source_type VARCHAR(32) NOT NULL,
 publish_to_timeline BOOLEAN NOT NULL,
 note VARCHAR(2000) NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__milestone_child(id,child_id),KEY idx_dev__milestone_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 FOREIGN KEY(milestone_id) REFERENCES development_milestone_definition(id),
 CHECK(observation_status IN ('NOT_OBSERVED','EMERGING','ACHIEVED','NOT_APPLICABLE','UNKNOWN')),
 CHECK(confidence_level IN ('LOW','MEDIUM','HIGH')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_behavior_observation (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 observed_at DATETIME(3) NOT NULL,
 behavior_category VARCHAR(32) NOT NULL,
 context_type VARCHAR(24) NOT NULL,
 intensity_level VARCHAR(24) NOT NULL,
 focus_level VARCHAR(24) NOT NULL,
 frequency_level VARCHAR(100) NULL,
 duration_minutes INT NULL,
 positive_behavior BOOLEAN NOT NULL,
 description VARCHAR(2000) NULL,
 trigger_text VARCHAR(2000) NULL,
 response_text VARCHAR(2000) NULL,
 outcome_text VARCHAR(2000) NULL,
 source_type VARCHAR(32) NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,observed_at_utc DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__behavior_child(id,child_id),KEY idx_dev__behavior_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(behavior_category IN ('FOCUS','IMPULSIVITY','PERSISTENCE','FRUSTRATION','COOPERATION','INDEPENDENCE','ROUTINE','TRANSITION','CONFLICT','TANTRUM','RULE_FOLLOWING','OTHER')),
 CHECK(context_type IN ('HOME','SCHOOL','COURSE','SOCIAL','MEAL','BEDTIME','HOMEWORK','SPORT','MEDICAL','OTHER')),
 CHECK(intensity_level IN ('NOT_RECORDED','LOW','MEDIUM','HIGH')),
 CHECK(focus_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_emotion_observation (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 observed_at DATETIME(3) NOT NULL,
 emotion_type VARCHAR(24) NOT NULL,
 intensity_level VARCHAR(24) NOT NULL,
 duration_minutes INT NULL,
 context_type VARCHAR(24) NOT NULL,
 description VARCHAR(2000) NULL,
 coping_method VARCHAR(1000) NULL,
 resolved BOOLEAN NOT NULL,
 source_type VARCHAR(32) NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,observed_at_utc DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__emotion_child(id,child_id),KEY idx_dev__emotion_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(emotion_type IN ('HAPPY','CALM','EXCITED','SAD','ANGRY','ANXIOUS','FRUSTRATED','FEARFUL','IRRITABLE','OTHER')),
 CHECK(intensity_level IN ('NOT_RECORDED','LOW','MEDIUM','HIGH')),
 CHECK(context_type IN ('HOME','SCHOOL','COURSE','SOCIAL','MEAL','BEDTIME','HOMEWORK','SPORT','MEDICAL','OTHER')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_social_observation (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 observed_at DATETIME(3) NOT NULL,
 context_type VARCHAR(24) NOT NULL,
 interaction_type VARCHAR(32) NOT NULL,
 peer_count INT NULL,
 engagement_level VARCHAR(24) NOT NULL,
 description VARCHAR(2000) NULL,
 positive BOOLEAN NOT NULL,
 source_type VARCHAR(32) NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,observed_at_utc DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__social_child(id,child_id),KEY idx_dev__social_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(context_type IN ('HOME','SCHOOL','COURSE','SOCIAL','MEAL','BEDTIME','HOMEWORK','SPORT','MEDICAL','OTHER')),
 CHECK(interaction_type IN ('INITIATED_INTERACTION','RESPONDED_INTERACTION','COOPERATIVE_PLAY','PARALLEL_PLAY','GROUP_ACTIVITY','CONFLICT','SHARING','HELPING','OTHER')),
 CHECK(engagement_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_school_profile (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 school_name VARCHAR(200) NOT NULL,
 grade_level VARCHAR(100) NOT NULL,
 class_name VARCHAR(100) NULL,
 school_year VARCHAR(100) NOT NULL,
 homeroom_teacher VARCHAR(100) NULL,
 start_date DATE NOT NULL,
 end_date DATE NULL,
 course_id BIGINT NULL,
 publish_to_timeline BOOLEAN NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__school_child(id,child_id),KEY idx_dev__school_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 FOREIGN KEY(course_id,child_id) REFERENCES course(id,child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_learning_profile (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 profile_date DATE NOT NULL,
 school_profile_id BIGINT NULL,
 learning_style_note VARCHAR(2000) NULL,
 homework_independence_level VARCHAR(24) NULL,
 attention_span_minutes INT NULL,
 reading_level_note VARCHAR(2000) NULL,
 learning_strength_note VARCHAR(2000) NULL,
 learning_challenge_note VARCHAR(2000) NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__learning_profile_child(id,child_id),KEY idx_dev__learning_profile_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 FOREIGN KEY(school_profile_id,child_id) REFERENCES child_school_profile(id,child_id),
 CHECK(homework_independence_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_learning_observation (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 observed_at DATETIME(3) NOT NULL,
 subject_id BIGINT NULL,
 course_id BIGINT NULL,
 activity_type VARCHAR(32) NOT NULL,
 duration_minutes INT NULL,
 focus_level VARCHAR(24) NOT NULL,
 independence_level VARCHAR(24) NOT NULL,
 completion_status VARCHAR(24) NOT NULL,
 difficulty_level VARCHAR(24) NULL,
 description VARCHAR(2000) NULL,
 source_type VARCHAR(32) NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,observed_at_utc DATETIME(3) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__learning_child(id,child_id),KEY idx_dev__learning_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 FOREIGN KEY(subject_id) REFERENCES subject_definition(id),
 FOREIGN KEY(course_id,child_id) REFERENCES course(id,child_id),
 CHECK(activity_type IN ('READING','WRITING','HOMEWORK','MATH_PRACTICE','MEMORIZATION','PROJECT','CREATIVE','MUSIC_PRACTICE','OTHER')),
 CHECK(focus_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD')),
 CHECK(independence_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(completion_status IN ('NOT_RECORDED','NOT_STARTED','IN_PROGRESS','COMPLETED','PARTIAL','NOT_COMPLETED')),
 CHECK(difficulty_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_subject_progress (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 subject_id BIGINT NOT NULL,
 record_date DATE NOT NULL,
 progress_level VARCHAR(24) NOT NULL,
 score_value DECIMAL(14,4) NULL,
 score_scale VARCHAR(100) NULL,
 raw_score_text VARCHAR(200) NULL,
 teacher_comment VARCHAR(2000) NULL,
 parent_comment VARCHAR(2000) NULL,
 source_type VARCHAR(32) NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__subject_progress_child(id,child_id),KEY idx_dev__subject_progress_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 FOREIGN KEY(subject_id) REFERENCES subject_definition(id),
 CHECK(progress_level IN ('NEEDS_SUPPORT','DEVELOPING','EXPECTED','GOOD','EXCELLENT','UNKNOWN')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_school_adaptation_record (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 school_profile_id BIGINT NULL,
 record_date DATE NOT NULL,
 attendance_status VARCHAR(24) NULL,
 school_willingness_level VARCHAR(24) NULL,
 peer_relationship_level VARCHAR(24) NULL,
 teacher_relationship_level VARCHAR(24) NULL,
 class_participation_level VARCHAR(24) NULL,
 homework_adaptation_level VARCHAR(24) NULL,
 overall_note VARCHAR(2000) NULL,
 source_type VARCHAR(32) NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__school_adaptation_child(id,child_id),KEY idx_dev__school_adaptation_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 FOREIGN KEY(school_profile_id,child_id) REFERENCES child_school_profile(id,child_id),
 CHECK(attendance_status IN ('NOT_RECORDED','PRESENT','ABSENT','PARTIAL','EXCUSED','OTHER')),
 CHECK(school_willingness_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(peer_relationship_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(teacher_relationship_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(class_participation_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(homework_adaptation_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_interest_strength (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 type VARCHAR(24) NOT NULL,
 category VARCHAR(24) NOT NULL,
 name VARCHAR(200) NOT NULL,
 interest_level VARCHAR(24) NULL,
 proficiency_level VARCHAR(200) NULL,
 started_date DATE NOT NULL,
 active BOOLEAN NOT NULL,
 description VARCHAR(2000) NULL,
 course_id BIGINT NULL,
 publish_to_timeline BOOLEAN NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__interest_child(id,child_id),KEY idx_dev__interest_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(type IN ('INTEREST','STRENGTH','TALENT','PREFERENCE')),
 CHECK(category IN ('SPORT','MUSIC','ART','READING','SCIENCE','MATH','LANGUAGE','BUILDING','CODING','SOCIAL','NATURE','OTHER')),
 CHECK(interest_level IN ('NOT_RECORDED','LOW','VARIABLE','NORMAL','GOOD','HIGH')),
 FOREIGN KEY(course_id,child_id) REFERENCES course(id,child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_development_assessment (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,
 assessment_date DATE NOT NULL,
 assessment_type VARCHAR(32) NOT NULL,
 assessment_name VARCHAR(200) NOT NULL,
 standard_code VARCHAR(100) NULL,
 standard_version VARCHAR(100) NULL,
 source_name VARCHAR(300) NOT NULL,
 source_url VARCHAR(2000) NULL,
 institution_name VARCHAR(200) NULL,
 professional_name VARCHAR(200) NULL,
 raw_score DECIMAL(14,4) NULL,
 standard_score DECIMAL(14,4) NULL,
 percentile DECIMAL(7,4) NULL,
 result_summary VARCHAR(4000) NULL,
 recommendation VARCHAR(4000) NULL,
 source_type VARCHAR(32) NOT NULL,
 medical_visit_id BIGINT NULL,
 physical_exam_id BIGINT NULL,
 next_followup_date DATE NULL,
 publish_to_timeline BOOLEAN NOT NULL,
 timezone VARCHAR(64) NOT NULL,record_date_local DATE NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_dev__assessment_child(id,child_id),KEY idx_dev__assessment_date(child_id,record_date_local,deleted),
 FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(assessment_type IN ('DEVELOPMENT','BEHAVIOR','LEARNING','SCHOOL_SCREENING','OTHER')),
 CHECK(source_type IN ('PARENT','GRANDPARENT','TEACHER','SCHOOL','DOCTOR','THERAPIST','PROFESSIONAL_ASSESSMENT','OTHER')),
 FOREIGN KEY(medical_visit_id,child_id) REFERENCES child_medical_visit(id,child_id),
 FOREIGN KEY(physical_exam_id,child_id) REFERENCES child_physical_exam(id,child_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE INDEX idx_milestone_history ON child_milestone_observation(child_id,milestone_id,observed_date,deleted);
CREATE INDEX idx_behavior_category ON child_behavior_observation(child_id,behavior_category,observed_at);
CREATE INDEX idx_subject_progress_history ON child_subject_progress(child_id,subject_id,record_date);
CREATE TABLE child_assessment_domain_score (
 id BIGINT NOT NULL PRIMARY KEY,assessment_id BIGINT NOT NULL,domain_id BIGINT NOT NULL,
 raw_score DECIMAL(14,4) NULL,standard_score DECIMAL(14,4) NULL,percentile DECIMAL(7,4) NULL,
 level_text VARCHAR(200) NULL,remark VARCHAR(2000) NULL,
 UNIQUE KEY uk_assessment_domain(assessment_id,domain_id),
 FOREIGN KEY(assessment_id) REFERENCES child_development_assessment(id),
 FOREIGN KEY(domain_id) REFERENCES development_domain_definition(id),
 CHECK(percentile IS NULL OR percentile BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE child_development_setting (
 child_id BIGINT NOT NULL PRIMARY KEY,reference_standard_id BIGINT NULL,
 reminders_enabled BOOLEAN NOT NULL DEFAULT FALSE,milestone_timeline_default BOOLEAN NOT NULL DEFAULT FALSE,
 minimum_observation_days INT NOT NULL DEFAULT 3,repeated_pattern_count INT NOT NULL DEFAULT 5,
 updated_by BIGINT NOT NULL,updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 FOREIGN KEY(child_id) REFERENCES child(id),FOREIGN KEY(reference_standard_id) REFERENCES development_reference_standard(id),
 CHECK(minimum_observation_days BETWEEN 1 AND 30),CHECK(repeated_pattern_count BETWEEN 2 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO development_domain_definition(id,domain_code,name_cn,sort_order) VALUES
(85000,'GROSS_MOTOR','大运动',0),
(85001,'FINE_MOTOR','精细运动',1),
(85002,'LANGUAGE','语言',2),
(85003,'COGNITIVE','认知',3),
(85004,'SOCIAL','社交',4),
(85005,'EMOTIONAL','情绪',5),
(85006,'SELF_CARE','自理',6),
(85007,'ADAPTIVE','适应',7),
(85008,'ATTENTION','注意力观察',8),
(85009,'EXECUTIVE_FUNCTION','执行功能观察',9),
(85010,'LEARNING','学习',10),
(85011,'SCHOOL_ADAPTATION','学校适应',11);
INSERT INTO subject_definition(id,subject_code,name_cn) VALUES
(85100,'CHINESE','语文'),
(85101,'MATH','数学'),
(85102,'ENGLISH','英语'),
(85103,'SCIENCE','科学'),
(85104,'ART','美术'),
(85105,'MUSIC','音乐'),
(85106,'PE','体育');
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES(85200,'DEVELOPMENT_STANDARD_MANAGE','管理发育领域、学科与来源版本');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(85201,1001,85200),(85202,1002,85200);
INSERT INTO schema_version(version,description) VALUES('V029','Development behavior learning school and assessment core');

-- V030: An unknown interest start is not an invented historical date.
ALTER TABLE child_interest_strength MODIFY started_date DATE NULL;
INSERT INTO schema_version(version,description) VALUES('V030','Allow unknown interest start date');

-- Notification delivery domain; not a replacement for business Alert/Task.
-- All notification timestamps are UTC, never server-local wall time.
CREATE TABLE notification_template (
 id BIGINT PRIMARY KEY, template_code VARCHAR(100) NOT NULL, category VARCHAR(32) NOT NULL,
 channel VARCHAR(24) NULL, title_template VARCHAR(300) NOT NULL, body_template VARCHAR(4000) NOT NULL,
 action_type VARCHAR(40) NULL, privacy_level VARCHAR(24) NOT NULL, locale VARCHAR(16) NOT NULL DEFAULT 'zh-CN',
 version INT NOT NULL, enabled BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_template(template_code,locale,version), CHECK(version>0),
 CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY')), CHECK(privacy_level IN ('PUBLIC','NORMAL','SENSITIVE','HIGHLY_SENSITIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification_event (
 id BIGINT PRIMARY KEY, event_type VARCHAR(100) NOT NULL, category VARCHAR(32) NOT NULL, level VARCHAR(16) NOT NULL,
 child_id BIGINT NULL, source_type VARCHAR(64) NOT NULL, source_id BIGINT NULL,
 template_code VARCHAR(100) NOT NULL, template_version INT NOT NULL, locale VARCHAR(16) NOT NULL,
 title VARCHAR(300) NOT NULL, content VARCHAR(4000) NOT NULL, privacy_level VARCHAR(24) NOT NULL,
 action_type VARCHAR(40) NOT NULL, action_target VARCHAR(300) NOT NULL, ack_alert_id BIGINT NULL,
 scheduled_at DATETIME(3) NOT NULL, expires_at DATETIME(3) NOT NULL, dedup_key VARCHAR(191) NOT NULL,
 aggregation_key VARCHAR(191) NULL, priority INT NOT NULL DEFAULT 0, status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NULL,
 UNIQUE KEY uk_notification_event_dedup(dedup_key), KEY idx_notification_event_due(status,scheduled_at),
 KEY idx_notification_event_category(category,created_at), KEY idx_notification_event_child(child_id,created_at),
 KEY idx_notification_event_source(source_type,source_id), KEY idx_notification_event_aggregation(aggregation_key),
 FOREIGN KEY(child_id) REFERENCES child(id), FOREIGN KEY(ack_alert_id) REFERENCES alert_event(id),
 CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY')), CHECK(level IN ('INFO','NOTICE','WARNING','CRITICAL')),
 CHECK(privacy_level IN ('PUBLIC','NORMAL','SENSITIVE','HIGHLY_SENSITIVE')),
 CHECK(status IN ('PENDING','PROCESSING','DISPATCHED','PARTIAL_SUCCESS','FAILED','CANCELLED','EXPIRED')),
 CHECK(expires_at>scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification_recipient (
 id BIGINT PRIMARY KEY, notification_event_id BIGINT NOT NULL, user_id BIGINT NOT NULL, child_id BIGINT NULL,
 recipient_role VARCHAR(32) NULL, recipient_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
 read_at DATETIME(3) NULL, acknowledged_at DATETIME(3) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_recipient(notification_event_id,user_id),
 KEY idx_notification_recipient_inbox(user_id,recipient_status,created_at),
 FOREIGN KEY(notification_event_id) REFERENCES notification_event(id) ON DELETE CASCADE,
 FOREIGN KEY(user_id) REFERENCES sys_user(id), FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(recipient_status IN ('PENDING','DELIVERED','READ','ACKNOWLEDGED','FAILED','SUPPRESSED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_push_subscription (
 id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, channel VARCHAR(24) NOT NULL DEFAULT 'WEB_PUSH',
 endpoint VARCHAR(2048) NOT NULL, endpoint_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 p256dh_key VARCHAR(128) NOT NULL, auth_key VARCHAR(64) NOT NULL,
 user_agent VARCHAR(500) NULL, device_name VARCHAR(100) NULL, browser_name VARCHAR(100) NULL, platform_name VARCHAR(100) NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE, last_success_at DATETIME(3) NULL,last_failure_at DATETIME(3) NULL,
 failure_count INT NOT NULL DEFAULT 0,created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),last_seen_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_push_endpoint(endpoint_hash), KEY idx_push_user(user_id,enabled),
 FOREIGN KEY(user_id) REFERENCES sys_user(id), CHECK(channel='WEB_PUSH')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification_delivery (
 id BIGINT PRIMARY KEY, notification_recipient_id BIGINT NOT NULL, channel VARCHAR(24) NOT NULL,
 subscription_id BIGINT NOT NULL DEFAULT 0, provider_code VARCHAR(64) NOT NULL,
 delivery_status VARCHAR(24) NOT NULL DEFAULT 'PENDING', attempt_count INT NOT NULL DEFAULT 0,
 next_attempt_at DATETIME(3) NOT NULL,last_attempt_at DATETIME(3) NULL,delivered_at DATETIME(3) NULL,
 claim_token CHAR(36) NULL,lease_until DATETIME(3) NULL,aggregation_group CHAR(64) NULL,
 failure_code VARCHAR(64) NULL,failure_message VARCHAR(200) NULL,external_message_id VARCHAR(200) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_delivery(notification_recipient_id,channel,subscription_id),
 KEY idx_notification_delivery_queue(delivery_status,next_attempt_at),
 KEY idx_notification_delivery_lease(delivery_status,lease_until),KEY idx_notification_delivery_group(aggregation_group,delivery_status),
 FOREIGN KEY(notification_recipient_id) REFERENCES notification_recipient(id) ON DELETE CASCADE,
 CHECK(channel IN ('IN_APP','WEB_PUSH','EMAIL','SMS','WECHAT','LARK','APP_PUSH')),
 CHECK(delivery_status IN ('PENDING','DEFERRED','SENDING','SENT','DELIVERED','FAILED','RETRYING','SUPPRESSED','EXPIRED','UNSUBSCRIBED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_notification_setting (
 user_id BIGINT PRIMARY KEY, notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,web_push_enabled BOOLEAN NOT NULL DEFAULT FALSE,
 quiet_hours_enabled BOOLEAN NOT NULL DEFAULT FALSE,quiet_start_time TIME NULL,quiet_end_time TIME NULL,
 timezone VARCHAR(64) NULL,critical_override_enabled BOOLEAN NOT NULL DEFAULT FALSE,warning_during_quiet BOOLEAN NOT NULL DEFAULT FALSE,
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_notification_preference (
 id BIGINT PRIMARY KEY,user_id BIGINT NOT NULL,category VARCHAR(32) NOT NULL,
 in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,web_push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
 quiet_hours_enabled BOOLEAN NULL,quiet_start_time TIME NULL,quiet_end_time TIME NULL,timezone VARCHAR(64) NULL,
 minimum_level VARCHAR(16) NOT NULL DEFAULT 'INFO',created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_preference(user_id,category), FOREIGN KEY(user_id) REFERENCES sys_user(id),CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_child_notification_preference (
 id BIGINT PRIMARY KEY,user_id BIGINT NOT NULL,child_id BIGINT NOT NULL,category VARCHAR(32) NOT NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE,web_push_enabled BOOLEAN NULL,minimum_level VARCHAR(16) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_child_notification_preference(user_id,child_id,category), FOREIGN KEY(user_id) REFERENCES sys_user(id),
 FOREIGN KEY(child_id) REFERENCES child(id), CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- Outbox bridge receipts avoid creating a parallel business reminder scheduler.
CREATE TABLE notification_bridge_cursor (
 bridge_code VARCHAR(64) PRIMARY KEY, last_id BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO notification_template(id,template_code,category,title_template,body_template,privacy_level,locale,version) VALUES
(86000,'BUSINESS_ALERT','GENERAL','{{title}}','{{content}}','NORMAL','zh-CN',1),
(86001,'PUSH_TEST','SYSTEM','浏览器通知测试','这是一条由你主动发起的测试通知。','NORMAL','zh-CN',1),
(86002,'TASK_AGGREGATE','TASK','待办事项提醒','你有 {{taskCount}} 项事项需要处理，请登录 children-assistantor 查看。','HIGHLY_SENSITIVE','zh-CN',1),
(86003,'PICKUP_UPDATE','PICKUP','接送状态更新','{{content}}','NORMAL','zh-CN',1);
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES
(86100,'NOTIFICATION_READ','查看通知投递与审计详情'),(86101,'NOTIFICATION_TEMPLATE_MANAGE','管理通知模板版本');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(86110,1001,86100),(86111,1001,86101),(86112,1002,86100),(86113,1002,86101);
INSERT INTO schema_version(version,description) VALUES('V031','Notification core event recipient delivery preference and browser subscriptions');
-- Notification DATETIME defaults must be UTC even when MySQL runs in a local timezone.
ALTER TABLE notification_template ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_event ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_recipient ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_push_subscription ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_delivery ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_notification_preference ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_child_notification_preference ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_notification_setting ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_push_subscription ALTER COLUMN last_seen_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_event MODIFY dedup_key VARCHAR(191) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL;
ALTER TABLE user_notification_preference ADD CONSTRAINT chk_notification_minimum_level CHECK (minimum_level IN ('INFO','NOTICE','WARNING','CRITICAL'));
ALTER TABLE user_child_notification_preference ADD CONSTRAINT chk_notification_child_minimum_level CHECK (minimum_level IS NULL OR minimum_level IN ('INFO','NOTICE','WARNING','CRITICAL'));
INSERT INTO schema_version(version,description) VALUES('V032','Notification UTC defaults and exact deduplication keys');
-- Reports are immutable presentation snapshots, never domain sources. All job timestamps are UTC.
CREATE TABLE report_template (
 id BIGINT PRIMARY KEY,template_code VARCHAR(64) NOT NULL,report_type VARCHAR(32) NOT NULL,locale VARCHAR(16) NOT NULL DEFAULT 'zh-CN',
 version INT NOT NULL,name VARCHAR(200) NOT NULL,enabled BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 UNIQUE KEY uk_report_template(template_code,locale,version),CHECK(version>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE report_template_section (
 id BIGINT PRIMARY KEY,report_template_id BIGINT NOT NULL,section_type VARCHAR(32) NOT NULL,section_order INT NOT NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE,title_template VARCHAR(200) NOT NULL,summary_template VARCHAR(1000) NULL,configuration_json JSON NULL,
 created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 UNIQUE KEY uk_report_template_section(report_template_id,section_type),FOREIGN KEY(report_template_id) REFERENCES report_template(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE child_report_setting (
 id BIGINT PRIMARY KEY,child_id BIGINT NOT NULL UNIQUE,daily_enabled BOOLEAN NOT NULL DEFAULT FALSE,daily_generate_time TIME NOT NULL DEFAULT '20:30:00',
 weekly_enabled BOOLEAN NOT NULL DEFAULT FALSE,week_start_day INT NOT NULL DEFAULT 1,weekly_generate_day INT NOT NULL DEFAULT 7,weekly_generate_time TIME NOT NULL DEFAULT '20:30:00',
 monthly_enabled BOOLEAN NOT NULL DEFAULT FALSE,monthly_generate_day INT NOT NULL DEFAULT 1,monthly_generate_time TIME NOT NULL DEFAULT '08:00:00',
 annual_enabled BOOLEAN NOT NULL DEFAULT FALSE,preferred_locale VARCHAR(16) NOT NULL DEFAULT 'zh-CN',timezone_override VARCHAR(64) NULL,
 notification_enabled BOOLEAN NOT NULL DEFAULT TRUE,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 FOREIGN KEY(child_id) REFERENCES child(id),CHECK(week_start_day BETWEEN 1 AND 7),CHECK(weekly_generate_day BETWEEN 1 AND 7),CHECK(monthly_generate_day BETWEEN 1 AND 28)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE child_report (
 id BIGINT PRIMARY KEY,child_id BIGINT NOT NULL,report_type VARCHAR(32) NOT NULL,title VARCHAR(300) NOT NULL,
 period_start DATE NOT NULL,period_end DATE NOT NULL,timezone VARCHAR(64) NOT NULL,generation_type VARCHAR(32) NOT NULL,
 template_code VARCHAR(64) NOT NULL,template_version INT NOT NULL,template_id BIGINT NOT NULL,
 report_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',data_coverage_percent DECIMAL(5,2) NULL,generated_at DATETIME(3) NULL,generated_by BIGINT NOT NULL,
 logical_report_key CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,revision_number INT NOT NULL,previous_report_id BIGINT NULL,
 requested_sections JSON NOT NULL,source_id BIGINT NULL,notify_enabled BOOLEAN NOT NULL DEFAULT TRUE,notification_sent BOOLEAN NOT NULL DEFAULT FALSE,
 error_code VARCHAR(64) NULL,error_message VARCHAR(300) NULL,status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted BOOLEAN NOT NULL DEFAULT FALSE,
 created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 UNIQUE KEY uk_report_revision(logical_report_key,revision_number),KEY idx_report_period(child_id,report_type,period_start),KEY idx_report_child(child_id,created_at),KEY idx_report_status(report_status,created_at),
 FOREIGN KEY(child_id) REFERENCES child(id),FOREIGN KEY(template_id) REFERENCES report_template(id),FOREIGN KEY(previous_report_id) REFERENCES child_report(id),
 CHECK(period_end>=period_start),CHECK(revision_number>0),CHECK(report_status IN ('PENDING','GENERATING','READY','PARTIAL','FAILED','ARCHIVED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE child_report_snapshot (
 id BIGINT PRIMARY KEY,report_id BIGINT NOT NULL UNIQUE,schema_version INT NOT NULL,data_version VARCHAR(64) NOT NULL,
 snapshot_hash CHAR(64) NOT NULL,snapshot_json JSON NOT NULL,generated_at DATETIME(3) NOT NULL,created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 FOREIGN KEY(report_id) REFERENCES child_report(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE child_report_section (
 id BIGINT PRIMARY KEY,report_id BIGINT NOT NULL,section_type VARCHAR(32) NOT NULL,section_order INT NOT NULL,title VARCHAR(200) NOT NULL,
 summary_text TEXT NULL,content_json JSON NOT NULL,data_coverage_percent DECIMAL(5,2) NULL,data_quality_level VARCHAR(24) NOT NULL,status VARCHAR(24) NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 UNIQUE KEY uk_report_section(report_id,section_type),KEY idx_report_section_order(report_id,section_order),FOREIGN KEY(report_id) REFERENCES child_report(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE report_generation_job (
 id BIGINT PRIMARY KEY,report_id BIGINT NOT NULL UNIQUE,job_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',attempt_count INT NOT NULL DEFAULT 0,
 next_attempt_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),claim_token CHAR(36) NULL,lease_until DATETIME(3) NULL,
 started_at DATETIME(3) NULL,completed_at DATETIME(3) NULL,error_code VARCHAR(64) NULL,error_message VARCHAR(300) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),updated_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),
 KEY idx_report_job(job_status,next_attempt_at),KEY idx_report_job_lease(job_status,lease_until),FOREIGN KEY(report_id) REFERENCES child_report(id),
 CHECK(job_status IN ('PENDING','RUNNING','SUCCESS','FAILED','RETRYING','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE report_artifact (
 id BIGINT PRIMARY KEY,report_id BIGINT NOT NULL,artifact_type VARCHAR(16) NOT NULL,permission_fingerprint CHAR(64) NOT NULL,
 storage_key VARCHAR(300) NOT NULL,mime_type VARCHAR(100) NOT NULL,file_size BIGINT NOT NULL,checksum CHAR(64) NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT (UTC_TIMESTAMP(3)),UNIQUE KEY uk_report_artifact(report_id,artifact_type,permission_fingerprint),
 FOREIGN KEY(report_id) REFERENCES child_report(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87000,'DAILY_V1','DAILY',1,'DAILY 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87001,'WEEKLY_V1','WEEKLY',1,'WEEKLY 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87002,'MONTHLY_V1','MONTHLY',1,'MONTHLY 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87003,'QUARTERLY_V1','QUARTERLY',1,'QUARTERLY 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87004,'ANNUAL_V1','ANNUAL',1,'ANNUAL 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87005,'CUSTOM_RANGE_V1','CUSTOM_RANGE',1,'CUSTOM_RANGE 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87006,'HEALTH_EPISODE_V1','HEALTH_EPISODE',1,'HEALTH_EPISODE 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87007,'MEDICAL_VISIT_V1','MEDICAL_VISIT',1,'MEDICAL_VISIT 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87008,'GROWTH_V1','GROWTH',1,'GROWTH 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87009,'NUTRITION_V1','NUTRITION',1,'NUTRITION 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87010,'SLEEP_V1','SLEEP',1,'SLEEP 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87011,'ACTIVITY_V1','ACTIVITY',1,'ACTIVITY 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87012,'PREVENTIVE_CARE_V1','PREVENTIVE_CARE',1,'PREVENTIVE_CARE 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87013,'DEVELOPMENT_V1','DEVELOPMENT',1,'DEVELOPMENT 确定性报告');
INSERT INTO report_template(id,template_code,report_type,version,name) VALUES(87014,'COMPREHENSIVE_V1','COMPREHENSIVE',1,'COMPREHENSIVE 确定性报告');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88000,87000,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88001,87000,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88002,87000,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88003,87000,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88004,87000,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88005,87000,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88006,87000,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88007,87000,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88008,87000,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88009,87000,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88010,87000,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88011,87000,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88012,87000,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88013,87000,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88014,87000,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88015,87000,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88016,87000,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88017,87000,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88018,87000,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88019,87000,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88020,87000,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88021,87000,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88022,87000,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88023,87000,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88100,87001,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88101,87001,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88102,87001,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88103,87001,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88104,87001,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88105,87001,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88106,87001,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88107,87001,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88108,87001,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88109,87001,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88110,87001,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88111,87001,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88112,87001,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88113,87001,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88114,87001,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88115,87001,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88116,87001,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88117,87001,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88118,87001,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88119,87001,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88120,87001,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88121,87001,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88122,87001,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88123,87001,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88200,87002,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88201,87002,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88202,87002,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88203,87002,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88204,87002,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88205,87002,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88206,87002,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88207,87002,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88208,87002,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88209,87002,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88210,87002,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88211,87002,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88212,87002,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88213,87002,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88214,87002,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88215,87002,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88216,87002,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88217,87002,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88218,87002,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88219,87002,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88220,87002,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88221,87002,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88222,87002,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88223,87002,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88300,87003,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88301,87003,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88302,87003,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88303,87003,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88304,87003,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88305,87003,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88306,87003,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88307,87003,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88308,87003,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88309,87003,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88310,87003,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88311,87003,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88312,87003,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88313,87003,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88314,87003,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88315,87003,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88316,87003,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88317,87003,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88318,87003,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88319,87003,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88320,87003,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88321,87003,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88322,87003,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88323,87003,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88400,87004,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88401,87004,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88402,87004,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88403,87004,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88404,87004,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88405,87004,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88406,87004,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88407,87004,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88408,87004,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88409,87004,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88410,87004,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88411,87004,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88412,87004,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88413,87004,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88414,87004,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88415,87004,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88416,87004,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88417,87004,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88418,87004,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88419,87004,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88420,87004,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88421,87004,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88422,87004,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88423,87004,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88500,87005,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88501,87005,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88502,87005,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88503,87005,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88504,87005,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88505,87005,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88506,87005,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88507,87005,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88508,87005,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88509,87005,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88510,87005,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88511,87005,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88512,87005,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88513,87005,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88514,87005,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88515,87005,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88516,87005,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88517,87005,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88518,87005,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88519,87005,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88520,87005,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88521,87005,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88522,87005,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88523,87005,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88600,87006,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88601,87006,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88602,87006,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88603,87006,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88604,87006,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88605,87006,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88606,87006,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88607,87006,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88608,87006,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88609,87006,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88610,87006,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88611,87006,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88612,87006,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88613,87006,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88614,87006,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88615,87006,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88616,87006,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88617,87006,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88618,87006,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88619,87006,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88620,87006,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88621,87006,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88622,87006,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88623,87006,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88700,87007,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88701,87007,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88702,87007,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88703,87007,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88704,87007,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88705,87007,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88706,87007,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88707,87007,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88708,87007,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88709,87007,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88710,87007,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88711,87007,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88712,87007,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88713,87007,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88714,87007,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88715,87007,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88716,87007,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88717,87007,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88718,87007,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88719,87007,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88720,87007,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88721,87007,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88722,87007,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88723,87007,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88800,87008,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88801,87008,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88802,87008,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88803,87008,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88804,87008,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88805,87008,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88806,87008,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88807,87008,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88808,87008,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88809,87008,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88810,87008,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88811,87008,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88812,87008,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88813,87008,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88814,87008,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88815,87008,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88816,87008,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88817,87008,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88818,87008,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88819,87008,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88820,87008,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88821,87008,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88822,87008,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88823,87008,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88900,87009,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88901,87009,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88902,87009,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88903,87009,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88904,87009,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88905,87009,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88906,87009,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88907,87009,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88908,87009,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88909,87009,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88910,87009,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88911,87009,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88912,87009,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88913,87009,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88914,87009,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88915,87009,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88916,87009,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88917,87009,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88918,87009,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88919,87009,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88920,87009,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88921,87009,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88922,87009,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(88923,87009,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89000,87010,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89001,87010,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89002,87010,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89003,87010,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89004,87010,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89005,87010,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89006,87010,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89007,87010,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89008,87010,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89009,87010,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89010,87010,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89011,87010,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89012,87010,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89013,87010,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89014,87010,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89015,87010,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89016,87010,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89017,87010,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89018,87010,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89019,87010,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89020,87010,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89021,87010,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89022,87010,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89023,87010,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89100,87011,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89101,87011,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89102,87011,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89103,87011,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89104,87011,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89105,87011,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89106,87011,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89107,87011,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89108,87011,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89109,87011,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89110,87011,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89111,87011,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89112,87011,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89113,87011,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89114,87011,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89115,87011,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89116,87011,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89117,87011,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89118,87011,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89119,87011,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89120,87011,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89121,87011,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89122,87011,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89123,87011,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89200,87012,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89201,87012,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89202,87012,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89203,87012,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89204,87012,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89205,87012,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89206,87012,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89207,87012,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89208,87012,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89209,87012,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89210,87012,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89211,87012,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89212,87012,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89213,87012,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89214,87012,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89215,87012,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89216,87012,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89217,87012,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89218,87012,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89219,87012,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89220,87012,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89221,87012,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89222,87012,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89223,87012,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89300,87013,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89301,87013,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89302,87013,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89303,87013,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89304,87013,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89305,87013,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89306,87013,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89307,87013,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89308,87013,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89309,87013,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89310,87013,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89311,87013,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89312,87013,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89313,87013,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89314,87013,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89315,87013,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89316,87013,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89317,87013,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89318,87013,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89319,87013,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89320,87013,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89321,87013,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89322,87013,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89323,87013,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89400,87014,'OVERVIEW',0,'OVERVIEW','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89401,87014,'GROWTH',1,'GROWTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89402,87014,'NUTRITION',2,'NUTRITION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89403,87014,'MEALS',3,'MEALS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89404,87014,'SLEEP',4,'SLEEP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89405,87014,'ACTIVITY',5,'ACTIVITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89406,87014,'SCREEN',6,'SCREEN','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89407,87014,'HEALTH',7,'HEALTH','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89408,87014,'MEDICAL',8,'MEDICAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89409,87014,'MEDICATION',9,'MEDICATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89410,87014,'PREVENTIVE',10,'PREVENTIVE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89411,87014,'VACCINATION',11,'VACCINATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89412,87014,'VISION',12,'VISION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89413,87014,'DENTAL',13,'DENTAL','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89414,87014,'DEVELOPMENT',14,'DEVELOPMENT','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89415,87014,'BEHAVIOR',15,'BEHAVIOR','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89416,87014,'LEARNING',16,'LEARNING','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89417,87014,'COURSE',17,'COURSE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89418,87014,'PICKUP',18,'PICKUP','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89419,87014,'ALERTS',19,'ALERTS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89420,87014,'TASKS',20,'TASKS','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89421,87014,'TIMELINE',21,'TIMELINE','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89422,87014,'DATA_QUALITY',22,'DATA_QUALITY','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO report_template_section(id,report_template_id,section_type,section_order,title_template,summary_template) VALUES(89423,87014,'RECOMMENDATION',23,'RECOMMENDATION','记录样本：{{sampleCount}}；{{coverageText}}。');
INSERT INTO notification_template(id,template_code,category,title_template,body_template,privacy_level,locale,version) VALUES(87999,'REPORT_READY','REPORT','成长报告已生成','一份新的成长报告已准备好，请登录查看。','HIGHLY_SENSITIVE','zh-CN',1);
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES(89900,'REPORT_ADMIN_READ','查看报告任务'),(89901,'REPORT_TEMPLATE_MANAGE','管理报告模板'),(89902,'REPORT_BODY_READ','审计查看报告正文');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(89910,1001,89900),(89911,1001,89901),(89912,1001,89902),(89913,1002,89900),(89914,1002,89901);
INSERT INTO schema_version(version,description) VALUES('V033','Reports immutable snapshots revisions jobs templates and artifacts');

-- Restore V016 system names imported with the MySQL latin1 client charset.
-- Match the exact corrupted bytes so correct names and custom edits are preserved.
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE nutrient_definition AS nutrient
JOIN (
    SELECT 1600000000000000001 AS id, 'ENERGY_KCAL' AS code, '能量' AS correct_name
    UNION ALL SELECT 1600000000000000002 AS id, 'PROTEIN_G' AS code, '蛋白质' AS correct_name
    UNION ALL SELECT 1600000000000000003 AS id, 'FAT_G' AS code, '脂肪' AS correct_name
    UNION ALL SELECT 1600000000000000004 AS id, 'CARBOHYDRATE_G' AS code, '碳水化合物' AS correct_name
    UNION ALL SELECT 1600000000000000005 AS id, 'DIETARY_FIBER_G' AS code, '膳食纤维' AS correct_name
    UNION ALL SELECT 1600000000000000006 AS id, 'TOTAL_SUGAR_G' AS code, '总糖' AS correct_name
    UNION ALL SELECT 1600000000000000007 AS id, 'ADDED_SUGAR_G' AS code, '添加糖' AS correct_name
    UNION ALL SELECT 1600000000000000008 AS id, 'CALCIUM_MG' AS code, '钙' AS correct_name
    UNION ALL SELECT 1600000000000000009 AS id, 'IRON_MG' AS code, '铁' AS correct_name
    UNION ALL SELECT 1600000000000000010 AS id, 'ZINC_MG' AS code, '锌' AS correct_name
    UNION ALL SELECT 1600000000000000011 AS id, 'IODINE_UG' AS code, '碘' AS correct_name
    UNION ALL SELECT 1600000000000000012 AS id, 'MAGNESIUM_MG' AS code, '镁' AS correct_name
    UNION ALL SELECT 1600000000000000013 AS id, 'PHOSPHORUS_MG' AS code, '磷' AS correct_name
    UNION ALL SELECT 1600000000000000014 AS id, 'POTASSIUM_MG' AS code, '钾' AS correct_name
    UNION ALL SELECT 1600000000000000015 AS id, 'SODIUM_MG' AS code, '钠' AS correct_name
    UNION ALL SELECT 1600000000000000016 AS id, 'SELENIUM_UG' AS code, '硒' AS correct_name
    UNION ALL SELECT 1600000000000000017 AS id, 'VITAMIN_A_UG_RAE' AS code, '维生素A' AS correct_name
    UNION ALL SELECT 1600000000000000018 AS id, 'VITAMIN_D_UG' AS code, '维生素D' AS correct_name
    UNION ALL SELECT 1600000000000000019 AS id, 'VITAMIN_E_MG' AS code, '维生素E' AS correct_name
    UNION ALL SELECT 1600000000000000020 AS id, 'VITAMIN_K_UG' AS code, '维生素K' AS correct_name
    UNION ALL SELECT 1600000000000000021 AS id, 'VITAMIN_B1_MG' AS code, '维生素B1' AS correct_name
    UNION ALL SELECT 1600000000000000022 AS id, 'VITAMIN_B2_MG' AS code, '维生素B2' AS correct_name
    UNION ALL SELECT 1600000000000000023 AS id, 'VITAMIN_B6_MG' AS code, '维生素B6' AS correct_name
    UNION ALL SELECT 1600000000000000024 AS id, 'VITAMIN_B12_UG' AS code, '维生素B12' AS correct_name
    UNION ALL SELECT 1600000000000000025 AS id, 'FOLATE_UG' AS code, '叶酸' AS correct_name
    UNION ALL SELECT 1600000000000000026 AS id, 'VITAMIN_C_MG' AS code, '维生素C' AS correct_name
) AS seed ON seed.id = nutrient.id AND seed.code = nutrient.nutrient_code
SET nutrient.nutrient_name_cn = seed.correct_name
WHERE BINARY nutrient.nutrient_name_cn =
    BINARY CONVERT(CONVERT(CAST(seed.correct_name AS BINARY) USING latin1) USING utf8mb4);

INSERT INTO schema_version(version, description)
VALUES ('V034', 'Repair UTF-8 nutrient seed labels')
ON DUPLICATE KEY UPDATE version = 'V034';
COMMIT;

-- Restore only V020 activity labels with the exact latin1-to-UTF-8 corruption.
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE activity_type_definition AS activity
JOIN (
    SELECT 81201 AS id, 'WALKING' AS code, '步行' AS correct_name
    UNION ALL SELECT 81202 AS id, 'RUNNING' AS code, '跑步' AS correct_name
    UNION ALL SELECT 81203 AS id, 'CYCLING' AS code, '骑行' AS correct_name
    UNION ALL SELECT 81204 AS id, 'FOOTBALL' AS code, '足球' AS correct_name
    UNION ALL SELECT 81205 AS id, 'BASKETBALL' AS code, '篮球' AS correct_name
    UNION ALL SELECT 81206 AS id, 'BADMINTON' AS code, '羽毛球' AS correct_name
    UNION ALL SELECT 81207 AS id, 'TABLE_TENNIS' AS code, '乒乓球' AS correct_name
    UNION ALL SELECT 81208 AS id, 'TENNIS' AS code, '网球' AS correct_name
    UNION ALL SELECT 81209 AS id, 'SWIMMING' AS code, '游泳' AS correct_name
    UNION ALL SELECT 81210 AS id, 'JUMP_ROPE' AS code, '跳绳' AS correct_name
    UNION ALL SELECT 81211 AS id, 'DANCE' AS code, '舞蹈' AS correct_name
    UNION ALL SELECT 81212 AS id, 'GYMNASTICS' AS code, '体操' AS correct_name
    UNION ALL SELECT 81213 AS id, 'MARTIAL_ARTS' AS code, '武术' AS correct_name
    UNION ALL SELECT 81214 AS id, 'PLAYGROUND' AS code, '游乐场活动' AS correct_name
    UNION ALL SELECT 81215 AS id, 'PE_CLASS' AS code, '体育课' AS correct_name
    UNION ALL SELECT 81216 AS id, 'HIKING' AS code, '徒步' AS correct_name
    UNION ALL SELECT 81217 AS id, 'FREE_PLAY' AS code, '自由玩耍' AS correct_name
    UNION ALL SELECT 81218 AS id, 'OUTDOOR_GENERAL' AS code, '普通户外活动' AS correct_name
    UNION ALL SELECT 81219 AS id, 'OTHER' AS code, '其他活动' AS correct_name
) AS seed ON seed.id = activity.id AND seed.code = activity.activity_code
SET activity.name_cn = seed.correct_name
WHERE BINARY activity.name_cn =
    BINARY CONVERT(CONVERT(CAST(seed.correct_name AS BINARY) USING latin1) USING utf8mb4);

INSERT INTO schema_version(version, description)
VALUES ('V035', 'Repair UTF-8 activity seed labels')
ON DUPLICATE KEY UPDATE version = 'V035';
COMMIT;

INSERT INTO schema_version(version, description) VALUES ('V036', 'Recipe meal and location labels') ON DUPLICATE KEY UPDATE version = 'V036';

SET NAMES utf8mb4;
START TRANSACTION;
UPDATE allergen_definition SET name_cn='牛奶' WHERE allergen_code='MILK' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('牛奶' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='MILK' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='蛋' WHERE allergen_code='EGG' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('蛋' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='EGG' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='花生' WHERE allergen_code='PEANUT' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('花生' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='PEANUT' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='树坚果' WHERE allergen_code='TREE_NUT' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('树坚果' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='TREE_NUT' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='大豆' WHERE allergen_code='SOY' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('大豆' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='SOY' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='小麦' WHERE allergen_code='WHEAT' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('小麦' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='WHEAT' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='鱼' WHERE allergen_code='FISH' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('鱼' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='FISH' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='甲壳类/贝类' WHERE allergen_code='SHELLFISH' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('甲壳类/贝类' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='SHELLFISH' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='芝麻' WHERE allergen_code='SESAME' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('芝麻' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='SESAME' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET name_cn='其他' WHERE allergen_code='OTHER' AND BINARY name_cn=BINARY CONVERT(CONVERT(CAST('其他' AS BINARY) USING latin1) USING utf8mb4);
UPDATE allergen_definition SET description='标准化过敏原定义' WHERE allergen_code='OTHER' AND BINARY description=BINARY CONVERT(CONVERT(CAST('标准化过敏原定义' AS BINARY) USING latin1) USING utf8mb4);
INSERT INTO schema_version(version, description) VALUES ('V037','Repair allergen seed encoding') ON DUPLICATE KEY UPDATE version='V037';
COMMIT;


-- V038: Scoped Agent API keys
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
CREATE TABLE child_alert_route (
 child_id BIGINT NOT NULL PRIMARY KEY,
 delivery_mode VARCHAR(12) NOT NULL,
 platform VARCHAR(10) NOT NULL,
 minimum_level VARCHAR(10) NOT NULL,
 hook_cipher TEXT NULL,
 secret_cipher TEXT NULL,
 CONSTRAINT fk_child_alert_route_child FOREIGN KEY(child_id) REFERENCES child(id) ON DELETE CASCADE
);
INSERT INTO schema_version(version,description) VALUES('V039','Child owner group alert settings');
CREATE TABLE child_command_bot (
 child_id BIGINT PRIMARY KEY, FOREIGN KEY(child_id) REFERENCES child(id) ON DELETE CASCADE,
 enabled BOOLEAN NOT NULL,
 platform VARCHAR(10) NOT NULL,
 app_id VARCHAR(100) NOT NULL,
 secret_cipher TEXT NOT NULL,
 token_cipher TEXT NOT NULL,
 chat_ids TEXT NOT NULL
);
CREATE TABLE child_command_member (
 child_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 open_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin,
 code_hash CHAR(64),
 expires_at DATETIME,
 PRIMARY KEY(child_id,user_id),
 UNIQUE KEY uq_command_identity(child_id,open_id),
 FOREIGN KEY(child_id) REFERENCES child_command_bot(child_id) ON DELETE CASCADE
);
CREATE TABLE child_command_event (
 child_id BIGINT NOT NULL,
 event_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 received_at DATETIME NOT NULL,
 reply_text TEXT,
 delivered BOOLEAN NOT NULL DEFAULT FALSE,
 PRIMARY KEY(child_id,event_id),
 KEY idx_command_received(received_at),
 FOREIGN KEY(child_id) REFERENCES child_command_bot(child_id) ON DELETE CASCADE
);
INSERT INTO schema_version(version,description) VALUES('V040','Child scoped application command bots');
ALTER TABLE child_alert_route ADD COLUMN app_chat_id VARCHAR(104) NULL;
INSERT INTO schema_version(version,description) VALUES('V041','Send child alerts to an authorized application bot chat');
ALTER TABLE food_item ADD COLUMN owner_child_id BIGINT NULL,
    ADD INDEX idx_food_owner_name (owner_child_id, name_cn);
INSERT INTO schema_version(version,description) VALUES('V042','Child-scoped custom foods');

ALTER TABLE auth_api_key MODIFY scopes TEXT NOT NULL COMMENT 'Explicit scope codes and method/path grants',
 MODIFY child_ids TEXT NOT NULL COMMENT 'Comma-separated child IDs, or * for explicitly granted account scope';
INSERT INTO schema_version(version,description) VALUES('V043','Categorized Agent business API grants');
CREATE TABLE meal_composition_template (
 meal_type VARCHAR(20) NOT NULL,
 slot_order INT NOT NULL,
 recipe_type VARCHAR(32) NOT NULL,
 PRIMARY KEY(meal_type,slot_order,recipe_type)
);
INSERT INTO meal_composition_template VALUES
 ('BREAKFAST',1,'STAPLE'),('BREAKFAST',1,'BREAKFAST'),('BREAKFAST',2,'MAIN_DISH'),
 ('LUNCH',1,'STAPLE'),('LUNCH',2,'MAIN_DISH'),('LUNCH',3,'SIDE_DISH'),
 ('DINNER',1,'STAPLE'),('DINNER',2,'MAIN_DISH'),('DINNER',3,'SIDE_DISH');
ALTER TABLE child_meal_plan_meal ADD source_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
 ADD locked BOOLEAN NOT NULL DEFAULT FALSE, ADD locked_at DATETIME NULL, ADD locked_by BIGINT NULL;
UPDATE child_meal_plan_meal m SET source_type='AUTO_GENERATED'
 WHERE EXISTS(SELECT 1 FROM child_meal_plan_item i WHERE i.meal_plan_meal_id=m.id AND i.deleted=0)
 AND NOT EXISTS(SELECT 1 FROM child_meal_plan_item i WHERE i.meal_plan_meal_id=m.id AND i.deleted=0 AND i.item_source<>'AUTO_GENERATED');
CREATE TABLE recipe_alias(recipe_id BIGINT NOT NULL,alias_name VARCHAR(200) NOT NULL,
 PRIMARY KEY(recipe_id,alias_name), KEY idx_recipe_alias_name(alias_name));
CREATE TABLE meal_plan_operation(child_id BIGINT NOT NULL,user_id BIGINT NOT NULL,operation VARCHAR(20) NOT NULL,
 request_key VARCHAR(160) COLLATE utf8mb4_bin NOT NULL,request_hash CHAR(64) NOT NULL,result_json JSON NOT NULL,
 PRIMARY KEY(child_id,user_id,operation,request_key)) DEFAULT CHARSET=utf8mb4;
ALTER TABLE recipe_ingredient ADD ingredient_role VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN';
ALTER TABLE food_item ADD planning_group VARCHAR(32) NULL;
ALTER TABLE child_meal_plan_setting ADD composition_settings JSON NULL;
CREATE TABLE recipe_meal_type(recipe_id BIGINT NOT NULL,meal_type VARCHAR(24) NOT NULL,PRIMARY KEY(recipe_id,meal_type));
CREATE TABLE recipe_dish_role(recipe_id BIGINT NOT NULL,dish_role VARCHAR(24) NOT NULL,PRIMARY KEY(recipe_id,dish_role));
ALTER TABLE recipe ADD ingredients_complete BOOLEAN NULL;
INSERT INTO schema_version(version,description) VALUES('V044','Recipe-based meal composition');
