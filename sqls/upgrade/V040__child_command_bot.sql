CREATE TABLE child_command_bot (
 child_id BIGINT PRIMARY KEY, FOREIGN KEY(child_id) REFERENCES child(id) ON DELETE CASCADE,
 enabled BOOLEAN NOT NULL,
 platform VARCHAR(10) NOT NULL,
 app_id VARCHAR(100) NOT NULL,
 secret_cipher TEXT NOT NULL,
 token_cipher TEXT NOT NULL,
 chat_ids TEXT NOT NULL
);
CREATE TABLE child_command_member (
 child_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 open_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin,
 code_hash CHAR(64),
 expires_at DATETIME,
 PRIMARY KEY(child_id,user_id),
 UNIQUE KEY uq_command_identity(child_id,open_id),
 FOREIGN KEY(child_id) REFERENCES child_command_bot(child_id) ON DELETE CASCADE
);
CREATE TABLE child_command_event (
 child_id BIGINT NOT NULL,
 event_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 received_at DATETIME NOT NULL,
 reply_text TEXT,
 delivered BOOLEAN NOT NULL DEFAULT FALSE,
 PRIMARY KEY(child_id,event_id),
 KEY idx_command_received(received_at),
 FOREIGN KEY(child_id) REFERENCES child_command_bot(child_id) ON DELETE CASCADE
);
INSERT INTO schema_version(version,description) VALUES('V040','Child scoped application command bots');
