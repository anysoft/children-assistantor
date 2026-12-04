-- Notification DATETIME defaults must be UTC even when MySQL runs in a local timezone.
ALTER TABLE notification_template ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_event ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_recipient ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_push_subscription ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_delivery ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_notification_preference ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_child_notification_preference ALTER COLUMN created_at SET DEFAULT (UTC_TIMESTAMP(3)), ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_notification_setting ALTER COLUMN updated_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE user_push_subscription ALTER COLUMN last_seen_at SET DEFAULT (UTC_TIMESTAMP(3));
ALTER TABLE notification_event MODIFY dedup_key VARCHAR(191) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL;
ALTER TABLE user_notification_preference ADD CONSTRAINT chk_notification_minimum_level CHECK (minimum_level IN ('INFO','NOTICE','WARNING','CRITICAL'));
ALTER TABLE user_child_notification_preference ADD CONSTRAINT chk_notification_child_minimum_level CHECK (minimum_level IS NULL OR minimum_level IN ('INFO','NOTICE','WARNING','CRITICAL'));
INSERT INTO schema_version(version,description) VALUES('V032','Notification UTC defaults and exact deduplication keys');
