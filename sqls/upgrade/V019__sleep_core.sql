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

