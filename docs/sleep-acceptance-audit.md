# Sleep Core V1 原始需求验收审计

依据用户 107 节原始附件，2026-09-08 核对。功能、SQL、API、Web 与本地测试已有证据；Docker 构建门槛未通过，因此整个目标不能标记为完全完成。

| 原始章节 | 权威证据及结论 |
| --- | --- |
| 1–5 架构与真源 | sleep 服务依赖既有 Child/Permission/ChildTimeService/DailySummary/Task/Timeline/Alert/Audit；V019 无独立提醒或告警表。Session 为真源，Daily 为快照。 |
| 6–19 模型与观察 | V019、六个实体与 DTO/枚举覆盖时间、类型、快照时区、夜醒、三态主观观察和来源；SleepView 高级表单包含质量、困难、醒来状态、打鼾及噩梦。 |
| 20–26 计算校验 | SleepCalculationTest 覆盖跨午夜9h、夜醒扣除30m、午睡90m、潜伏期30m、效率90%、无效序列、72h、夏令时歧义和可选卧床异常。SleepMySqlTest 覆盖快照时区及同儿童并发重叠只允许一条成功；写路径使用儿童行锁和 READ_COMMITTED。 |
| 27–33 汇总/API | SleepSessionService/Controller 的记录及夜醒CRUD、quick、today/date、分页筛选；MySQL 生命周期验证增改删重算旧日/新日、Night8h+Nap1h→Daily540/60。EMPTY 日接口返回无摘要，不误显示零睡眠。 |
| 34–39 趋势 | SleepTrendService 7/30/90、自定义范围、独立 Metric 样本、圆周 Timing、工作日/周末中点差。5/7均值480和7/7均值545实测；23:50/00:10→00:00、无定义均值null有单元测试。 |
| 40–44 参考/目标 | AASM 官方来源/DOI/版本/检索日写入 SQL；Provider 所有5年龄段上下界均实测。无生日/未支持年龄/未加载标准明确不可用。目标日期不重叠、可清空字段，家庭来源不冒充医学推荐。 |
| 45–52 规则 | Context 含 Child、日摘要、7/30日趋势、参考和家庭目标；第一批规则使用7日门槛。SleepRuleEngineTest 覆盖全部类型的条件及开关，MySQL验证单晚不严重提醒、反复打鼾仅NOTICE、倒序回填及周去重。回填选择受影响范围内最近记录日的七日窗口，历史事件保留不追溯删除。 |
| 53–55 任务/提醒 | SleepTaskIntegrationService 独立核对入睡时间，数值 evaluator 跳过其来源；21:20/21:30达标、变更/删除回退、手工跳过/取消保护有实测。提醒复用既有Daily调度，按目标游标分页、独立异常隔离、提前量跨午夜、过期/关闭不通知有测试。复杂课程推算按附件不做。 |
| 56–60 Timeline/Dashboard | Session级GUARDIAN_ONLY快照增改删实测，无每次夜醒事件。Dashboard 读取专业昨夜摘要；旧手工Daily数据不伪装专业真源。页面显示儿童名/年龄及日期、时区。 |
| 61–68 Web | SleepView、SleepSettingsView、SleepTrendChart、区间条图；快速表单只有3项，高级夜醒CRUD，7/30切换及三图Canvas、目标保存、Daily输入禁用、Dashboard由桌面与Pixel5真实浏览器验证。截图检查及横向溢出断言通过；月历、周末差异目标为可选未做。 |
| 69–71 Admin/隐私 | SleepMySqlTest 的实际过滤器HTTP请求覆盖Owner/Admin/Guardian/Viewer/PickupOnly/无关系用户，资源权限及Admin CHILD_READ审计。浏览器Admin按儿童搜索通过，管理首页不显示具体儿童睡眠；修复手机查询控件重叠。 |
| 72–80 SQL/重算/来源 | 全量与V001–V019顺序升级分别成功建62表/19版本；994列定义与334索引项完全相同。未修改历史迁移；Compose挂载V019。来源枚举和外部唯一键预留，设备同步不实现。 |
| 81–96 明确测试 | SleepCalculationTest、SleepRegularityTest、SleepRuleEngineTest、SleepReminderTest、SleepMySqlTest覆盖附件命名场景。权限在服务与真实HTTP层分别验证；真实MySQL而非只mock持久化。 |
| 97–100 页面/回归/构建 | 最新完整后端验收140 tests、0失败/错误/跳过；全站桌面与手机16项浏览器用例全部通过；Vue类型检查及生产构建通过。Docker命令执行失败，原因是运行环境不存在，不可宣称通过。 |
| 101–103 文档 | sleep-module/calculation/reference/alert-rules四篇文档、README、IMPLEMENTATION_SUMMARY、SQL版本说明与本审计已更新，包含来源、历史语义、设备预留和已知限制。 |
| 104 A–K | A/B/C：计算及生命周期；D：sevenDayAcceptanceAverageIsNineHoursFiveMinutes；E/F：规则及单晚测试；G/H：修改/删除生命周期；I/J：真实HTTP角色/IDOR；K：桌面/Pixel5快速录入场景通过。 |
| 105–107 顺序/禁止/交付 | 实际修改实现后端、前端、SQL、测试、文档；无设备接入、诊断、药物建议、重复基础设施。构建门槛仍剩Docker，不能将本地成功替代镜像验证。 |

## 环境边界

- 已多次确认 docker、podman、colima、orbctl 命令均不存在，常见 Docker/OrbStack/Podman 桌面应用也未发现。docker compose build 返回 command not found；需要用户提供可用容器运行环境后继续验证。
- 本地隔离 MySQL 库 sleep_core_v019_20260908 / sleep_upgrade_v019_20260908 用于验收；测试账号不是生产账号。
- 当前真实飞书凭据未配置，通知走既有日志渠道；不宣称真实群投递通过。本阶段未要求新增设备集成或医疗判断。
