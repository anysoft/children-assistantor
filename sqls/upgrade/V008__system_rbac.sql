CREATE TABLE sys_role (
 id BIGINT NOT NULL, role_code VARCHAR(64) NOT NULL, role_name VARCHAR(64) NOT NULL, description VARCHAR(255) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_role_code(role_code,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台系统角色，不存储儿童角色';
CREATE TABLE sys_permission (
 id BIGINT NOT NULL, permission_code VARCHAR(128) NOT NULL, permission_name VARCHAR(128) NOT NULL, description VARCHAR(255) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', deleted TINYINT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0, updated_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_permission_code(permission_code,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台系统权限';
CREATE TABLE sys_user_role (
 id BIGINT NOT NULL, user_id BIGINT NOT NULL, role_id BIGINT NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_user_role(user_id,role_id), KEY idx_sys_user_role_role(role_id), CONSTRAINT fk_user_role_user FOREIGN KEY(user_id) REFERENCES sys_user(id), CONSTRAINT fk_user_role_role FOREIGN KEY(role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户平台角色';
CREATE TABLE sys_role_permission (
 id BIGINT NOT NULL, role_id BIGINT NOT NULL, permission_id BIGINT NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_sys_role_permission(role_id,permission_id), KEY idx_role_permission_permission(permission_id), CONSTRAINT fk_role_permission_role FOREIGN KEY(role_id) REFERENCES sys_role(id), CONSTRAINT fk_role_permission_permission FOREIGN KEY(permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台角色权限';
INSERT INTO sys_role(id,role_code,role_name,description) VALUES
(1001,'SUPER_ADMIN','超级管理员','平台全部管理权限'),(1002,'SYSTEM_ADMIN','系统管理员','用户和业务数据管理'),(1003,'OPERATOR','运营人员','平台只读与运营查看'),(1004,'AUDITOR','审计员','审计只读');
INSERT INTO sys_permission(id,permission_code,permission_name) VALUES
(2001,'ADMIN_DASHBOARD','后台概览'),(2002,'USER_READ','查看用户'),(2003,'USER_WRITE','管理用户'),(2004,'CHILD_READ','查看儿童'),(2005,'MEMBER_READ','查看成员关系'),(2006,'RBAC_READ','查看系统权限'),(2007,'RBAC_WRITE','管理系统权限'),(2008,'AUDIT_READ','查看审计'),(2009,'SYSTEM_INFO_READ','查看系统信息');
INSERT INTO sys_role_permission(id,role_id,permission_id) VALUES
(3001,1001,2001),(3002,1001,2002),(3003,1001,2003),(3004,1001,2004),(3005,1001,2005),(3006,1001,2006),(3007,1001,2007),(3008,1001,2008),(3009,1001,2009),
(3010,1002,2001),(3011,1002,2002),(3012,1002,2003),(3013,1002,2004),(3014,1002,2005),(3015,1002,2006),(3016,1002,2008),(3017,1002,2009),
(3018,1003,2001),(3019,1003,2002),(3020,1003,2004),(3021,1003,2005),(3022,1003,2009),(3023,1004,2008);
INSERT INTO schema_version(version,description) VALUES('V008','platform system rbac');
