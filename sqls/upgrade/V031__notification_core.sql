-- Notification delivery domain; not a replacement for business Alert/Task.
-- All notification timestamps are UTC, never server-local wall time.
CREATE TABLE notification_template (
 id BIGINT PRIMARY KEY, template_code VARCHAR(100) NOT NULL, category VARCHAR(32) NOT NULL,
 channel VARCHAR(24) NULL, title_template VARCHAR(300) NOT NULL, body_template VARCHAR(4000) NOT NULL,
 action_type VARCHAR(40) NULL, privacy_level VARCHAR(24) NOT NULL, locale VARCHAR(16) NOT NULL DEFAULT 'zh-CN',
 version INT NOT NULL, enabled BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_template(template_code,locale,version), CHECK(version>0),
 CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY')), CHECK(privacy_level IN ('PUBLIC','NORMAL','SENSITIVE','HIGHLY_SENSITIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification_event (
 id BIGINT PRIMARY KEY, event_type VARCHAR(100) NOT NULL, category VARCHAR(32) NOT NULL, level VARCHAR(16) NOT NULL,
 child_id BIGINT NULL, source_type VARCHAR(64) NOT NULL, source_id BIGINT NULL,
 template_code VARCHAR(100) NOT NULL, template_version INT NOT NULL, locale VARCHAR(16) NOT NULL,
 title VARCHAR(300) NOT NULL, content VARCHAR(4000) NOT NULL, privacy_level VARCHAR(24) NOT NULL,
 action_type VARCHAR(40) NOT NULL, action_target VARCHAR(300) NOT NULL, ack_alert_id BIGINT NULL,
 scheduled_at DATETIME(3) NOT NULL, expires_at DATETIME(3) NOT NULL, dedup_key VARCHAR(191) NOT NULL,
 aggregation_key VARCHAR(191) NULL, priority INT NOT NULL DEFAULT 0, status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NULL,
 UNIQUE KEY uk_notification_event_dedup(dedup_key), KEY idx_notification_event_due(status,scheduled_at),
 KEY idx_notification_event_category(category,created_at), KEY idx_notification_event_child(child_id,created_at),
 KEY idx_notification_event_source(source_type,source_id), KEY idx_notification_event_aggregation(aggregation_key),
 FOREIGN KEY(child_id) REFERENCES child(id), FOREIGN KEY(ack_alert_id) REFERENCES alert_event(id),
 CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY')), CHECK(level IN ('INFO','NOTICE','WARNING','CRITICAL')),
 CHECK(privacy_level IN ('PUBLIC','NORMAL','SENSITIVE','HIGHLY_SENSITIVE')),
 CHECK(status IN ('PENDING','PROCESSING','DISPATCHED','PARTIAL_SUCCESS','FAILED','CANCELLED','EXPIRED')),
 CHECK(expires_at>scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification_recipient (
 id BIGINT PRIMARY KEY, notification_event_id BIGINT NOT NULL, user_id BIGINT NOT NULL, child_id BIGINT NULL,
 recipient_role VARCHAR(32) NULL, recipient_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
 read_at DATETIME(3) NULL, acknowledged_at DATETIME(3) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_recipient(notification_event_id,user_id),
 KEY idx_notification_recipient_inbox(user_id,recipient_status,created_at),
 FOREIGN KEY(notification_event_id) REFERENCES notification_event(id) ON DELETE CASCADE,
 FOREIGN KEY(user_id) REFERENCES sys_user(id), FOREIGN KEY(child_id) REFERENCES child(id),
 CHECK(recipient_status IN ('PENDING','DELIVERED','READ','ACKNOWLEDGED','FAILED','SUPPRESSED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_push_subscription (
 id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, channel VARCHAR(24) NOT NULL DEFAULT 'WEB_PUSH',
 endpoint VARCHAR(2048) NOT NULL, endpoint_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 p256dh_key VARCHAR(128) NOT NULL, auth_key VARCHAR(64) NOT NULL,
 user_agent VARCHAR(500) NULL, device_name VARCHAR(100) NULL, browser_name VARCHAR(100) NULL, platform_name VARCHAR(100) NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE, last_success_at DATETIME(3) NULL,last_failure_at DATETIME(3) NULL,
 failure_count INT NOT NULL DEFAULT 0,created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),last_seen_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_push_endpoint(endpoint_hash), KEY idx_push_user(user_id,enabled),
 FOREIGN KEY(user_id) REFERENCES sys_user(id), CHECK(channel='WEB_PUSH')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification_delivery (
 id BIGINT PRIMARY KEY, notification_recipient_id BIGINT NOT NULL, channel VARCHAR(24) NOT NULL,
 subscription_id BIGINT NOT NULL DEFAULT 0, provider_code VARCHAR(64) NOT NULL,
 delivery_status VARCHAR(24) NOT NULL DEFAULT 'PENDING', attempt_count INT NOT NULL DEFAULT 0,
 next_attempt_at DATETIME(3) NOT NULL,last_attempt_at DATETIME(3) NULL,delivered_at DATETIME(3) NULL,
 claim_token CHAR(36) NULL,lease_until DATETIME(3) NULL,aggregation_group CHAR(64) NULL,
 failure_code VARCHAR(64) NULL,failure_message VARCHAR(200) NULL,external_message_id VARCHAR(200) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_delivery(notification_recipient_id,channel,subscription_id),
 KEY idx_notification_delivery_queue(delivery_status,next_attempt_at),
 KEY idx_notification_delivery_lease(delivery_status,lease_until),KEY idx_notification_delivery_group(aggregation_group,delivery_status),
 FOREIGN KEY(notification_recipient_id) REFERENCES notification_recipient(id) ON DELETE CASCADE,
 CHECK(channel IN ('IN_APP','WEB_PUSH','EMAIL','SMS','WECHAT','LARK','APP_PUSH')),
 CHECK(delivery_status IN ('PENDING','DEFERRED','SENDING','SENT','DELIVERED','FAILED','RETRYING','SUPPRESSED','EXPIRED','UNSUBSCRIBED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_notification_setting (
 user_id BIGINT PRIMARY KEY, notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,web_push_enabled BOOLEAN NOT NULL DEFAULT FALSE,
 quiet_hours_enabled BOOLEAN NOT NULL DEFAULT FALSE,quiet_start_time TIME NULL,quiet_end_time TIME NULL,
 timezone VARCHAR(64) NULL,critical_override_enabled BOOLEAN NOT NULL DEFAULT FALSE,warning_during_quiet BOOLEAN NOT NULL DEFAULT FALSE,
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_notification_preference (
 id BIGINT PRIMARY KEY,user_id BIGINT NOT NULL,category VARCHAR(32) NOT NULL,
 in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,web_push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
 quiet_hours_enabled BOOLEAN NULL,quiet_start_time TIME NULL,quiet_end_time TIME NULL,timezone VARCHAR(64) NULL,
 minimum_level VARCHAR(16) NOT NULL DEFAULT 'INFO',created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_notification_preference(user_id,category), FOREIGN KEY(user_id) REFERENCES sys_user(id),CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE user_child_notification_preference (
 id BIGINT PRIMARY KEY,user_id BIGINT NOT NULL,child_id BIGINT NOT NULL,category VARCHAR(32) NOT NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE,web_push_enabled BOOLEAN NULL,minimum_level VARCHAR(16) NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uk_child_notification_preference(user_id,child_id,category), FOREIGN KEY(user_id) REFERENCES sys_user(id),
 FOREIGN KEY(child_id) REFERENCES child(id), CHECK(category IN ('GENERAL','COURSE','PICKUP','DAILY','TASK','GROWTH','NUTRITION','SLEEP','ACTIVITY','HEALTH','MEDICAL','MEDICATION','VACCINE','VISION','DENTAL','PHYSICAL_EXAM','DEVELOPMENT','LEARNING','REPORT','SYSTEM','SECURITY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- Outbox bridge receipts avoid creating a parallel business reminder scheduler.
CREATE TABLE notification_bridge_cursor (
 bridge_code VARCHAR(64) PRIMARY KEY, last_id BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO notification_template(id,template_code,category,title_template,body_template,privacy_level,locale,version) VALUES
(86000,'BUSINESS_ALERT','GENERAL','{{title}}','{{content}}','NORMAL','zh-CN',1),
(86001,'PUSH_TEST','SYSTEM','浏览器通知测试','这是一条由你主动发起的测试通知。','NORMAL','zh-CN',1),
(86002,'TASK_AGGREGATE','TASK','待办事项提醒','你有 {{taskCount}} 项事项需要处理，请登录 children-assistantor 查看。','HIGHLY_SENSITIVE','zh-CN',1),
(86003,'PICKUP_UPDATE','PICKUP','接送状态更新','{{content}}','NORMAL','zh-CN',1);
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES
(86100,'NOTIFICATION_READ','查看通知投递与审计详情'),(86101,'NOTIFICATION_TEMPLATE_MANAGE','管理通知模板版本');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES(86110,1001,86100),(86111,1001,86101),(86112,1002,86100),(86113,1002,86101);
INSERT INTO schema_version(version,description) VALUES('V031','Notification core event recipient delivery preference and browser subscriptions');
