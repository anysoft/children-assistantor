# children-assistantor Activity Core V1

状态：后端记录、汇总、任务、规则调度与 Activity Web/Admin 已实现，正在补齐完整阶段验收。实现存在不等于所有验收门槛已通过。

## 数据与边界

类型是可扩展数据库字典，不是 Java 运动类型枚举。运动记录保留名称、是否运动/户外/骨骼活动、强度、MVPA 等服务端快照；调整字典不回写既有记录。停用的类型不可用于新记录，旧记录仍可修改时长并保留原分类。

精确模式以开始/结束和事件时区计算 UTC 与时长，忽略前端传入的时长。快速模式只保存日期和估算分钟，不伪造时间区间。事件日期取开始时的当地日期；修改记录保留原时区。未来时间、出生前日期、负数/超过配置的时长、DST 歧义与跳跃时间被拒绝。

精确记录保存后，页面转到服务端返回的实际归属日期，不继续使用快速模式的日期输入。非法日期、枚举或分页参数返回 HTTP 400；管理端查询缺少 childId 同样返回 400，不以 500 掩盖请求错误。

同儿童同活动类型的精确时段重叠会被拦截；不同类型允许重叠，由各指标独立求并集。不同设备屏幕可重叠；同设备同用途同背景属性的重叠精确记录被拦截。仅时长的记录无法识别是否重复，按估算累加并显示不确定性。

## 事务与联动

写入使用 READ_COMMITTED 和现有儿童行锁，在锁后复核家庭权限，避免两个家庭成员相互覆盖。先写记录、重算受影响的旧/新日期，再通过 DailySummaryService 同步字段；Activity 模块不直接写 Daily Record Mapper。

Daily 运动、户外、屏幕分别记录来源。没有该专业维度时不覆盖旧手工值；专业来源取得字段后，直接 Daily PATCH 被拒绝，需修改来源记录。删除最后一条记录清空该专业维度，不保留陈旧累计，也不将缺失变为零；奶量、睡眠等其他字段保持不变。Daily 的手工值不会反向混入专业趋势。

Timeline 每天一条 GUARDIAN_ONLY 摘要，重复写入更新同一快照。删除最后一条记录移除摘要；重新记录恢复快照，已补修通用 Timeline upsert 的逻辑删除恢复行为。接送成员不可读取活动与屏幕 API，也不可通过 Timeline 读取此健康摘要。

## 接口

- POST `children/{childId}/activities`、`activities/quick`；GET 子资源列表；GET/PUT/DELETE `activities/{id}`。
- POST `children/{childId}/screen-sessions`、`screen-sessions/quick`；GET 子资源列表；GET/PUT/DELETE `screen-sessions/{id}`。
- GET `children/{childId}/activity/today`、`activity/{date}`、`activity/trend`、`activity/reference`、`activity-types`。
- 家庭目标：GET/POST `children/{childId}/activity-targets`；PUT/DELETE `activity-targets/{id}`。
- 管理员显式儿童查询：GET `admin/activity-records`、`admin/screen-records`，需要 CHILD_READ 并记录 ADMIN_READ 审计。
- GET/PUT `children/{childId}/activity/settings`：家庭提醒设置。GET `admin/activity-types`，POST/PUT `admin/activity-types[/{id}]`：管理类型；修改需要 ACTIVITY_TYPE_MANAGE。GET `admin/activity-references`：只读参考，不提供写入接口。

以上均以 `/api/v1/` 为前缀。记录列表有日期、活动类型/强度/户外/MVPA 过滤及分页（每页最多 100）。OWNER、ADMIN、GUARDIAN 可写，VIEWER 只读，PICKUP_ONLY 和非成员拒绝访问；资源 ID 接口依所属儿童检查权限。

## 趋势与目标

7/30/90 天趋势返回逐日空缺、独立活动/屏幕有效天数和覆盖率、各指标均值样本、自然周分组、类型次数与种类数、户外天数、家庭目标达标率及工作日/周末均值。达标率只使用“目标有效且指标已记录”的日期。缺失日期中断连续低活动/屏幕超限序列。类型种类数仅描述记录结构，不代表医学健康评分。

WHO 每个年龄段的来源、版本和日/周平均口径单独返回；家庭目标不冒充系统参考。Daily Task 支持 MIN_TARGET、MAX_TARGET、BOOLEAN_TARGET；Screen 默认 MAX，35/60 表示已用 35、剩余 25，不是完成度 58%。未记录不完成；手工完成、跳过和取消不被自动刷新覆盖。

来源目标任务保存生成时的目标值快照；编辑目标不改写既有任务，下次生成采用新值。专业趋势对家庭目标的比较使用当前有效目标定义，与历史任务快照各有明确含义。目标自动任务尊重现有 daily taskAutoGenerateEnabled 设置。

## 课程实际参与

POST `children/{childId}/schedules/{scheduleId}/record-as-activity` 必须传 `actualParticipationConfirmed=true` 和实际活动内容。校验儿童归属、课程状态、星期和有效期，禁止同次课程重复记录。课程页提供确认表单；时长虽预填计划值，只有用户明确确认实际参与后才写入。安排/接送计划不会自动变为实际运动。

## Web、Admin 与通知

`/app/children/:childId/activity` 提供运动/户外/屏幕快速录入、精确时间高级区、最近与收藏类型、历史分页筛选/编辑删除、独立统计、ECharts 趋势与目标线。`activity/settings` 配置家庭目标和提醒；Dashboard 区分未记录与实际分钟，并展示家庭目标状态和屏幕剩余/超出值。

Admin 的 activity-types、activity-records、screen-records、activity-references 页面分别用于类型维护、显式儿童查询与只读权威来源。类型默认 MVPA 根据配置强度推导，不接受任意前端布尔覆盖；修改保留历史 Session 快照。类型管理需要独立平台权限，家庭 Owner 身份不等于平台管理员。

告警的样本门槛、日期窗口、配置、去重和通知一致性限制见 [Activity 告警规则](activity-alert-rules.md)。未来设备数据可复用 source_type、external_source_id、data_quality 与 UTC 区间字段；当前不接设备、GPS、心率或卡路里估算，不能将 MANUAL 数据标为设备测量。

## 来源与质量接入约定

`ActivitySourceType` 定义 MANUAL、PARENT_REPORTED、COURSE、DEVICE、APPLE_HEALTH、HEALTH_CONNECT、SMART_WATCH、IMPORT、PICKUP。当前家庭录入固定为 PARENT_REPORTED，课程确认固定为 COURSE；其他类型仅为未来可信后端适配器预留，不代表这些集成已经实现。家庭写入 DTO 不接受来源、外部 ID 或质量字段。

`ActivityDataQuality` 定义 EXACT、USER_REPORTED、ESTIMATED、DEVICE、IMPORTED，以及明确零屏幕观察专用 REPORTED_ZERO。来源说明数据来自哪里，质量说明记录依据；有开始结束时间不等于设备测量或医学准确。家长填写完整时间仍为 USER_REPORTED，只有时长的快速记录为 ESTIMATED。

未来接入必须验证来源授权、时区、日期、时长、完整 UTC/本地时间字段和分类，然后通过统一重算链路写入。`(child_id, source_type, external_source_id)` 唯一键防重复；逻辑删除后仍保留此键，不能靠重复导入悄悄复活已删除记录，需要未来显式恢复策略。此阶段不提供导入或恢复 API。

待办与验证证据见 [实施进度](activity-implementation-plan.md)。
