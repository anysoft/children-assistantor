# Sleep 告警与提醒

复用现有 AlertService、通知渠道和 DailyReminderScheduler，不新增 sleep_alert 或提醒表。当前所有 Sleep 健康观察提示均为 NOTICE，不给出诊断或治疗建议。

## 趋势规则

配置前缀 children-assistantor.sleep.rules：

| 属性 | 默认值 | 含义 |
| --- | --- | --- |
| enabled | true | 总开关 |
| min-valid-days | 5 | 七日完整记录最低有效天数 |
| repeated-days | 3 | 反复观察最低天数 |
| late-tolerance-minutes | 30 | 晚于家庭目标的容差 |
| irregularity-minutes | 60 | 入睡/醒来时间标准差阈值 |
| latency-minutes | 30 | 平均入睡潜伏期阈值 |
| frequent-awakening-count | 3 | 平均已记录夜醒次数阈值 |

有足够有效日后，年龄参考可用的每日差值均值用于 DURATION_LOW/HIGH。低于最低有效日数时不判断时长不足；有多日观察但完整数据仍不足可提示 DATA_INSUFFICIENT。午睡独立记录不作为完整夜间记录。

BEDTIME_LATE 只依据有效家庭入睡目标；无目标不采用全局 21:00。SCHEDULE_IRREGULAR / WAKEUP_IRREGULAR 使用圆周标准差。LATENCY_LONG 只对有潜伏期记录的样本判断。FREQUENT_AWAKENING 只描述已记录次数，不推断睡眠障碍。

连续多日打鼾可产生 SLEEP_SNORING_REPORTED，提示持续明显或伴呼吸异常时咨询专业人员，不判断睡眠呼吸暂停。

去重键为 type:childId:ISO年周。单晚不足不产生 WARNING/CRITICAL。历史回填需要重新评估受影响的后续七日窗口；现实现选取受影响范围内最近记录日。已有提醒作为历史事件保留，不因修改记录而删除，也不会重复投递同周同类提醒。

## 家庭目标任务

SLEEP_TARGET_ONSET 类型来源的 Daily SLEEP 任务由专业记录自动核对，普通时长 evaluator 明确跳过。21:20 对 21:30 目标达标；跨午夜使用最短圆周差。修改到晚于目标会撤销自动完成，删除最后夜间 Session 回到待完成。手工确认/跳过不被自动覆盖。目标撤销时未手工处理的关联任务取消。

## 睡前提醒

既有 Daily 调度调用 SleepTargetReminderService，按目标主键游标每批 200 条扫描，单目标异常隔离。以儿童时区计算上床目标前的提醒窗口；到上床时间后不补发过期提醒。提前时间跨午夜时检查次日目标有效期。夏令时歧义目标时刻跳过，不静默选择。

提醒去重键 sleep-bedtime:childId:目标日期，不按扫描次数创建事件。未开启提醒或未设置上床时间不通知。任务生成独立于提醒开关；真实飞书投递仍依赖部署配置，日志通知不能视为群联调成功。
