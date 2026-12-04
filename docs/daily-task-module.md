# Daily Task

child_daily_task_template 表示每日关注事项；child_daily_task 是某一天的实例快照。任务模板支持类型、目标/单位、星期、有效期、启停、排序、独立提醒开关与时间。编辑/删除模板不篡改既有实例。

## 生成与执行

GET /api/v1/children/{childId}/daily-tasks/today 懒生成今日实例。DailyTaskScheduler 每小时检查启用模板，按索引和主键游标每批 200 条处理，儿童之间异常隔离。唯一键 (template_id,task_date) 与 dedup_key 在多实例重复执行下兜底；不存在额外分布式锁。

Task 状态为 PENDING / IN_PROGRESS / COMPLETED / SKIPPED / CANCELLED。DailyTaskEvaluationService 将牛奶、饮水、鸡蛋、夜间睡眠、户外、运动累计值与目标比较；水果蔬菜使用是否明确吃过（1/0），未知不计算，不推断克数。SCREEN 是上限类事项，MEAL 缺少对应餐次，因此与 CUSTOM/SUPPLEMENT 一样手工确认。已有手工操作、SKIPPED、CANCELLED 不被自动覆盖；自动任务可以在修正数值后回到 IN_PROGRESS。

completed_by、completed_at、completion_mode 保留执行来源；完成后重置或跳过可显式清空 completed_value、completed_by、completed_at，不残留旧的完成快照。模板编辑可清空目标/单位和结束日期。PICKUP 任务不能手工勾选绕过接送业务；真实接到通过 PickupService 同步完成，包括飞书确认人的 userId。Course/Pickup 任务只保存来源引用。

## API

儿童路径下：daily-task-templates GET/POST、/{id} PUT/DELETE；daily-tasks GET?date=...、/today GET、/{id}/status PUT。模板与状态修改均有 Child 权限和审计。课程/接送模板不允许手工创建，来源模块生成对应实例。

## 提醒

daily-settings 支持每日记录、提醒、缺失记录提示和自动任务生成独立开关。默认遵循 Child 时区，覆盖时区留空即回退。设置仅存显式覆盖，不复制儿童默认时区。

“未记录时提醒”只控制当天没有记录的提醒；“综合缺失提醒”独立控制已有记录但核心项未填写的提醒。关闭前者不会同时关闭后者。

DailyReminderScheduler 对设置和启用提醒模板分别做每批 200 条游标查询。到指定当地时间后，完全未记录或未完成核心项，以及已生成但未完成的提醒任务，复用同一个 daily-checkin:{childId}:{date} 去重键。一天最多一条综合 NOTICE，复用 AlertService 和飞书发送渠道，不生成新 DailyAlert 表，也不进入重要告警时间轴。

限制：数据库去重防重复但不保证网络通知必达；通知 outbox/投递重试留后续基础设施阶段。
