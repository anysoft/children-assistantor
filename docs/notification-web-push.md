# 浏览器推送部署与边界

必须由用户在通知设置点击“开启浏览器通知”后请求浏览器权限。页面不会自动弹权限框。需要 HTTPS（localhost 开发例外）、Service Worker 和 PushManager 支持；被拒绝后由用户在浏览器设置修改。iOS 支持情况应在目标设备验证，可能要求添加到主屏幕。

## 服务端配置

设置 WEB_PUSH_ENABLED=true、WEB_PUSH_PUBLIC_KEY（P-256 未压缩 65 字节 base64url）、WEB_PUSH_PRIVATE_KEY（32 字节标量 base64url）、WEB_PUSH_SUBJECT（mailto: 或 https: 联系地址）。私钥只放密钥管理／运行环境，不进入 Git、前端或日志。长期保存密钥，轮换需规划重新订阅；公私钥必须来自同一对。未配置时 public-key 接口返回 unavailable，站内通知照常使用。

当前 endpoint 策略只接受配置中的精确 HTTPS 服务商域名，拒绝用户信息、片段、非 443 端口和内网地址，禁止重定向。新增浏览器服务商前应由运维核实实际域名并更新 notification.web-push.allowed-hosts；不能改成任意域名以绕过验证。

前端注册 /notification-sw.js（scope /）；该 Worker 不缓存 API 或隐私内容。Push 点击固定进入同源 /app/notifications，再通过登录与服务器当前权限获取动作目标。敏感类别锁屏仅显示通用提示，不带诊断、发育评估等内容。服务端保存 endpoint 与订阅密钥用于加密，但列表只返回设备元信息。

每用户最多 20 个启用设备，endpoint 全局唯一归属。取消订阅仅当前用户可操作，停止尚未发送的投递并清空设备加密密钥。退出登录尽力停用当前设备并 unsubscribe；无法联网时不能保证服务器停用立即完成，浏览器撤订阅会使后续发送失效。

## 真机验收

1. 在 HTTPS 目标站点配置自己的 VAPID 密钥，登录并点击开启，确认浏览器确实出现用户授权。
2. 开启个人 Web Push 偏好，点击“只给自己发送测试”；测试仍遵守静默和总开关，不是绕过偏好的广播。
3. 关闭页面验证通知展示，点击后登录并打开收件箱；检查另一账号无法读取该记录。
4. 第二设备订阅并逐一取消；检查 410 后订阅停用、敏感通知锁屏无正文、静默结束后不过期才发送。

本地没有生产 VAPID 密钥／真实订阅时只能验证协议、队列与 UI，不应将模拟结果标为真机通过。[MDN Push API](https://developer.mozilla.org/en-US/docs/Web/API/Push_API)、[PushManager.subscribe](https://developer.mozilla.org/en-US/docs/Web/API/PushManager/subscribe)。
