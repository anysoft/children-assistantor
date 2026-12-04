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
