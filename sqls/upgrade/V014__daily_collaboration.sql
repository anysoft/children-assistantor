ALTER TABLE child_daily_record ADD evening_snack_status VARCHAR(20) NOT NULL DEFAULT 'NOT_RECORDED';
ALTER TABLE child_daily_task_template ADD reminder_enabled TINYINT(1) NOT NULL DEFAULT 0,ADD reminder_time TIME NULL,ADD KEY idx_daily_template_scheduler(enabled,status,id);
ALTER TABLE child_daily_task ADD completed_by BIGINT NULL,ADD completion_mode VARCHAR(16) NULL,ADD UNIQUE KEY uk_daily_task_template_date(template_id,task_date);
ALTER TABLE child_daily_setting ADD daily_checkin_reminder_enabled TINYINT(1) NOT NULL DEFAULT 1,ADD task_auto_generate_enabled TINYINT(1) NOT NULL DEFAULT 1,ADD timezone_override VARCHAR(64) NULL,ADD KEY idx_daily_reminder_scheduler(daily_checkin_enabled,daily_checkin_reminder_enabled,missing_data_alert_enabled,status,id);
UPDATE child_daily_setting SET timezone_override=timezone WHERE timezone IS NOT NULL AND timezone<>'';
UPDATE child_daily_setting SET timezone=NULL;
INSERT INTO schema_version(version,description) VALUES('V014','daily evaluation collaboration and scheduler');
