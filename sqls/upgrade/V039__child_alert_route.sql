CREATE TABLE child_alert_route (
 child_id BIGINT NOT NULL PRIMARY KEY,
 delivery_mode VARCHAR(12) NOT NULL,
 platform VARCHAR(10) NOT NULL,
 minimum_level VARCHAR(10) NOT NULL,
 hook_cipher TEXT NULL,
 secret_cipher TEXT NULL
);
INSERT INTO schema_version(version,description) VALUES('V039','Child owner group alert settings');
