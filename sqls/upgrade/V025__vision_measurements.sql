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

