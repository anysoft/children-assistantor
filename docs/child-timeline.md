# Child Timeline

child_timeline_event 只保存展示索引、事件快照和 source 引用，不是真源，也不能用于恢复原始业务记录。

## 统一入口与幂等

TimelineService.upsert / publishAt 是统一发布入口。事务内使用数据库原子 INSERT ON DUPLICATE KEY UPDATE 和写入后的当前读，唯一 dedup_key 保证重试不重复，避免不存在键的间隙锁竞争。publishAt 接受明确的儿童当地业务时间，避免历史补录归到今天。removeSource 随来源逻辑删除隐藏快照。

- Daily：每条每日摘要一条快照，多次快速修改更新同一条；默认 GUARDIAN_ONLY。
- Growth：新增身高体重发布 GROWTH，修改同步快照，删除隐藏；默认 GUARDIAN_ONLY。
- Pickup：PICKED_UP 发布接到事件，保留实际确认用户和家庭关系称呼；ALL_MEMBERS。
- Alert：仅 WARNING / CRITICAL 发布；INFO / NOTICE 不污染成长时间轴。
- 普通固定 Course 不自动生成日复一日的时间轴事件。

## 查询权限

GET /api/v1/children/{childId}/timeline 支持 from/to/eventTypes/page/size，按 event_at 倒序。业务时间和日期使用 ChildTimeService。

ALL_MEMBERS 为所有有时间轴权限的成员；GUARDIAN_ONLY 为 OWNER/ADMIN/GUARDIAN；ADMIN_ONLY 为 OWNER/ADMIN；PRIVATE 仅允许具备对应访问权限的事件作者。PICKUP_ONLY 无论筛选参数如何，只能看到 ALL_MEMBERS 的 COURSE/PICKUP，不能间接读取 Growth/Daily/Medical。VIEWER 默认仅看到 ALL_MEMBERS（健康指标需使用已授权模块的只读 API）。

页面按日期分组、中文筛选、分页展示标题和简要内容，不展示数据库 ID、actor ID 或 event code。

## 专业模块接入

Nutrition: child_meal_record → Nutrition Engine → DailySummaryService → TimelineService → AlertService。
Sleep: child_sleep_record → SleepAnalysis → DailySummaryService → TimelineService → AlertService。
Exercise 同理。每个模块保存自己可追溯的原始明细；不要继续扩张 Daily 大表或依赖 Timeline 当业务数据库。
