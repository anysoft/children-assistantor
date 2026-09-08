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

更新先锁 child 行（覆盖当日摘要尚不存在的情况），再以 FOR UPDATE 当前读取得摘要。这样在 MySQL REPEATABLE READ 下，两位成员首次同时记录也不会读取旧快照。业务事务、字段级更新、生成列唯一索引共同确保每个儿童每日最多一条有效摘要。专业模块不得绕过服务直接 UPDATE Daily 表。
