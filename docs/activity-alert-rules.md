# children-assistantor — Activity 告警与提醒

ActivityRuleEngine 只输出候选提醒；ActivityAlertService 复用通用 AlertService、审计与现有通知渠道，不创建新的告警表或消息系统。它不是医学诊断、运动处方或健康评分。

## 日期、样本与目标

趋势规则分析儿童当地昨天结束的 7 个完整日期和 30 个完整日期；当天仅参与屏幕接近/达到上限与连续超限判断。NULL 不视作 0，活动与屏幕分别统计样本。目标按每个记录日的有效家庭目标读取；没有家庭目标时，只使用有来源且提供数值的 WHO 年龄参考。没有通用户外参考或 5–17 岁数值屏幕上限时，不自行填入阈值。

WHO 5–17 岁 MVPA 是每周平均每天口径。少量记录不应推导整周低活动；达到样本门槛后也只描述已记录样本，提示记录可能不完整。

## 规则与默认值

| 规则 | 条件 | 等级与去重 |
| --- | --- | --- |
| ACTIVITY_DATA_INSUFFICIENT | 过去 30 个完整日期有活动记录，但最近 7 个完整日期有效活动样本少于 5 | NOTICE，每儿童/ISO 周一次 |
| ACTIVITY_TOO_LOW、MVPA_TOO_LOW、OUTDOOR_TOO_LOW | 最近 7 个完整日期同指标可比较样本至少 5；样本实际总量小于对应目标总量的 75% | NOTICE，每儿童/指标/ISO 周一次；单天不足不升级 WARNING |
| ACTIVITY_SCHEDULE_IMBALANCE | 30 天内工作日至少 5 个样本、周末至少 2 个样本，户外或屏幕均值差至少 90 分钟 | NOTICE，每儿童/ISO 周一次；仅提示安排差异 |
| SCREEN_TIME_HIGH，接近上限 | 已记录主动屏幕达到正上限的 80%，且未达到上限 | NOTICE，每儿童/当地日期一次 |
| SCREEN_TIME_HIGH，到达上限 | 已记录主动屏幕达到正上限；零上限时需实际大于 0 | NOTICE，独立于接近提醒的每日去重键；一天最多两档提醒 |
| SCREEN_TIME_PERSISTENT_HIGH | 最近 7 个完整日期加当天，至少 3 个可比较样本且有连续 3 天严格超过当日上限；缺失日中断序列 | WARNING，每儿童/ISO 周一次 |
| 下午户外提醒 | 开启提醒、达到儿童当地设定时间、有效家庭 OUTDOOR 目标、当天户外已记录且低于目标 | NOTICE，每儿童/当地日期一次；未知不当零 |

平台配置前缀 `children-assistantor.activity.rules`：`enabled=true`、`min-valid-days=5`、`persistent-screen-days=3`、`low-target-ratio=0.75`、`imbalance-minutes=90`、`imbalance-min-weekday-samples=5`、`imbalance-min-weekend-samples=2`。配置类启动时验证范围。

家庭设置 API：GET/PUT `/api/v1/children/{childId}/activity/settings`。`trendAlertEnabled` 默认 true；`screenReminderEnabled`、`outdoorReminderEnabled` 默认 false；`screenWarningPercent=80`，`outdoorRemindTime=17:00:00`。家庭端只允许管理活动的成员修改设置；不接受调度游标字段。

## 调度与联动

记录新增/修改/删除立即重算受影响日期，随后评估当前窗口；设置保存也重新评估。已有 DailyReminderScheduler 调用 ActivityReminderService，按设置 ID 游标每批 200 条，逐儿童隔离异常。每天首次扫描刷新目标任务，当地 07:00 后每日评估一次闭合日期趋势；当天记录写入仍立即更新屏幕提醒。`last_task_date`、`last_rule_date` 减少重复扫描计算，不是新的分布式锁。

多实例竞争可能重复计算，但任务唯一键和通用 Alert 去重键阻止重复持久化/正常投递。Daily 入口也隔离 Sleep/Activity 整批扫描错误，防止一个专业模块阻断其他提醒。

WARNING 通过既有 Alert → Timeline 联动进入 GUARDIAN_ONLY 健康时间轴，NOTICE 不刷时间轴。提醒关闭、目标删除或历史记录修正不会自动删除已经发送的提醒；Alert 是发生时的快照，不能当成当前健康诊断。

## 验证与限制

`ActivityRuleEngineTest`、`ActivityReminderTest` 与 `ActivityMySqlTest` 覆盖样本门槛、缺失/零、配置开关、80%/100% 两档、连续屏幕超限、重复计算去重、户外提醒和异常隔离。通知验证使用 logging 渠道；没有真实飞书机器人凭据，尚未证明群内实际投递。

现有 AlertService 在业务调用中直接发送，不是事务 outbox：数据库回滚与远端消息的原子一致性、投递失败可靠重试并未实现。本阶段不声称 exactly-once 外部通知。
