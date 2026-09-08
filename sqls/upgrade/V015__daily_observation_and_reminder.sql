-- Preserve unknown observations; false means the family explicitly observed absence.
ALTER TABLE child_daily_record
 MODIFY has_symptom TINYINT(1) NULL DEFAULT NULL,
 MODIFY has_fever TINYINT(1) NULL DEFAULT NULL;
-- Existing false values are retained: historical intent cannot be inferred safely.
CREATE INDEX idx_daily_template_reminder ON child_daily_task_template(reminder_enabled,enabled,status,id);
INSERT INTO schema_version(version,description) VALUES('V015','Unknown observations and bounded task reminder scan');
