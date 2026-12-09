# children-assistantor 实施摘要


## Phase 14B — Reports & Longitudinal Record Core V1（2026-09-12）

### 已实现

- 从现有仓库继续，迁移 V033；未覆盖之前阶段的变更。新增 8 张报告表，15 类模板、24 类章节，完整脚本与 Compose 初始化链同步。
- 复用现有领域服务和快照数据：日报、周/月/季度/年度、自定义及专项报告；保留有效样本、来源和缺失值，不把未记录补为零。增加 Growth 周期首末差值和 Nutrition 任意合法周期只读汇总入口。
- 数据库异步作业、租约/token 领取、失败状态与有限重试；儿童时区的日报、周报、月报、年度计划。相同逻辑请求幂等，补录后重新生成追加修订，旧快照及哈希不变。
- PDFBox 中文 PDF（内嵌 OFL 字体、自动分页）、HTML、JSON 私有下载；按当前章节权限过滤与隔离文件缓存。删除后不可读取；审计、Notification Core 的高敏感报告就绪通知和站内动作接通。
- 家庭报告中心、详情、历史修订、原始事件/就医选择、计划设置、ECharts 快照图表、长期档案；管理端作业元数据、授权正文查看、模板启停/克隆版本。沿用现有 Vue/Spring/MySQL，不创建另一个网站。
- 长期档案筛选既有 Timeline 重要事件，排除普通日常任务/饮食/屏幕和私人/管理员事件，不重复存储业务事实。
- 补齐 9 篇报告文档；PDF 技能要求的中文页面渲染检查用于修正字体粗细、短尾行与跨页段落。网站技能用于沿用项目的预览与页面验收。

### 验收

- 最终两次干净构建均通过：`mvn clean test`、`mvn clean package`；最终 301 tests、0 failures、0 errors、0 skipped。报告真实 MySQL 集成测试 17 项，PDF/转义测试 3 项。
- Java 21 + MySQL 8.4 真实数据库执行 clean test 与 clean package。报告集成测试覆盖缺失值、5/7 与 3/7 覆盖、权限/来源隔离、不可变修订、模板版本、调度幂等、私有导出、通知去重、并发领取、租约耗尽和软删除后重新创建。
- 两个独立空库分别执行 full_schema 和 V001–V033，均 129 表、33 版本，列定义/索引差异 0，15 个模板种子完整。
- 前端 11 项单元测试通过、生产构建通过；仍有既有大 chunk 提示，未宣称消除所有体积优化问题。
- 报告专属 Playwright 桌面/手机 4 项通过，包含真实 PDF 下载、未认证下载 401、修订保留与管理端。整站首轮 41/42 通过；发现 Daily 初始化/日期切换响应竞态并添加加载保护和过期响应丢弃，整站复验 42/42 全部通过。
- 当前环境没有 Docker/Podman，未声称完成镜像构建；没有真实飞书/推送凭据，未声称完成外部渠道实际送达。

### 必须保留的边界

- 上一阶段完整 Diagnosis、Medication、Lab、Examination、Follow-up 仍未交付，Health 生命周期也不是本阶段补齐；报告明确 PARTIAL/NOT_AVAILABLE。这些历史需求没有被宣称全部完成。
- 没有 AI 总结、自动诊断、药物/训练处方或匿名分享。通知内容不包含临床正文。
- 数据质量无法由现有来源可靠归一化时为 UNKNOWN，原始来源保留于结构化数据；全域质量分布图尚未实现。事件型章节覆盖率为 null，不视为每天都应有一次事件。
- PDF 使用简化事实行，不复制所有浏览器图表；页面图表覆盖身高、睡眠、活动/户外、屏幕、能量，其他指标保留数据行/JSON。模板管理目前是启停和版本克隆，不是自由排版编辑器。
- 报告列表与来源选择当前各返回最多 200 条；长期档案最大 25 年/10000 事件，超限明确要求缩短范围。大型历史分页与长期离线补调度可继续扩展。
- 单一 Health Episode 的关联事实在 HEALTH/MEDICAL；默认 Timeline 表示选定周期的共享记录，不能解读成同一疾病导致的全部事件。

## Phase 14A - Notification Core V1

2026-09-12：完成独立通知核心及 Web/Admin 集成，不替代既有 Alert／Daily Task，不新增飞书机器人。使用既有 Spring Boot、MySQL、成员权限、审计、Clock/ChildTimeService 和 Vue 布局；未引入 Kafka 等基础设施。

### 本轮实现

- Event → Recipient → Delivery；21 类通知、接收人策略、隐私下限、模板版本与已渲染快照；稳定幂等键与独立聚合窗口。
- IN_APP 和标准 Web Push Provider；P-256 ECDH / HKDF / AES128GCM、ES256 VAPID；每设备独立订阅、主动权限请求、退出／取消订阅、410 停用、敏感锁屏通用文案、安全同源 Service Worker 点击。
- 全局／类别／儿童偏好、跨午夜及 DST 静默、用户／儿童时区、WARNING 可选例外、系统与用户双重 CRITICAL 授权。
- 数据库行锁／租约／claim token、有界指数重试、到期与取消、发送前来源和权限复核；多 worker 不重复领取同一队列记录。外部投递仍是 at-least-once，SENT 不等于设备已展示。
- 个人收件箱、未读铃铛、已读／批量已读／全部已读、显式确认与安全动作；他人 ID 不可读，家庭成员退出后历史正文隐藏。
- 现有 Alert Sender 事件接入及有界修复，接送状态事实接入，DailyTask 和医疗来源内部适配；不重算既有业务提醒时间。
- 系统权限保护的管理查询／审计详情、追加模板版本与停用、Micrometer 计数与延迟、历史清理。
- V031 新增 9 表，V032 修复 UTC 默认值和精确幂等键；未修改既有迁移。同步 full_schema、Compose 和六份通知文档。

Sites 技能用于复用现有 Vue 页面结构与响应式验收；没有另建站点、接入外部认证或发布部署。已实查桌面通知中心和手机通知设置截图。

### 实际验收

- Java 21、MySQL 8.4.11：实际执行 `mvn clean test`、`mvn clean package`。最终 clean package 共 **281 tests，0 failures/errors/skipped**，包含真实 MySQL 集成测试。
- 通知专项覆盖 RFC 8291 官方加密向量、跨午夜／夏令时、UTC 精确往返、双成员幂等、个人渠道偏好、四条站内聚合一次 Push、503 重试、410 停用、过期／取消／权限撤销、退出后的历史隐藏、并发 worker、模板版本不改写快照、医疗取消适配与隐私下限。
- `npm run build` 通过；前端 **11** 项单元测试通过，包含 Service Worker 恶意 URL／ID 与非法 JSON；构建仍有既有大 chunk 提示，不影响完成。
- 新版后端 8080 + Vue 15173，Desktop Chrome / Pixel 5 完整 Playwright 回归 **38 passed（46.7s）**，包含原有 34 项及新增通知设置、真实收件箱、已读非确认、IDOR、管理路由切换四项。
- 独立空库执行 full_schema、另一库按 V001–V031 顺序升级，随后两者执行 V032；均为 **121 表、32 版本**，全部列／索引元数据 2702 行逐项相同。完整初始化文件已追加相同 V032。
- `git diff --check` 通过。保留工作区原有未提交内容，未创建提交或覆盖历史工作。

### 尚未完成的外部验收与依赖

- Docker / Podman 在本机不存在，无法实际构建容器，不宣称 Docker 验收通过。
- 没有生产 VAPID 密钥和真实浏览器订阅，尚未完成真机 Push 收到／点击闭环。协议向量、模拟 Provider 与 Service Worker 测试不等于真机验收。
- Medical Intake／Followup／Lab Recheck 的前置业务工作流仍未齐备；本轮只提供受限内部通知／取消适配和测试，不宣称用药、复诊模块已完成。既有 Medical Visit 不能替代这些依赖。
- Alert 修复只覆盖最近一天、每批 200 条，不是长期业务 outbox；已有 Alert 同 ID 重提保持幂等。完整长期重放、未来渠道和完整医疗业务接入仍需后续实现。

文档：[架构](docs/notification-architecture.md)、[Provider](docs/notification-provider.md)、[Web Push](docs/notification-web-push.md)、[偏好](docs/notification-preferences.md)、[安全](docs/notification-security.md)、[业务接入](docs/notification-integration.md)。

## Phase 12 - Development & Behavior Core V1

2026-09-12：新增 V029/V030，17 张发展领域结构化表；完整库与逐条升级均为 112 表、30 版本，列、索引、CHECK、外键逐项一致。Java 21 实际执行 `mvn clean test` 与 `mvn clean package`，全量 262 项测试，0 failures/errors/skipped，包含真实 MySQL。Vue 类型/生产构建和 8 项 CSV 单元测试通过；完整浏览器回归结果见下方最终验收记录。

已实现发展领域/里程碑来源版本、追加观察与首次达成、行为/情绪/社交、学校/学习画像/学习观察/学科进展/适应、兴趣优势及课程引用、专业评估与领域原始分、共享私有附件、历史月龄、摘要/7d30d90d1y 趋势、温和规则、明确复查与主动练习 DailyTask、选择性 Timeline、权限审计及家庭 Web/Admin。管理端支持 JSON/CSV 原子新版本导入，旧版本不覆盖；普通观察不刷主时间轴，缺失值不补零，教师与家长来源不合并。课程删除后兴趣引用保留，未知开始日期可空。

新增真实数据库测试覆盖 11 类资源、追加历史/历史月龄、来源隔离、六角色、私有附件、跨儿童关联、原报告值、规则去重与关闭、主动任务幂等、课程删除和版本原子性；规则单元测试覆盖来源/活动不混合、同一天不冒充多天、少样本及无诊断措辞。

依据 Sites 技能复用现有 Vue/Spring/MySQL 与私有附件组件，采用短观察表单及可展开补充字段，验证桌面/手机布局，不新建或发布站点。新增 8 份领域文档，详见 [发展模块](docs/development-module.md)。没有装载未经核验的临床里程碑或量表题库；默认分类不等于医学标准。Docker/Podman 不可用、真实飞书凭据未提供，不能宣称容器/群发送验收完成。Phase 9/10 既有医疗缺口保留明确说明，不将本阶段关系引用当作前置阶段已完成。

最终浏览器验收：显式统一 API_TEST_URL=http://localhost:8080 与 WEB_TEST_URL=http://localhost:15173，使用独立空库和测试管理员，全量 Playwright 34 项全部通过，0 失败、0 跳过（54.4 秒）。覆盖新增家庭来源筛选、未知兴趣日期、专业评估私有上传、Admin JSON/CSV 新版本与保留旧版本，以及原有 Auth/Member/Course/Pickup/Daily/Growth/Nutrition/Allergy/Activity/Sleep/Preventive 流程。首轮部分历史测试误用默认 18080，已停止并统一地址重跑，未通过放宽断言或跳过测试获得结果。桌面与手机截图已检查。最终前端构建保留既有大分包警告，不影响成功。

## Phase 11 - Preventive Care Core V1（恢复并补齐核心链路）

2026-09-12：Java 21.0.12.1 干净打包通过，50 个测试类、245 项测试，0 failures/errors/skipped，包含真实 MySQL。新库 full_schema 与 V001–V028 顺序升级均 95 表、28 版本；列、索引、CHECK、外键元数据逐项一致。Vue 类型/生产构建与 CSV 解析 5 项测试通过。

补齐疫苗来源/地区/版本计划、记录与提醒；Vision/Refraction/SE、眼轴/处方；FDI 牙位/牙科事件；Physical Exam 类型化指标及真实 Growth/Vision；Medical 共享私有附件；四域 Summary、Task/Alert/Scheduler、Timeline、Web/Admin。保留缺失值、独立眼别和测量来源，不生成医学诊断。

原临时 JDK 21 已损坏，本轮重新下载官方 Temurin 21 并核验 SHA256，最终构建使用 Java 21，没有更改系统默认 Java。六类角色的四域和附件读写已做真实数据库测试；Admin 查询审计、跨儿童归属、删除后不可下载、任务/告警去重与重开均覆盖。没有真实接种时间表种子；Docker/Podman 不可用、真实飞书凭据未配置，不能宣称容器或群发送验收通过。详见 [Phase 11 交付说明](docs/preventive-care.md)。

最终 Playwright 全量回归：桌面/手机共 30 项全部通过，0 失败、0 跳过（2.6 分钟）；包含视力 CRUD、真实 Growth/Vision 体检详情、私有附件、Admin JSON/CSV 新版本发布，以及原有认证、家庭协作、Daily、Growth、营养、计划、活动、睡眠。活动日期选择场景另外连续重复 6 次通过。修复了测试依赖旧食品数据、凌晨未来醒来时间、重复名称误判发布成功及 Escape 中止刷新等问题；未放宽业务校验或跳过失败测试。依据 Sites 技能保留既有 Vue/Spring/MySQL 架构，复用组件并验证移动布局；未部署新站点。生产构建仍有既有大分包体积警告，不影响构建通过。

## Phase 10 - Medical Core V1（首批Visit，未完成）

本批最终验证：全量`mvn test`215项通过，无失败/错误/跳过；全新完整建库与V001–V022升级均79表22版本，列/索引/CHECK/外键一致。未执行本阶段最终clean构建或Web验收，不能视为整个Phase10完成。

- 核实Phase9仍缺Episode生命周期/聚合页面等前置能力，未将附件前言当作完成证据；完整范围见docs/medical-implementation-plan.md。
- V022新增就医记录表，同步full_schema/Compose，未修改V001–V021。结构化就医字段、儿童时区/UTC快照、同儿童Episode组合外键。
- MedicalVisitService/Controller提供CRUD/分页、显式Admin查询；Owner/Admin管理、Guardian可创建/读取，Viewer/PickupOnly禁止。列表/详情/修改/删除均审计。
- 完成就医才写GUARDIAN_ONLY Timeline，更新幂等、删除移除；未来计划可存，未来实际就医拒绝。没有自动诊断或处方。
- 首批真实MySQL就医3项及成员权限6项通过；完整后端回归结果待后续记录。没有Phase10前端、最终clean构建、Docker或完整医疗流程验收。
- 未完成Diagnosis/Advice、Medication/Intake调度、Lab/Examination、Followup、Episode聚合与依赖补全、Medical Web/Admin、完整医疗HTTP/浏览器回归和其余领域文档。共享授权附件已由 Phase 11 补齐，不能以 Visit 或附件链路代替整个 Phase 10。

## Phase 9 - Health Event Core V1（第一批实现，未完成）

最新症状批次全量回归：45类、212项`mvn test`通过，0 failures/errors/skipped；最新完整SQL与升级链新库均78表21版本，列/索引/CHECK/外键/所有种子数据一致。尚无Phase9完整浏览器或最终clean构建验收，整个阶段仍未完成。

后续同轮推进：新增SymptomService/Controller的CRUD、分页筛选、Observation、resolve，保留独立初始/当前严重度；恢复/删除仅重算受影响日期，保留观察历史。新增单条症状跨四天真实MySQL生命周期测试通过。以下211项为体温基础批次全量测试记录，最新症状批次结果另列，不能将未完成的Episode/Web/规则算作已交付。

- 新增V021、full_schema与Compose同步：SymptomDefinition、Episode、SymptomRecord、SymptomObservation、Temperature、HealthObservation、Bowel、HealthDaily八表，23种症状种子。未修改历史V001–V020。
- 新增领域实体/Mapper、HealthTimeService、HealthCalculationService、HealthDailySummaryService、TemperatureService及TemperatureController；体温CRUD已接通DailySummaryService，采用当天最高值兼容旧Daily字段，同时HealthDaily保留最新值和测量部位。
- 儿童本地时间/UTC快照、未来/出生前/DST异常校验；症状跨日及历史观察严重度的纯计算；NULL不冒充无症状，未装载临床参考时不凭体温自动标发热。
- 独立Health读写/诊断修改动作；Viewer只读、PickupOnly禁止，Owner/Admin专有诊断修改能力已预留。Episode组合外键及服务校验阻止跨家庭关联。
- Daily按症状、发热、体温、排便、食欲、精神、心情分别记录来源并保护；删除最后体温清空对应值、不覆盖其他字段。Daily前端禁用专业接管字段并标注最高体温口径。
- 验证：全量`mvn test`为45个测试类、211项通过，0 failures/errors/skipped；前端`npm run build`通过。新`health_full_20260908`和`health_upgrade_20260908`分别执行完整SQL/V001–V021，均78表21版本23症状；列/索引/CHECK/外键一致。
- 本批没有运行Phase9浏览器验收或最终clean test/package，不把旧版运行服务当新API部署证明；未安装Docker或迁移既有数据库。
- 未完成：症状及Episode生命周期API、Observation/Bowel写入、Health day/trend、诊断权限审计链路、Rule/Reference、复测任务、主Timeline/Episode Timeline、完整Web/Admin、全场景浏览器和最终构建。完整范围保留于docs/health-implementation-plan.md，不能以当前体温链路替代108节需求。

## Phase 8 - Activity Core V1（开发中，未完成）

- V020 与完整建库/Compose 已同步：类型、活动/屏幕记录、日汇总、标准/年龄范围、家庭目标和设置，共 8 张新表。隔离库全新建库与顺序升级均成功，70 张表、20 个版本，列与索引定义比对一致。
- 已实现 UTC 区间合并、独立维度计算、估算标记、未记录 null、儿童时区及夏令时校验；WHO 2019/2020 数据保留来源、版本与日/周口径。
- 已提供家庭目标 CRUD 和儿童参考 API，复用家庭权限、行锁与审计；并发重复目标、日期重叠、清空结束日期、资源越权均有真实 MySQL 测试。
- 已继续接通 Activity/Screen CRUD、日汇总、Daily 来源保护、三种 Task 比较、每日 Timeline、独立样本趋势及 Course 显式确认入口；对应真实 MySQL/API 用例已扩展。Daily MAX 展示和课程确认 UI 已通过前端构建。
- 专用 Activity Web/Admin、规则/调度、显式零屏幕观察已实现；新增样本门槛、80%/100% 屏幕提醒、连续超限、户外提醒、统一调度隔离及去重测试。当前后端完整测试/打包为 192 项全通过，尚不代表完整阶段验收完成。
- 家庭端桌面/手机快速录入、独立运动/户外计算、屏幕 MAX 任务、历史编辑、趋势、设置、Timeline 与 Dashboard 目标状态已通过新增浏览器用例。修复保存后输入框残留禁用、趋势请求干扰加载，以及 Dashboard 缺少目标状态；同时修复 Admin 宽表格撑开移动视口导致弹窗保存按钮不可点击。Activity 专项桌面/手机 4 项全部通过（含类型新增/停用、显式儿童查询、只读参考）。
- 最新两个空库全量/顺序升级均为 70 表/20 版本，列和索引差异均为 0。完整剩余验收项见 [Activity 实施进度](docs/activity-implementation-plan.md)，通知一致性限制见 [告警规则](docs/activity-alert-rules.md)。
- 此前全站 Playwright 桌面/手机20项通过，移动端活动/管理参考页截图已检查；后续增加生命周期专项和111节审计，最新结果见下。
- 后续生命周期专项4项（桌面/手机）已通过，补精确屏幕重叠、删除/零观察、课程显式确认及VIEWER/PICKUP_ONLY页面验收；修复精确记录保存后查看日期未跟随服务端归日的问题。新增请求参数400回归后，最新完整后端测试/打包193项全通过，前端构建通过。
- 合并回归进一步修复快速连续删除时旧历史行仍可操作的问题；删除确认/请求/刷新全过程忙碌保护，历史操作禁用。页面新增总活动维度及每周MVPA/户外/屏幕均值和样本数，避免仅后端提供而界面不可见。
- 修复提醒保存期间打开目标弹窗导致分钟输入框残留禁用的竞态后，全站桌面/手机 **24项浏览器测试全部通过，无跳过**；最新前端构建通过，后端完整clean test/package为193项全通过。仍不宣称整个Phase8已完成。
- [111节验收审计](docs/activity-acceptance-audit.md) 已建立，明确保留未来数据质量取值、六个有效日精确样例、收藏/活动删除浏览器断言以及Docker门槛，未将相近用例冒充全部达成。

## Phase 7 - Sleep Core V1（最终验收进行中）

- V019 新增 Session、Awakening、Sleep Daily、标准/年龄范围、家庭目标六张表；完整 SQL 与顺序升级各建 62 张表、19 个版本，994 项列定义与 334 项索引记录一致。
- API 支持记录与夜醒 CRUD、按日期/类型查询、日摘要、重算、7/30/90 趋势、参考与目标、受 CHILD_READ 保护并审计的 Admin 查询。
- Calculator 使用事件时区快照和 UTC 重叠边界，计算夜醒扣除、潜伏期、卧床与 BigDecimal 效率；Daily Summary 经唯一汇总入口同步，历史夜间语义保留。
- 圆周时间均值、标准差、周末差异、逐指标样本、家庭目标与权威参考分别建模。规则复用通用 Alert，单晚不发严重告警、同周同类去重。
- 目标入睡任务独立于数值时长 evaluator；提前提醒复用 Daily 调度，支持提前量跨午夜；Timeline 一条 Session 一个 GUARDIAN_ONLY 快照。
- Web 包含快速/高级表单、夜醒编辑、三类趋势图、睡眠区间、目标设置、Dashboard 和 Admin 搜索。已修复浏览器实测发现的设置页 aria-disabled 残留。
- 完整后端回归为140 tests、0 failures/errors/skipped；全站桌面/手机16项浏览器用例全部通过，包含Admin Sleep查询。覆盖规则门槛、真实HTTP角色/Admin审计、全部年龄参考边界、7/7平均545分钟及手工任务状态保护。
- 已执行 clean test、clean package、前端生产构建；Docker 命令不可用。真实飞书凭据未配置，本阶段不宣称完成真实群投递。
- Known limitations：设备来源仅预留，夏令时歧义当地时间拒绝，主观手工时间有误差；月历、周末不同目标、课程自动推算不是本阶段必需扩展。
- Next phase：在容器构建门槛通过后再讨论设备导入、恢复外部来源幂等记录和更丰富的作息设置。逐项审计见 docs/sleep-acceptance-audit.md；当前不标记目标完全完成，仍需可用Docker环境完成镜像构建验证。

### Activity 来源与质量验收补充（2026-09-08）

最新最终源验证：`mvn clean test` 与 `mvn clean package` 各196项全部通过，无失败/错误/跳过；Vue生产构建通过，新JAR健康检查200。全站桌面/手机浏览器24项通过（同配置首轮受线程停顿/时钟跳变影响19通过5超时，轨迹保留，完整重跑未放宽断言）。全70表种子逐值对比共212条一致，排除安装时间戳。Docker build再次返回127，无Docker或已检查替代运行时；该必需验收门槛仍未关闭，Phase8不标记完全完成。以下“仍待完成”是此前批次状态，以本段和逐项审计为最新证据。

- 明确 ActivitySourceType / ActivityDataQuality 契约，家庭服务使用枚举常量设置来源与质量；补齐 EXACT、DEVICE、IMPORTED 的数据库时间约束和来源文档，不开放设备集成。
- 新增真实 MySQL 测试验证合法质量/时间组合及异常组合拒绝、重算不改质量；真实 HTTP 请求不能伪造设备来源、质量或外部 ID。Activity 集成测试26项全部通过，含6有效日均值55及5/6达标场景。
- 收藏刷新排序和篮球删除重算在桌面/Pixel 5共4项浏览器测试通过。
- 最新完整SQL与V001–V020分别在两个新库成功执行，70表20版本，列/索引/CHECK/外键一致。该批变更后的最终全量clean构建和种子逐值核对仍待完成；Docker门槛仍未关闭。

## Daily / Daily Task / Timeline 历史需求复核（第 5 个会话，2026-09-08）

最新续接复核：重新完整核对原始 75 节 Daily 附件与当前实现，确认字段级 PATCH、协作并发、任务/统计/设置/调度、Growth/Pickup Timeline 和 Web/Admin 已落地，无需重复建设。本次重新执行定向后端 51 项及完整 `mvn test` 194 项，均无失败、错误或跳过；桌面/Pixel 5 的 Daily/Growth 浏览器 4 项通过，`npm run build` 通过。本轮仅补充复核证据与历史迁移版本说明，没有重复修改业务代码；没有重跑 clean/package。Docker 构建实际执行仍因缺少 CLI 返回 127，真实飞书群投递仍未验收。详见 `docs/daily-restoration-audit.md`，后文各组测试数字属于此前不同批次的历史记录。

再次复验（当前含 V019/V020 后续开发的工作区）：修复共享提醒入口中 Sleep/Activity 扫描失败阻断 Daily 的问题，并新增模块间异常隔离测试；同时修复全量 HTTP 回归发现的不支持方法误报 500（现在返回 405 并保留 Allow）。`mvn clean test` 和 `mvn clean package` 均通过，192 tests、0 failures/errors/skipped；前端生产构建通过；Daily 协作及 Growth 联动专项桌面/手机 4 项浏览器用例全部通过。Docker CLI 仍缺失，真实飞书投递未联调。下述 109 项/12 个用例为此前该阶段验收记录，不应与本次新增测试数量混淆。

对照原始 75 节附件完成复核，详细映射见 `docs/daily-restoration-audit.md`。V010–V012、V014–V015 及 Daily API、任务、Timeline、汇总、调度、Web/Admin 主体已经存在；本轮补齐以下缺口：

- 专业汇总入口兼容调用者已有的 REPEATABLE READ 事务：儿童行锁后先原子确保记录存在，再当前读并写入所属字段，避免旧快照导致首次记录不可见；真实双事务验证保留奶量、运动及准确的创建/更新人。
- 任务重置/跳过显式清空完成数值；模板可清空目标、单位和结束日期，历史实例仍保留原快照。
- 未记录提醒和综合缺失提醒独立生效；调度按儿童当地日期执行，一个儿童失败后仍处理后续儿童。
- 页面直接记录“无症状/未发热”，加载期间禁止编辑；修复设置页异步加载覆盖用户输入，以及省略空字段时残留旧时区的问题。
- 新增 Daily API 权限、IDOR、Admin 审计、五天样本统计，以及真实 Pickup → Task/Timeline、重要 Alert 过滤、设置/协作浏览器用例。
- 本轮无 Schema 变化；新库分别执行 full_schema.sql 与 V001–V018 均得到 56 张表、18 个版本，列差异和索引差异为 0。项目名核查完成，历史数据库名与 Java 命名空间按兼容约定保留。
- 手机端今日任务前置，按“任务 → 记录 → 七日统计”排列，符合快速打卡入口要求。
- 实际验证：Java 21 + MySQL 8.4.11 完整测试与打包成功，最终 `mvn clean package` 为 109 tests，0 failures / errors / skipped；Vue `npm install`、类型检查与生产构建成功；桌面 Chrome 与 Pixel 5 共 12 个端到端用例全部通过。Docker CLI 不可用，真实飞书群投递未联调；其他已知边界见复核文档。

## Growth 历史需求复核与补全（2026-09-08）

- 逐项复核第 4 个会话的完整 Growth 要求；既有 V013、记录/分析/趋势/告警/Timeline、家庭端和管理端主体均保留。
- 从 WHO 官方 2006/2007 的 12 份 LMS 工作簿重新提取并逐行比对：官方 11934 行与项目标准化 CSV 11934 行完全一致，missing / extra / mismatch 均为 0。
- 新增机器可读来源清单，记录每个 WHO 下载地址、源文件 SHA-256、标准化文件 SHA-256、版本和检索日期；应用启动时校验行数及哈希，数据被意外修改会直接失败。
- CHINA Provider 继续明确返回“尚未装载权威数据”，不伪造、不回退成 WHO；分析重算也不会残留旧标准版本和来源。
- 修正 Admin Growth 权限为真实 `CHILD_READ` 权限码，补齐查询审计、家庭角色矩阵和跨儿童/记录 IDOR 验证。
- Growth 汇总与 Dashboard 展示有效告警数和最新告警；百分位卡片可点击查看百分位、Z-score 与“非诊断”解释。
- 修复浏览器并发验收发现的 Daily 首次写入间隙锁死锁：保留儿童行锁作为同儿童串行化边界，取消缺失摘要查询上的多余范围锁，并新增不同儿童并发首次写入回归。
- 最终实测：Java 21 + MySQL 8.4.11 下 `mvn clean package` 为 103 tests、0 failures / errors / skipped；Vue 类型检查与生产构建通过；Playwright Desktop Chrome 与 Pixel 5 共 10 个用例全部通过（Growth/Daily、认证成员与管理端、Nutrition、Allergy/Planning）。

## Auth / Child Member / Admin 恢复审计与补全（2026-09-08）

对照原始 59 节需求重新检查了 V005–V009、认证、Child Member、邀请、平台 RBAC、审计、飞书入口和 Vue 家庭端/管理端。原实现主体存在，但并非完整验收状态；本轮补齐了以下实际缺口：

- 修复 local profile 仍使用旧 `family-growth.auth` 前缀导致 JWT 开发密钥未绑定的问题。
- Refresh Token 由“先查再更新”改为数据库条件更新原子消费，并发重放只能成功一次。
- 平台 RBAC 现在同时加载 Role Code 和 `sys_role_permission` 的有效 Permission Code；Admin API 按具体权限码授权，角色权限配置会真实生效。
- `VIEW_ALERT` 与 `ACK_ALERT` 分离：Viewer 只读，Owner/Admin/Guardian 可确认，Pickup Only 不读取；Web 按相同矩阵隐藏动作。
- 飞书事件入口改为 fail-closed：未启用返回 404，启用但缺 Verification Token 返回 503，Token 不匹配返回 403，群白名单为空不执行命令。
- 删除直接提交 Open ID 的绑定接口，新增 V018 `feishu_bind_code`；Web 生成 10 分钟一次性码，必须由经过飞书校验的真实发送者执行 `/fg bind <code>`，摘要存储且一次性消费。
- 家庭成员页补齐三步邀请、角色说明、Owner/Admin 可见性、成员关系/权限修改、删除和 Owner 转移；课程、接送、告警按钮按儿童角色隐藏。
- 管理端补齐角色权限配置及用户系统角色分配页面；普通 Operator/Auditor 不再看到无权执行的用户启停按钮。
- 新增真实 MySQL + Spring Security API 场景测试，覆盖双儿童、自动 Owner、Admin/Guardian/Pickup Only 邀请与接受、重复接受、课程管理、跨儿童/资源 IDOR、Owner 不可自删、Owner 转移、Refresh 重放、平台 RBAC 和审计。

实际验证：Java 21 + MySQL 8.4.11 下 `mvn clean test` 为 97 tests、0 failures / errors / skipped；`full_schema.sql` 和 V001–V018 增量空库均为 56 张表，列差异 0、索引差异 0；Vue `npm run build` 通过；Playwright Chromium 在 Desktop Chrome 与 Pixel 5 共 10 个端到端用例全部通过，覆盖认证/邀请/角色可见性、平台 RBAC 及原有 Growth/Daily、Nutrition、Allergy/Planning 流程。Docker CLI 与真实飞书凭据当前环境不可用，因此不声称完成镜像构建或真实群联调。

## Growth / Daily Record / Daily Task / Timeline Phase

已恢复并完成自动审核与额度中断前的工作；本节是进入 Nutrition Core V1 前的验收基线。

### 数据库与领域

- 复用 V010–V012 的每日摘要、设置、模板、任务、时间轴五张表；新增 V013 生长测量/分析表，V014 每日协作增强，V015 未知观察语义及任务提醒索引。
- 同步 full_schema.sql 和 Compose 初始化挂载；未修改 V001–V012 历史迁移。
- Growth 使用真实 WHO 2006/2007 LMS 参考（11934 条），保留版本、来源和不支持状态；CHINA 未接入时明确不可用。
- BMI 后端 BigDecimal 计算；3/6/12 月变化与至少 30 天跨度的年化速度；同日多次测量原始记录保留。

### API / Service / Scheduler

- Growth CRUD、分析、汇总、趋势、标准及七条百分位参考曲线；管理员按儿童查询并审计。
- Daily 的日期/范围查询与明确 DTO 字段级 PUT/PATCH；Child timezone、数值范围和未来日期校验。
- DailySummaryService 是专业模块同步摘要唯一入口；NULL 不当零，每个指标有独立 sampleDays；新增日期汇总、发热天数及任务完成率。
- 模板 CRUD 支持星期/有效日期/独立提醒；任务幂等生成、手工完成/跳过、自动数值达标；PICKUP 不允许绕过真源手工勾选。
- Scheduler 按主键游标每批 200 条扫描启用配置，儿童间异常隔离；记录和任务提醒共享 child/date 去重键，一天最多一条综合 NOTICE。
- Timeline 原子数据库 upsert，避免重复、旧快照重试和不存在键的间隙锁死锁。Growth 增改删、Daily 更新、PICKED_UP、WARNING/CRITICAL Alert 已联动。
- Pickup 与飞书确认保存实际 completed_by / actor_user_id，并显示家庭关系称呼。

### 权限与可靠性

- OWNER / ADMIN / GUARDIAN 读写 Daily；VIEWER 只读；PICKUP_ONLY 无健康读取权限。
- Growth 的 GUARDIAN 可读/新增，OWNER / ADMIN 可修改删除；VIEWER 只读。
- Timeline 按 ALL_MEMBERS / GUARDIAN_ONLY / ADMIN_ONLY / PRIVATE 过滤；PICKUP_ONLY 强制仅允许 ALL_MEMBERS 的 COURSE/PICKUP。
- 通用告警列表也过滤儿童角色，避免绕过模块接口泄露健康告警。
- Daily 写入先锁儿童，再当前读摘要，真实双家长并发验证无跨字段覆盖；同字段绝对值更新仍是最后提交生效。
- API 资源 ID 序列化为字符串，前端删除 Number(id) 转换，避免 Snowflake 精度损失；年龄与计数仍为数字。
- 补齐 CORS PATCH，created_by / updated_by / completed_by 与管理员敏感读取审计。

### Web

- Growth 记录表单、历史分页、WHO/CHINA 状态、ECharts 身高/体重/BMI 曲线与变化卡片。
- Daily 卡片式输入、快速累加、450ms 防抖自动保存、串行提交、失败重试、路由/日期切换前保存、任务完成/跳过/详情。
- Daily Settings 模板编辑/删除、星期、日期、时间、启停与显式时区覆盖。
- Timeline 中文筛选、日期范围、分组分页，无原始业务 ID/code 展示。
- Dashboard 按角色加载健康/生长/任务信息；Admin Daily/Growth 明确指定儿童后查询。
- 修复 viewport/title、移动端底部导航和全局 aside/main 选择器误影响 Daily 内栏。

### 实际验证（2026-09-07）

- Java 21：mvn clean test、mvn clean package 均通过，78 tests，0 failures / errors / skipped（包含 6 个真实 MySQL 集成测试）。
- MySQL 8.4.11：隔离临时实例实际执行 full_schema.sql；另一空库从 V001 顺序执行到 V015；列定义和索引比较一致。
- npm install、npm run build 通过；无 npm audit 漏洞报告。
- Playwright Chromium 桌面与 Pixel 5 两种视口：2 个端到端用例通过，覆盖真实 API、长 ID、快速记录/刷新、自动任务、日期切换、设置、时间轴筛选和参考曲线；截图已检查。
- Docker：实际尝试 docker compose build，环境无 docker 命令，不能声称容器构建/启动已验证。用本地后端 + Web + MySQL 完成替代联调，未变更生产部署方式。

### 文档

已更新 README、SQL 说明、认证项目名，并补齐 growth-module、growth-standard、growth-alert-rules、daily-record-module、daily-task-module、child-timeline、daily-summary。

### 已知限制

- CHINA 生长标准尚未加载权威数据，不回退冒充。
- WHO 参考范围与测量姿势存在明确适用边界；不是医学诊断或生长预测。
- 已发出告警不会随更正/删除测量自动撤回；无通知 outbox/可靠重试，也无额外分布式调度锁。
- 未配置真实飞书凭据，不能声称完成真实群收发联调；现有机器人代码与回归保留。
- 数值 PATCH 的 null 表示未提供，不是清空；同字段并发增量暂不提供原子加法接口。
- 前端仍有大于 500 kB 的构建 chunk 提示，不影响构建与验收。

## Nutrition Core V1

### 数据库与模型

- V016 新增 nutrient、food、serving、preparation、meal、meal snapshot、supplement、intake snapshot、DRI、child target、daily summary/value 共 17 张表；任务模板增加明确的 supplement product 来源关联。
- 初始化 28 个核心营养素；所有成分使用 DECIMAL 和动态营养素关系表，NULL/缺行代表 UNKNOWN，不等于 0。
- 食品和补充剂保存来源、数据版本、产品版本和数据质量；实际摄入创建不可变快照，目录修改不会改变历史。
- `full_schema.sql` 与 V001–V016 增量库在 MySQL 8.4 上实际创建为相同的 41 张表，列定义一致；Compose 已挂载 V016。

### 计算、DRI 与联动

- `NutritionCalculator` 统一 BigDecimal 精度、每 100g/ml/冲调后 100ml/每份换算；粉重按 prepared volume 比例计算，water ml 不冒充冲调后体积。
- Vitamin D 内部统一 UG，提供 1µg=40IU 双向转换；不能证明的单位或密度转换直接拒绝。
- Daily 汇总提供 food、milk/formula、supplement、total 和逐营养素 coverage；有效趋势日还要求家长显式确认记录完整，七日平均不把缺失日当 0。
- 接入中国营养学会公开的 2023 版年龄分组表，先加载逐项核验的 1–8 岁核心子集 82 条；月龄边界和性别匹配明确，UNKNOWN 只匹配 BOTH。未核验值保持缺失。
- Child Target 覆盖 RNI/AI 目标但不覆盖 UL。RNI 绝不作为安全上限；只在真实 UL 存在、覆盖达标时产生 WARNING。低摄入使用至少 5/7 有效日的滚动 NOTICE，不作缺乏诊断。
- Meal/奶/补充剂写入后复用 `DailySummaryService` 更新 milk_ml、自动评估 Milk/Supplement Daily Task、发布 GUARDIAN_ONLY Timeline、复用 Alert 去重和 Audit。Nutrition 成为奶量真源后，删除可回算 500→250→0，Daily 手工入口会拒绝覆盖。

### API 与 Web

- 提供 today/date/week nutrition、Meal/Item CRUD、Meal nutrition、food search/recent、quick milk、supplement intake、target CRUD，以及 Admin food/supplement/DRI API。
- 家庭端新增“饮食营养”：核心六项 progress cards、coverage/参考类型、自定义目标、今日餐次、食品搜索、120/180/250ml 快速奶量、补充剂和 ECharts 七日趋势/食物结构。
- 管理端新增食品/配方、补充剂成分和只读 DRI 页面，录入界面显式要求来源、版本和数据质量。
- 权限：OWNER/ADMIN/GUARDIAN 可录入，VIEWER 只读，PICKUP_ONLY 与无关系用户禁止访问；资源服务均校验归属以防 IDOR。

### 验证与限制

- 新增计算器、Vitamin D、冲调体积、DRI/UL、五有效日平均、coverage、快照、奶量/补充剂组合、角色矩阵和 IDOR 测试。最终测试与打包结果见本摘要后续阶段验收记录。
- 不预置虚构食品/品牌数据；管理端需要根据权威数据库或产品标签建立实际目录。当前 DRI 是 1–8 岁已核验子集，不完整年龄/营养素会明确无参考值。
- coverage 是“已记录条目的成分覆盖”，不是对真实全天饮食完整度的自动判断；完整记录必须由家长确认。
- 食品批量导入、历史显式按新目录重算、可靠通知 outbox 和分布式调度锁留给后续阶段。

## Allergy & Meal Planning Core V1

### 数据与安全模型

- V017 新增 14 张表：过敏原、食品映射、儿童过敏、反应事件、偏好、菜谱/原料/营养快照、计划设置，以及计划/日/餐次/条目/营养快照；初始化 10 个标准过敏原。
- CONTAINS、MAY_CONTAIN、DERIVED_FROM、FREE_FROM、UNKNOWN 是可追溯数据关系；缺少映射保持 UNKNOWN，自动计划只接受精确 SAFE。
- Reaction Event 不会自动确认、创建或解除 Allergy；医学过敏与家庭 AVOID/PARENT_RESTRICTED 分开建模。

### 菜谱与计划引擎

- 菜谱复用 Food、Serving 和 NutritionCalculator，按每份保存营养值、coverage、算法版本与计算时间；系统菜谱和私人菜谱隔离，只有管理员可建立 verified 系统菜谱。
- 计划生成是确定性规则：过敏/未知/家庭回避作为硬约束，收藏偏好、分类稳定排序和覆盖率充分的近期缺口作为软输入；年龄份量集中在 PortionRecommendationService。
- 支持食品或菜谱计划项、手工增改删、替代候选、锁定/解锁和保留锁定项的重新优化。确认前再次执行当前过敏检查。
- 计划与实际严格分离；只有 record-as-eaten 才创建 Nutrition Meal，重复执行幂等，菜谱会按份数展开为食品明细。

### Web、权限与文档

- 家庭端提供过敏档案、反应事件、七日计划、确认、锁定与按计划记录，以及独立菜谱安全页；桌面为七日网格，移动端横向逐日浏览。
- 管理端提供过敏原定义、食品过敏映射与系统菜谱查询。Owner/Admin 管理，Guardian 只读过敏/计划并可记录反应和执行计划，Viewer/Pickup-only 不读取。
- 文档补齐 allergy-module、recipe-module、meal-planning-architecture、meal-plan-constraint-engine、meal-plan-nutrition-scoring，并明确非诊断、非自动解除和禁止高风险家庭激发试验的边界。

### 最终验收（2026-09-08）

- Java 21 + MySQL 8.4.11：`mvn clean package` 通过，88 tests，0 failures / errors / skipped；其中包含真实 MySQL 的 Nutrition、Planning、Growth/Daily 集成测试。
- 新空库实际执行 `full_schema.sql`，另一新空库从 V001 顺序执行到 V017；两者均为 55 张表、17 条 schema version，列定义差异 0、索引差异 0，且 10 个过敏原种子完整。
- `npm run build` 通过；Playwright Chromium 在 Desktop Chrome 与 Pixel 5 共 6 个端到端用例全部通过，覆盖 Growth/Daily、Nutrition，以及过敏安全提示、七日计划、锁定和 plan-to-actual。
- 并发浏览器验收曾复现不同儿童同时生成计划时的 MySQL gap-lock 死锁；已取消新计划首次计算前无意义的范围删除，并以并发桌面/移动用例复验通过。
- Docker CLI 在当前环境仍不可用，因此不声称容器镜像已实际构建；Compose 初始化挂载已经同步至 V017。本次没有真实飞书凭据，机器人代码与回归通过，但未声称真实群聊联调。

### 当前限制

- V1 自动生成以安全 Food 候选为主，Recipe 可手工加入并完整计算/检查；系统菜谱自动混排、更细的多目标营养评分、加餐和每周重复次数配置仍属后续优化。
- 当前中国 DRI 数据仍是已逐项核验的 1–8 岁核心子集；缺失年龄或营养素保持 UNKNOWN。
- 计划建议和反应记录均不是医学诊断或治疗建议，不会自动确认或解除过敏。

## Phase 6B - Recipe-Based Intelligent Meal Planning V2

旧版自动排餐按食品顺序选取单项。新版按儿童和餐次加载模板，在可访问的启用菜谱中选主食、主菜和配菜，食品可作为补充。逐项原料检查过敏与禁忌后，在有限的候选组合中按主要食材、重复程度、家庭偏好及有数据支持的营养估计排序。相同输入和已有计划状态下，使用稳定的排序规则。缺少必需角色时返回原因，整批生成不会写入残缺计划。

现有菜谱可直接进入候选，前提是餐次和角色匹配。严格策略下还需核实完整配方；菜名或学校菜单文本不能证明过敏安全。已有资料可通过菜谱编辑和分类接口补充。预览返回组合及估算，实际摄入由饮食记录提供。

家庭页面支持维护菜谱分类与原料、预览及生成计划、学校菜单导入和锁定餐次。服务端支持按日期和餐次重排，保留已锁定、手动维护、校方和已食用记录。数据库升级脚本为 V044，已同步完整建库 SQL 和 update.sh。

API 新增儿童菜谱目录、排餐设置、按周查询、学校菜单导入、餐次锁定与解锁、菜谱分类与批量导入。增强菜谱读写与计划生成。生成和导入支持 Idempotency-Key。API Key 从发现接口取得允许的操作和儿童范围，使用 X-API-Key 调用 /api/v1/agent/business。方法、路径、请求示例见 [API 文档](docs/meal-planning-api.md)。例如在已设置 BASE、CHILD_ID、CHILDREN_API_KEY 的终端预览一周早餐：

```bash
curl -fsS -H "X-API-Key: $CHILDREN_API_KEY" -H 'Content-Type: application/json' \
  -d '{"startDate":"2026-12-14","days":7,"mealTypes":["BREAKFAST"],"dryRun":true}' \
  "$BASE/api/v1/agent/business/children/$CHILD_ID/meal-plans/generate"
```

children-care-agent 已新增每周排餐命令，仓库与本机技能已同步。工作流支持先生成早餐、取得学校菜单后导入午餐，再结合已有午餐生成晚餐；单日变更可指定日期和修订号。外部调度示例见 [技能集成](docs/children-care-agent-integration.md)。

验证使用隔离 MySQL，覆盖新库和 V043 升级。Maven clean test 运行 361 项，全部通过；前端生产构建通过，11 项前端单测全部通过。Web 镜像构建成功。后端标准联网镜像构建受 Maven 仓库解析失败影响，使用本机 Maven 依赖缓存完成离线镜像构建。未使用生产儿童数据验证，未安装生产定时任务。跨不同计划的整周去重、缺失成分或份量的营养估算仍有限制。
Maven clean package 也已在独立测试库通过，生成 Spring Boot 可执行 JAR。
