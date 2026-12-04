ALTER TABLE child_alert_route ADD COLUMN app_chat_id VARCHAR(104) NULL;
INSERT INTO schema_version(version,description) VALUES('V041','Send child alerts to an authorized application bot chat');
