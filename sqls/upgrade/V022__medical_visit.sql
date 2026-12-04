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
