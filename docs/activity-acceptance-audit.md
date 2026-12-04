# Phase 8 — 原始 111 节验收审计

审计依据：附件 `5960cdfc-8b49-495d-b885-1e1cb69c479a/pasted-text-1.txt`，2026-09-08。
这不是缩减后的需求清单。当前结论：**阶段尚未完成**；“已核对”指该行有相应实现与证据，并不替代最终全量构建及未关闭项。

## 证据索引

- S：`sqls/upgrade/V020__activity_core.sql`、`sqls/full_schema.sql`、Compose 的 020 挂载；两个新库 `activity_acceptance_full_20260908` / `activity_acceptance_upgrade_20260908` 均为 70 表、20 版本，列/索引差异 0。本轮另比对 CHECK 与外键定义（含删除/更新行为），全部一致；Activity 类型19行、标准2行、年龄范围5行、平台权限10行、角色授权25行、schema_version20行逐值相同（排除安装时间戳）。 |
- C：ActivitySessionService、ActivitySessionTimeService、ActivityIntensityEvaluator、ActivityCalculationService、TimeIntervalMergeService；实际读源码核对。
- I：ActivityDailySummaryService、DailySummaryService、ActivityTaskIntegrationService、DailyTaskEvaluationService、TimelineService、ActivitySessionService.recordCourse。
- R：WhoActivityReferenceProvider、ActivityTargetService、ActivityTrendService、ActivityRuleEngine、ActivityAlertService、ActivityReminderService、ActivitySettingService。
- A：ActivityController、ActivityTargetController、ActivityAdminController、ActivityTypeService、ChildPermissionService；平台/家庭权限不混用。
- U：ActivityView、ActivitySettingsView、ActivityTrendChart、DashboardView、CourseView、AdminActivityView 与路由/布局。
- T：ActivityCalculationTest、ActivitySessionTimeTest、ActivityTaskComparisonTest、ActivityRuleEngineTest、ActivityReminderTest、ActivityMySqlTest；测试源码与真实 MySQL 运行结果。
- B：`web/e2e/activity.spec.ts`（4 项桌面/手机）；`activity-lifecycle.spec.ts`（4 项桌面/手机）；前者含快速录入/设置/MAX/Dashboard/Admin，后者含精确屏幕/合并/删除/零观察/课程确认/角色限制。两组专项已分别通过；最终全站合并回归另记。
- D：activity-module.md、activity-calculation.md、activity-reference.md、activity-alert-rules.md、screen-time-module.md、README、IMPLEMENTATION_SUMMARY。

## 逐节核对

| 节 | 原始要求 | 当前结论与证据 |
| --- | --- | --- |
| 1 | 分析现有平台、复用基础设施 | 已核对，C/I/R/A 复用 Child、权限、时区、Daily、Task、Timeline、Alert、Audit；未引入另一套消息或调度架构。 |
| 2 | Activity Core V1 的 25 项能力 | 实现已连接；最终验收仍受本表未关闭项限制，不单凭八张表宣称完成。 |
| 3 | 明确不做设备/GPS/医学等，预留接入 | 当前无设备/GPS/心率/卡路里系统；S 有 source/external ID/UTC 字段。来源/质量预留已实现并验证，见53/54。 |
| 4 | 专业 Session → Daily Summary 真源 | 已核对 I；Activity 不直接写 Daily SQL，历史手工值不混入专业趋势。 |
| 5 | Session、Summary、Target、Reference、Trend、Rule 模型 | 已核对 S/C/I/R；与既有 Task/Timeline/Alert 联动。 |
| 6 | 可管理 Activity Type 数据字典 | 已核对 S/A；活动代码不是 Java 活动枚举，唯一键和可审计管理 API。 |
| 7 | 至少 18 种指定种子 | 已核对 S/T，19 种包含全部指定类型及 OUTDOOR_GENERAL。 |
| 8 | Activity Category | 已核对 ActivityCategory 与种子；首版一个主分类。 |
| 9 | Activity Session 字段 | 已核对 S、ActivitySession；事件时区、UTC、来源、质量、审计和类型快照。 |
| 10 | 开始时 Child Local Date | 已核对 C/T；精确表单保存后使用服务端返回日期，B 有前一天开始的断言。 |
| 11 | 强度分级与普通家长文案 | 已核对 ActivityIntensity/U，保留 UNKNOWN，不要求 MET。 |
| 12 | 服务端判断 MVPA | 已核对 C/T；由输入强度或类型默认强度推导，不接收任意 isMvpa。 |
| 13 | 后端计算时长，快速模式质量区分 | 已核对 C/T/B；精确模式忽略伪造 duration，快速 ESTIMATED；未来质量取值见 54。 |
| 14 | 快速活动录入 | 已核对 U/B，篮球 60 分钟＋户外在 30 秒内完成。 |
| 15 | 精确模式与可选字段 | 已核对 C/U；B 实际操作开始结束输入；地点/备注可清空。 |
| 16 | Outdoor 不等同运动 | 已核对 C/T/B，户外独立维度。 |
| 17 | 非运动户外快速记录 | 已核对 OUTDOOR_GENERAL、FREE_PLAY 分类；B 户外增加不增加运动/MVPA。 |
| 18 | 户外篮球不重复算总活动 | 已核对 C/T/B，60/60/60 而总活动60。 |
| 19 | Screen Session 字段 | 已核对 S/ScreenSession，附明确零观察字段。 |
| 20 | 屏幕设备类型 | 已核对 ScreenDeviceType/U，包含全部七种。 |
| 21 | 屏幕用途 | 已核对 ScreenUsageType/U，包含全部七种。 |
| 22 | 教育计入主动总量 | 已核对 C/T/B；学习用途由后端归教育，仍计主动并集。 |
| 23 | 背景单独统计 | 已核对 C/T；只有背景不证明主动为零。 |
| 24 | 屏幕快速模式 | 已核对 U/B，35分钟录入及50分钟编辑。 |
| 25 | 屏幕精确模式 | 已核对 U/B，18:00–18:30实际表单写入。 |
| 26 | 重复/不同类型重叠处理 | 已核对 C/T；相同精确分类冲突拦截，跨设备允许并集；快速仅时长不能虚构去重。 |
| 27 | 统一区间合并 | 已核对 TimeIntervalMergeService/T/B，30＋20重叠10结果40。 |
| 28 | 日汇总字段/唯一键 | 已核对 S/I，独立可空指标、记录数、版本、计算时间和唯一儿童日期。 |
| 29 | 各指标独立并集 | 已核对 C/D；U 新增总活动说明，趋势展示总活动与各维度。 |
| 30 | 统一 DailySummaryService 更新 | 已核对 I/T，按字段来源保护。 |
| 31 | Daily 历史兼容 | 已核对 I/D/T，MANUAL 未接管维度保留；专业删除清空，不动其他指标。 |
| 32 | Activity CRUD/quick/list/filter | 已核对 A/C/T，分页上限100；非法查询参数另有 HTTP 400 回归。 |
| 33 | Screen CRUD/quick/list | 已核对 A/C/T/B，额外提供单记录 GET。 |
| 34 | Today/日期 Summary API | 已核对 A，返回 summary、sessions、targets、reference 及儿童当地日期/时区。 |
| 35 | 7d/30d/90d 趋势 API | 已核对 R/T；逐日含教育屏幕，空缺保留。 |
| 36 | 七日独立样本/平均/达标 | 已核对 R/T；Metric.average/sampleDays，targetAttainment 含各类型 metDays/sampleDays/rate。 |
| 37 | 三十日周均/连续天数/达标率 | 已核对 R/T；U 周表补各指标周均及样本天数，最新24项浏览器回归通过。 |
| 38 | 可追溯年龄参考 | 已核对 S/R/D，来源、版本、标准代码、核实日期及口径。 |
| 39 | 权威来源核验 | WHO 官方链接与版本见 D；此前已联网核验，最终需保留来源证据，非散落年龄硬编码。 |
| 40 | ActivityReferenceProvider | 已核对 R，按年龄匹配2019/2020，不让2020遮蔽低龄2019数据。 |
| 41 | 家庭目标模型 | 已核对 S/R/T，时间有效期、值、来源、审计。 |
| 42 | 五种 Target Type | 已核对 ActivityTargetType/U。 |
| 43 | 参考与家庭目标分离 | 已核对 A/R/U；家庭 API 固定 PARENT_DEFINED，不允许冒充专业定义。 |
| 44 | Rule Engine 输入输出 | 已核对 R，Context 与 Candidate 对应原始要求，不在 Controller 写计算规则。 |
| 45 | 七种 Alert Type | 已核对 AlertType/R/T；复用通用 Alert。 |
| 46 | 单天不足不严重告警 | 已核对 R/T，闭合日期＋可比较样本门槛，低活动 NOTICE。 |
| 47 | 连续屏幕超限才升级 | 已核对 R/T，单天 NOTICE，连续三天 WARNING。 |
| 48 | 缺失不当零/coverage | 已核对 C/R/T/B；显式零屏幕与缺失不同。 |
| 49 | Session 自动评估任务 | 已核对 I/T/B；户外目标完成及删除回退。 |
| 50 | MIN/MAX/BOOLEAN | 已核对 TaskComparisonType/I/T/B；未知不完成，手工状态保护。 |
| 51 | Course 显式实际参与 | 已核对 I/T/B；勾选前不计入，确认后40分钟，默认强度 UNKNOWN。 |
| 52 | 步行接送仅预留来源 | 已核对 source字段；没有自动将 Pickup 推断为运动。 |
| 53 | 来源类型 | ActivitySourceType 明确全部取值，服务端设置家庭/课程来源；D 已说明来源授权和外部 ID 约定。真实 HTTP 测试验证家庭请求伪造来源、质量、external ID 均不能写入。 |
| 54 | EXACT/USER_REPORTED/ESTIMATED/DEVICE/IMPORTED | 已补齐枚举及 SQL 时间约束，完整区间支持 EXACT/USER_REPORTED/DEVICE/IMPORTED，纯时长支持 ESTIMATED/DEVICE/IMPORTED；真实 MySQL 验证合法组合、部分时间拒绝、无时间 EXACT 拒绝及重算保留质量。不代表设备集成已实现。 |
| 55 | Timeline 控噪 | 已核对 I/T/B，每儿童每天一条摘要，删除移除、再录恢复。 |
| 56 | 复用事件类型 | 已核对 I，复用 EXERCISE；不逐条刷屏幕事件。 |
| 57 | Dashboard 与目标状态 | 已核对 U/B，独立分钟、目标差额、屏幕剩余/超出。 |
| 58 | Activity 菜单/路由 | 已核对 U/B，家庭菜单及指定路径，Pickup Only 隐藏入口。 |
| 59 | 儿童年龄/今日卡片 | 已核对 U/B，年龄、日期、四个主要指标。 |
| 60 | MAX 不是完成百分比 | 已核对 U/B，35/60达标、剩余25，50/60剩余10。 |
| 61 | 常用活动快速选择 | 已核对 U/B，类型、时长、强度、户外。 |
| 62 | 最近与收藏 | 已核对 U，按用户/儿童 localStorage 隔离；最新桌面/Pixel 5 测试验证收藏后刷新仍收藏且篮球排首位。 |
| 63 | 屏幕 Tab 与学习/总量 | 已核对 U/B，设备用途列表、主动/教育/背景。 |
| 64 | Quick Screen 设备/用途 | 已核对 U/B。 |
| 65 | ECharts 7/30趋势 | 已核对 U/B；总活动线已补，最新前端构建和24项浏览器回归通过。 |
| 66 | 家庭目标参考线 | 已核对 ActivityTrendChart，按每个日期有效目标展示虚线，不伪造 WHO 单日阈值。 |
| 67 | 周结构 | 已核对 R/U/T，次数、种类、户外天数、MVPA达标、屏幕超目标天数。 |
| 68 | Diversity仅信息 | 已核对 U/D，不转为健康评分。 |
| 69 | 工作日/周末 | 已核对 R/U/T，分别样本均值与规则门槛。 |
| 70 | 可选用途占比图 | 首版用设备/用途历史及教育/背景汇总，不做可误加的重叠用途百分比；原文“可以”非强制饼图。 |
| 71 | Activity Settings | 已核对 U/B，家庭目标与提醒持久化。 |
| 72 | 下午户外提醒 | 已核对 R/T，默认关闭；需要家庭目标与已记录值，按儿童时区。 |
| 73 | Screen 80%/100%与连续提醒 | 已核对 R/T，配置化、独立去重桶、默认关闭。 |
| 74 | 四个 Admin 页面 | 已核对 U/B，桌面手机实际访问。 |
| 75 | 类型新增/修改/停用 | 已核对 A/U/T/B，默认MVPA随默认强度推导而非任意布尔。 |
| 76 | 参考初期只读 | 已核对 A/U/T/B，没有写入接口；POST为405，不开放SUPER_ADMIN编辑权威表。 |
| 77 | 敏感修改/管理员查看审计 | 已核对 A/R/T，类型/目标/记录审计、Admin_READ及创建/更新人。 |
| 78 | 顺序新增迁移 | `git ls-files sqls/upgrade` 确认追踪版本V001–V017；`git diff --name-only -- sqls/upgrade` 为空。V018/V019为此前工作区开发，当前阶段追加V020，未改已追踪历史迁移。 |
| 79 | 空库执行 full_schema | 已验证 S，两库成功；不是仅静态比较。 |
| 80 | 所需索引 | 已核对 S；精确区间索引用UTC边界，不用可能DST歧义的本地 started_at。 |
| 81 | 全链路重算 | 已核对 C/I/R/B，方法命名采用SessionTime/Intensity＋DailySummary.recalculate，功能对应要求，不存在单独同名recalculateSession入口。 |
| 82 | 活动删除重算 | 已核对 T/B；最新桌面/Pixel 5 实际删除篮球，验证运动/MVPA归零、保留户外30与屏幕50，总活动30。 |
| 83 | 屏幕删除重算 | 已核对 T/B，删至无记录为NULL，随后明确零为0。 |
| 84 | 家庭成员并发 | 已核对真实MySQL T，儿童行锁与独立Session，保留其他Daily字段。 |
| 85 | 篮球60三维60/总60 | 已核对 T/B。 |
| 86 | 轻度户外不自动MVPA | 已核对 T/B。 |
| 87 | 篮球60＋游泳30＝90 | 已核对 ActivityCalculationTest 与并发MySQL用例。 |
| 88 | 不重叠Screen30＋20＝50 | 已核对 T；未知时段仅估算相加且标记。 |
| 89 | 重叠30＋20＝40 | 已核对 T/B。 |
| 90 | 学习40计入总量及教育 | 已核对 T；B学习20与另一设备重叠仍教育20/总40。 |
| 91 | 背景60不计主动 | 已核对 T。 |
| 92 | 时区与跨午夜 | 已核对 ActivitySessionTimeTest/MySQL；保存时区快照不受后续儿童时区变化改写。 |
| 93 | Daily同步 | 已核对 I/T/B，独立运动/户外/屏幕值及删除重算。 |
| 94 | Outdoor60自动完成 | 已核对 T/B。 |
| 95 | Screen35≤60达标 | 已核对 T/B，页面不显示未完成或58%完成。 |
| 96 | 五个有效日不补零 | 已核对 R/T，独立均值/样本/覆盖率。 |
| 97 | 活动趋势告警与幂等 | 已核对 R/T，单天不WARNING，达样本门槛NOTICE，重复不重复创建。 |
| 98 | 六类角色与IDOR | 已核对真实HTTP T；B含VIEWER/PICKUP_ONLY页面与Course按钮限制。 |
| 99 | Course计划不等于实际 | 已核对 T/B。 |
| 100 | 全部前端交付 | U全部指定页面已有；最终视觉/交互以B与全站回归记录为准。 |
| 101 | 手机快捷15/30/45/60 | 已核对 U/B，篮球60录入计时小于30秒。 |
| 102 | 减少字段负担 | 已核对 U，默认快速录入；精确时间、地点、备注折叠。 |
| 103 | 全模块回归 | 最新clean test/package各196项、全站桌面/手机浏览器24项全部通过，均无跳过。首次浏览器19通过/5超时伴随线程停顿/时钟跳变；保留轨迹，同配置重跑24通过，不放宽断言或超时。 |
| 104 | clean test/package、frontend、Docker | **未关闭**：本轮clean test/package与frontend build均通过；Docker CLI缺失，实际build退出127，无镜像成功证据。 |
| 105 | 五篇指定文档 | D均已创建并更新；来源/质量预留约定及时间约束矩阵已修订，设备集成明确不实现。 |
| 106 | README | 已更新Activity Core/Outdoor/Screen Time及未完成边界。 |
| 107 | IMPLEMENTATION_SUMMARY | 已有Phase8各链路、测试与限制；已刷新最新196项后端、24项浏览器与212条种子数据证据，保留Docker未验收。 |
| 108 | A–L完整验收场景 | A/B/C/D/F/G/H/I/J/K/L已有T/B对应；E 已补6有效日精确测试，330/6均值55、5/6达标、第7日NULL；随最新26项Activity集成测试通过。 |
| 109 | 按阶段开发 | 现按基础→后端→联动→UI→测试/审计推进；不以本表替代未完成验证。 |
| 110 | 所有禁止项 | C/I/R/A/S均按独立真源、时区、权限、复用和非医学规则核对；不引入设备实现。质量预留、最新Schema及全表种子核对通过。 |
| 111 | 实现、实际构建、修复、最终摘要 | **未关闭**：上述缺项及Docker门槛未全部满足，保持目标进行中。 |

## 下一步必须关闭的项

1. 来源/质量约定、6有效日、收藏重载和活动删除已补齐专项证据。最新26项Activity真实MySQL测试和4项桌面/手机浏览器测试通过。
2. 最新 `activity_quality_full_20260908` / `activity_quality_upgrade_20260908` 两个新库分别执行完整SQL与V001–V020，均70表20版本；列、索引、CHECK、外键定义一致。另建未运行测试的 `activity_seed_full_20260908` 对比升级库，全部70表共212条种子逐值一致（排除安装时间戳）。
3. 最新代码clean test/package各196项、前端build、完整24项浏览器回归通过，无跳过。构建后JAR启动、健康检查200；首次浏览器环境异常批次保留为失败记录，不计作通过。
4. Docker运行环境缺失，不能声称满足镜像构建门槛；真飞书投递尚无凭据，文档已明确未联调。
