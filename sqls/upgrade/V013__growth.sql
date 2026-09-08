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
