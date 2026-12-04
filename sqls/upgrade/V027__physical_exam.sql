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

