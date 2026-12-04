# Daily Record

child_daily_record 是儿童当天健康生活摘要，不是专业模块真源，不使用整行 JSON 或 EAV。结构化内容包括三餐/三次加餐、牛奶/水/鸡蛋、水果蔬菜、睡眠/午睡、运动/户外/屏幕、食欲/精神/心情、排便、家庭观察到的症状/发热及备注。

## 语义与接口

MealStatus 的 NOT_RECORDED 表示未知，SKIPPED 表示明确未吃；SMALL/NORMAL/LARGE 只是粗粒度状态，不能推导重量或营养素。DailyLevel 支持 NOT_RECORDED、POOR、LOW、NORMAL、GOOD、EXCELLENT。数字 NULL 是未知，0 是明确记录为零。V015 之后新记录的症状/发热可为空；不把历史 false 擅自转换成未知。

路径前缀 /api/v1/children/{childId}/daily-records：
GET /today、GET /{date}、PUT/PATCH /{date}、GET 列表（from/to/page/size）。
为兼容快速录入，PUT 和 PATCH 都只更新明确提供的非 null 字段；null 不表示删除字段。数值清空目前不支持，用 NOT_RECORDED 可重置枚举。

所有输入经明确 DTO 和 Bean Validation；不得传任意 Map 修改字段。只更新本次字段，避免爸爸记录牛奶被妈妈的旧页面覆盖。同字段并发按最后提交的值生效；+100 是客户端累计后的绝对值，不是跨设备原子增量。前端 450ms debounce、串行提交、保存状态与失败重试，切换日期/路由前刷新待提交数据。

症状与发热保留“未记录”状态，页面可直接明确选择“无症状 / 有症状”“未发热 / 发热”，不必先打开开关才能记录 false。加载或切换日期期间禁止编辑旧记录。睡眠分钟展示先取整再拆分小时和分钟，避免出现“8小时60分”。

手机布局按“今日任务 → 快速记录 → 最近七天统计”排列；桌面任务与统计保留在右侧栏。

## 权限与协作

OWNER/ADMIN/GUARDIAN 可读写，VIEWER 只读，PICKUP_ONLY 和无关系用户拒绝。审计仅记录日期/资源/操作，不把每次身体详情复制进日志；created_by/updated_by 由当前登录人写入。

同一日常记录对应一条 Timeline 快照，字段修改更新快照而不刷屏。历史补录归入 record_date。默认 GUARDIAN_ONLY。

所有“今天”来自 ChildTimeService，优先显式 timezoneOverride，其次兼容旧 timezone，再使用 Child.timezone。数据库元数据时间和儿童业务当地时间用途不同。

未来 Nutrition/Sleep/Exercise 保存各自明细，再通过 DailySummaryService 更新负责的生活摘要字段，之后联动 Task/Timeline/Alert。详见 daily-summary.md。
