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
