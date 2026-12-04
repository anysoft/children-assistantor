-- Unified private health attachment metadata, shared with Medical Visit.
CREATE TABLE child_health_attachment (
 id BIGINT NOT NULL PRIMARY KEY,child_id BIGINT NOT NULL,owner_type VARCHAR(32) NOT NULL,owner_id BIGINT NOT NULL,
 storage_key VARCHAR(36) NOT NULL,original_name VARCHAR(200) NOT NULL,media_type VARCHAR(100) NOT NULL,byte_size BIGINT NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',deleted TINYINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT NOT NULL,updated_by BIGINT NOT NULL,
 UNIQUE KEY uk_health_attachment_key(storage_key),KEY idx_health_attachment_owner(child_id,owner_type,owner_id,deleted),
 CONSTRAINT fk_health_attachment_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT chk_health_attachment_size CHECK(byte_size BETWEEN 1 AND 10485760)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO schema_version(version,description) VALUES('V028','Shared authorized private health attachments');

