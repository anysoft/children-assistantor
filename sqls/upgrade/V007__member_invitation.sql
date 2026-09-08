CREATE TABLE child_member_invitation (
 id BIGINT NOT NULL, child_id BIGINT NOT NULL, inviter_user_id BIGINT NOT NULL, invitee_user_id BIGINT NULL,
 invite_phone VARCHAR(32) NULL, invite_email VARCHAR(128) NULL, relation_type VARCHAR(32) NOT NULL, member_role VARCHAR(24) NOT NULL,
 invite_token_hash CHAR(64) NOT NULL COMMENT '邀请令牌 SHA-256', expires_at DATETIME(3) NOT NULL, accepted_at DATETIME(3) NULL,
 invite_status VARCHAR(16) NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 PRIMARY KEY(id), UNIQUE KEY uk_invitation_token(invite_token_hash), KEY idx_invitation_child_status(child_id,invite_status,expires_at),
 KEY idx_invitation_invitee(invitee_user_id,invite_status), CONSTRAINT fk_invitation_child FOREIGN KEY(child_id) REFERENCES child(id),
 CONSTRAINT fk_invitation_inviter FOREIGN KEY(inviter_user_id) REFERENCES sys_user(id), CONSTRAINT fk_invitation_invitee FOREIGN KEY(invitee_user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='儿童成员邀请';
INSERT INTO schema_version(version,description) VALUES('V007','child member invitation');
