ALTER TABLE food_item ADD COLUMN owner_child_id BIGINT NULL,
    ADD INDEX idx_food_owner_name (owner_child_id, name_cn);
INSERT INTO schema_version(version,description) VALUES('V042','Child-scoped custom foods');
