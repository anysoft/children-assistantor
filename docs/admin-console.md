# 平台管理后台

后台路由为 `/admin`，只允许 `SUPER_ADMIN`、`SYSTEM_ADMIN`、`OPERATOR`、`AUDITOR`。系统角色来自 `sys_user_role`，与 `child_member.member_role` 无关。

后台提供指标概览、用户启停、儿童摘要、成员关系排查、角色、权限、审计日志和系统信息。`sys_role_permission` 不只是展示数据：登录请求会从数据库加载角色及有效 Permission Code，Admin API 以 `ADMIN_DASHBOARD`、`USER_READ/WRITE`、`CHILD_READ`、`MEMBER_READ`、`RBAC_READ/WRITE`、`AUDIT_READ`、`SYSTEM_INFO_READ` 做方法级授权。列表不返回密码哈希，首页不展示详细健康资料。修改用户状态、系统角色和角色权限均记录审计。

默认不创建管理员。需要首次初始化时显式设置：

```bash
export BOOTSTRAP_ADMIN_ENABLED=true
export BOOTSTRAP_ADMIN_USERNAME=platform-admin
export BOOTSTRAP_ADMIN_PASSWORD='使用密码管理器生成的强密码'
```

初始化器要求至少 12 位密码，成功创建后应关闭 `BOOTSTRAP_ADMIN_ENABLED`。生产环境不要把密码写入 Compose、镜像或仓库。
