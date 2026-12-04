# 通知偏好

全局总开关是普通通知硬门槛；SECURITY 的站内提醒保留。Web Push 默认关闭。分类控制站内／推送开关和推送最低等级；儿童分类可关闭整个分类，并以 nullable 值继承或覆盖分类推送开关／最低等级。低于最低等级只抑制 Push，不删除站内通知。

静默只延迟 Push，支持跨午夜、结束边界与夏令时。类别设置继承或覆盖全局静默。时区顺序：类别设置 → 用户设置 → 儿童时区 → 系统 fallback。静默结束晚于通知有效期时不补发。

WARNING 仅在用户显式允许时绕过静默。CRITICAL 需要 NOTIFICATION_CRITICAL_OVERRIDE_ALLOWED 与用户 criticalOverrideEnabled 同时启用，仍不能绕过取消、过期或权限撤销。发送前重新解析偏好，用户关闭后排队通知不会照旧发送。

页面：/app/settings/notifications。API：GET /api/v1/notification/preferences；PUT /api/v1/notification/settings；PUT /api/v1/notification/preferences/{category}；PUT /api/v1/children/{childId}/notification/preferences/{category}。不接受客户端指定配置所属 userId。
