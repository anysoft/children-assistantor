# Daily Summary

DailySummaryService 是未来专业模块写入每日生活摘要的唯一入口，当前提供 updateMilkSummary、updateSleepSummary、updateExerciseSummary。调用方负责专业领域授权；内部校验数值范围和儿童当地日期，事务中只更新负责的字段，并重新评估关联任务。它不是原始饮食、睡眠、运动数据源。

## 读取与统计

- GET /api/v1/children/{childId}/daily-summary/today
- GET /api/v1/children/{childId}/daily-summary/{date}
- GET /api/v1/children/{childId}/daily-summary/week

当日返回三餐状态、生活数值、任务完成/待办数、未处理告警数及 8 个核心字段的记录进度。告警数是当前未处理总数，不是历史日期的回放值。

最近 7 天以 ChildTimeService 的当地日期为窗口末日。每个数值字段单独过滤 NULL，分别返回 milkSampleDays、waterSampleDays、sleepSampleDays、exerciseSampleDays、outdoorSampleDays、screenSampleDays；没有样本返回 null（JSON 可省略），不是 0。明确记录的 0 是有效样本。例如 5 天各 540 分钟、2 天未记录，均值 540，sleepSampleDays=5。

taskCompletionRate = COMPLETED / 非 CANCELLED 任务数；SKIPPED 计入分母但不计入完成。无任务返回 null。水果/蔬菜天数只统计 SMALL、NORMAL、LARGE；SKIPPED 和 NOT_RECORDED 不代表摄入。早餐已记录天数包括明确 SKIPPED，与早餐完成率分开。

## 一致性

手工 PATCH 先锁 child 行，在 READ COMMITTED 下读取摘要并只写请求字段；同一儿童的写入串行化，不对缺失摘要加范围锁。专业模块可能已经处于外层 REPEATABLE READ 事务中，因此汇总入口在儿童行锁之后先用 INSERT … ON DUPLICATE KEY UPDATE 确保当日行存在（重复分支不改变原数据），再对已存在行做 FOR UPDATE 当前读；既避免旧快照，也避免不同儿童首次插入时的缺失键间隙锁死锁。业务事务、字段级更新、生成列唯一索引共同确保每个儿童每日最多一条有效摘要。专业模块不得绕过服务直接 UPDATE Daily 表。
