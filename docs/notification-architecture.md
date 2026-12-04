# Notification Core V1（Phase 14A）

children-assistantor 的 Notification 是投递与个人收件箱，不替代业务 Alert 或 Daily Task。业务服务产生事实，通知模块解析接收人和偏好；数据库保存事件、每个接收人、每个渠道／设备的投递。没有面向普通用户或管理员的任意群发接口。

## 数据和状态

V031 增加九张表：notification_event、notification_recipient、notification_delivery、notification_template、user_push_subscription、user_notification_setting、user_notification_preference、user_child_notification_preference、notification_bridge_cursor（保留扩展，当前未使用）。V032 将默认时间显式设为 UTC，并使幂等键区分大小写。全量 SQL 与 Compose 初始化包含两者。已部署 V030 的数据库依次执行 V031、V032，不重放 full_schema。若曾单独使用 V031，需人工核实历史时间来源后决定是否修复，V032 不猜测并批量改写旧时间。

事件保存渲染后的标题、正文、模板版本、来源和安全动作快照。dedup_key 唯一，重复提交不新增接收人或投递。聚合键独立：同用户、设备、儿童、类别、业务聚合键、时间窗口的普通 Push 合并发送；站内记录分别保留，CRITICAL 不聚合。

投递：PENDING / DEFERRED → SENDING → IN_APP 的 DELIVERED 或 WEB_PUSH 的 SENT。失败进入 RETRYING / FAILED；失效订阅进入 UNSUBSCRIBED；取消或权限撤销进入 SUPPRESSED；过期进入 EXPIRED。SENT 仅表示推送服务接收，不证明设备实际展示。

收件人已读与确认分离；已读不会确认 Alert。PICKUP_OVERDUE 的确认会复核 ACK_ALERT 权限并调用现有 Alert 确认服务。其他家庭成员的未读状态不受影响。

## 调度与一致性

NotificationScheduler 仅处理传输队列和已落库业务事实修复，不重新计算业务提醒时间。Worker 使用短事务、行锁、SKIP LOCKED、设备锁、claim_token 与租约；网络请求位于事务之外。租约过期可恢复，回写以 token 防止旧 worker 覆盖新结果。外部发送与数据库之间不能保证 exactly-once：发送成功但落库前崩溃可能重复，客户端 tag 减少重复展示。

UTC Instant 在 JDBC 边界转换为 UTC LocalDateTime 对应 DATETIME，避免 JVM 时区造成偏移。静默规则在用户／儿童时区计算后转回 UTC。expires_at 优先于延迟与重试。

## 运维

默认站内通知启用、Web Push 关闭。NOTIFICATION_DISPATCH_CRON 默认每 10 秒；NOTIFICATION_CLEANUP_CRON 默认每日 03:15。NOTIFICATION_MAX_ATTEMPTS 默认 4；指数退避从 30 秒开始，上限 1 小时。租约默认 120 秒。清理每次最多 1000 个到期历史事件并级联删除接收人／投递，默认保留 180 天；模板和用户配置不随事件清理。

Micrometer：notification_event_total、notification_delivery_total、notification_delivery_success、notification_delivery_failed、notification_retry_total、notification_suppressed_total、web_push_invalid_subscription_total、notification_dispatch_latency。保持类别／渠道有限标签，不使用用户、儿童或 endpoint 作为标签。

管理查询需要 NOTIFICATION_READ，模板管理需要 NOTIFICATION_TEMPLATE_MANAGE。详情读取与查询审计；不展示设备 endpoint/auth/p256dh 或 VAPID 私钥。
