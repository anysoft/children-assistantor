# 认证设计

系统使用 Spring Security 的无状态认证。用户名、手机号或邮箱可作为登录标识，密码只以 BCrypt 哈希保存。登录返回 15 分钟 Access Token 与 30 天 Refresh Token；这两个周期可通过 `children-assistantor.auth` 配置修改。

Access Token 仅放在 `Authorization: Bearer <token>`。Refresh Token 使用 48 字节随机数，数据库只保存 SHA-256 摘要。刷新时旧 Token 立即吊销并轮换新 Token；登出吊销当前 Refresh Token。

接口为 `/api/v1/auth/login`、`/refresh`、`/logout`、`/me`，另提供 `/register` 和登录后的 `PUT /me/feishu`。Web 端用单例 Promise 合并并发刷新，刷新失败会清理本地凭据并返回登录页。

生产环境必须配置至少 32 字节、随机且独立的 `JWT_SECRET`，不得复用数据库或飞书密钥。开发环境的示例密钥只在 `local` profile 生效。
