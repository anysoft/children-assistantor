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
