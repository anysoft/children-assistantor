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
