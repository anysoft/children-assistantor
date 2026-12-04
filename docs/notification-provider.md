# Notification Provider

NotificationProvider 接收内部 NotificationDeliveryContext，返回 NotificationSendResult。当前只有 IN_APP 和 WEB_PUSH 实现；EMAIL、SMS、WECHAT、LARK、APP_PUSH 仅枚举预留，不宣称可投递。既有飞书 Alert Sender 保持原状，本阶段不新增飞书机器人。

IN_APP 将独立投递记为 DELIVERED，个人收件箱仅查询当前用户且已完成站内投递的记录。WEB_PUSH 以每设备一条 delivery 保存结果。不能将第三方返回成功解释为用户已读。

WEB_PUSH 使用 JDK P-256 ECDH、HKDF-SHA256、AES-128-GCM 和现有 JJWT ES256 实现，不额外引入旧版推送依赖。RFC 8291 官方确定性测试向量用于校验加密字节；VAPID 使用 origin 字符串 audience、12 小时签名有效期。

HTTP 2xx：SENT；404/410：停用订阅；429/5xx 和网络错误：有界重试；其他 4xx、配置／密钥错误：终止失败。发送不跟随重定向，响应体丢弃，日志不记录 payload、endpoint、密钥或服务商响应正文。

规范：[RFC 8291](https://www.rfc-editor.org/rfc/rfc8291.html)、[RFC 8292](https://www.rfc-editor.org/rfc/rfc8292.html)。测试中模拟 Provider 只能证明队列处理，不等于真实浏览器推送验收。
