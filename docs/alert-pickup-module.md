# Pickup / Alert / 飞书模块

接送状态预留完整过程，本阶段核心为 `PENDING → PICKED_UP`，也支持取消和异常值。获取今日接送时，根据启用的独立计划或当天有效课程计划幂等生成记录。

每轮告警扫描只读取前后 24 小时内的待接记录：

1. `expected - remindBefore`：`PICKUP_REMINDER`。
2. `expected`：`COURSE_END` 到点提醒。
3. `expected + gracePeriod`：`PICKUP_OVERDUE`。
4. 一旦记录为 `PICKED_UP`，调度查询即排除它。

幂等键为 `pickup:{recordId}:{scheduleDate}:{alertType}`。数据库唯一索引防止并发和重复轮询产生重复事件。通知通过 `NotificationSender` 扩展；日志发送器始终存在，飞书发送器按配置启用，任一通知失败不阻塞其他通道或下一条事件。

飞书应用机器人通过事件订阅读取群消息，并调用回复消息 API 交互；回调验证 Verification Token、按群白名单过滤、忽略应用自身消息、用 event_id 做进程内短期去重。多实例生产版应把回调 event_id 去重升级为 Redis/数据库 inbox。主动告警使用 interactive card；应用机器人 chat_id 与自定义机器人 webhook 均可用。
