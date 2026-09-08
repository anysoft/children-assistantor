# 生长观察规则

GrowthRuleEngine 输出候选项，不包含网络发送；GrowthRecordService 使用现有 AlertService 去重、投递飞书及重要告警 Timeline。

配置前缀 growth：default-standard=WHO，minimum-interval-days=30；alert.enabled 可整体关闭。默认 BMI 低于 -2 或高于 +2、身高/体重低于 -2 时单次 NOTICE，间隔至少 30 天的先前测量同样偏离时 WARNING。阈值均为可配置的观察策略，不是疾病诊断。

另外：48–120 月龄、至少 150 天且最多 240 天测量跨度的身高年化变化低于 4cm；间隔足够的体重下降超过 5%；至少 3 点、跨度不少于 90 天的身高百分位持续下降超过 20 个百分点。这些用于提示复测、核对条件和咨询专业人员，不用于诊断“缺乏”“矮小症”等。

去重粒度：类型 + child + 当前当地月份 + 级别，允许 NOTICE 升级 WARNING。同月重复计算不重复发送同级提醒。sourceId 指向参与本轮趋势的最新测量。只有 WARNING/CRITICAL 进入 Timeline。

限制：历史 Alert 是当时的观察快照；修改/删除来源测量不会自动撤回已发送的群消息，也不会自动解除既有告警。使用者应核对更正后的测量并确认处理；通知 outbox、重试和更正通知策略尚未加入。
