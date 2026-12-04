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

