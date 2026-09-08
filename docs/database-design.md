# 数据库设计

所有业务主键为 bigint（应用侧雪花 ID），业务枚举用 varchar，时间点为 `DATETIME(3)`，日期为 `DATE`，课程时刻为 `TIME`。业务表包含审计列、逻辑删除列和状态列。

- `child` 1:N `course`，课程类型覆盖学校、培训、兴趣和其他。
- `course` 1:N `course_schedule`；安排冗余 `child_id` 以支持儿童课表高频索引查询。
- `pickup_plan` 可引用课程安排，也可作为独立接送计划。
- `pickup_record` 是按日执行实例；`(pickup_plan_id, schedule_date, deleted)` 唯一。
- `alert_rule` 为通用可配置规则模型；第一阶段的接送默认规则由接送计划字段驱动。
- `alert_event` 是事实事件，`dedup_key` 全局唯一，通知发送不改变其业务唯一性。

索引聚焦儿童列表、课表有效期、当日接送、调度时间窗和告警列表，没有为低选择性的单列状态创建冗余索引。
