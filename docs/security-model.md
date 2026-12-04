# 安全模型

请求按两层授权处理：Spring Security 验证登录身份和平台角色；`ChildPermissionService` 验证当前用户在目标 Child 下的成员角色。任何客户端传入的 `childId` 都不可信，课程、日程、接送、告警和成员更新会从数据库资源重新解析所属 Child，避免 IDOR 和跨儿童改挂。

飞书命令也使用同一授权链。回调仅在集成已启用且 Verification Token 配置正确时处理，命令群必须显式进入 `FEISHU_ALLOWED_CHAT_IDS` 白名单，空白名单不执行命令。发送者通过 Web 一次性绑定码和经过校验的飞书事件完成账号绑定，禁止直接提交 `open_id`。后续 `/fg` 命令以该 User ID 执行儿童权限检查；普通群聊文本会被忽略。

告警查看和告警确认是两个动作：Viewer 只能查看，Owner、Admin、Guardian 才能确认；Pickup Only 无权读取告警。Refresh Token 使用原子条件更新消费，防止并发重放产生多个有效令牌。

审计日志记录操作者、动作、资源、Child、请求路径和 IP。成员新增/修改/删除/Owner 转移包含目标用户和前后角色摘要；写入前会清理 password、accessToken、refreshToken。审计失败不会阻断核心事务，但会输出错误日志并应接入运维告警。

前端隐藏按钮只是体验优化，绝不代替后端鉴权。数据库约束用于兜底唯一成员、唯一有效 Owner、唯一 Token 摘要和告警幂等。
