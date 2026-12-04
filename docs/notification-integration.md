# 业务接入与当前边界

## 已接入

AlertNotificationBridge 实现现有 NotificationSender，把 Course／Pickup／Daily／Growth／Nutrition／Sleep／Activity／Preventive／Development 等现有 Alert 转成通知事件，不复制业务计算器。稳定 dedup_key=alert:{id}。调度修复最近一天已落库但通知缺失的 TRIGGERED Alert，每批最多 200 条；这是有界修复，不是完整长期 outbox 重放。

PickupNotificationBridge 消费现有接送记录的受派／接受／异常事实。普通提醒面向当前受派人，逾期向受派人及 Owner/Admin 升级。投递前检查接送是否完成或取消，以及受派人是否仍匹配。接送逾期通知可显式确认关联 Alert；打开／标记已读不确认。

Daily 的已有提醒仍由原业务调度产生 Alert；普通同类未完成提醒允许 Push 聚合，站内逐条留存。DailyTaskNotificationBridge 提供显式 due／completed 内部适配，Worker 对 DAILY_TASK 来源发送前读取任务当前状态，不向已完成任务继续投递。

## 依赖未齐备

当前仓库 Medical Visit 不等于完整 Medication Intake、Medical Followup 和 Lab Recheck 工作流。MedicalNotificationBridge 提供受限内部提交与 sourceCompleted 取消协议；当前测试为合成适配器测试，不是这些业务端到端实现。后续实际业务事务必须在完成／取消时调用该协议。不能宣称用药、复诊提醒已上线。

没有为本阶段新增飞书机器人。报告、安全类支持分类与接收策略，但没有凭空补造尚不存在的业务生产者。

## 新业务接入约定

调用 NotificationService.submit(NotificationRequest)，提供稳定业务 dedupKey、sourceType/sourceId、category/level、接收策略、模板白名单变量、scheduledAt/expiresAt。不要把前端传入 URL 当目标，不直接调用 WebPush Provider。聚合键描述可合并的业务组，不可代替幂等键；完成／取消调用 cancelBySource，必要时增加 Worker 的来源有效性查询。

接收策略包括事件操作者、Owner、Admin、Guardian、全部授权监护人、受派人和内部指定用户集合。最终集合仍经过儿童与隐私权限过滤。需要事务可靠性更强／长期补偿的业务，应增加正式 outbox，而不是扩展任意客户端发送接口。
