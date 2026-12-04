# Phase 7 — Sleep Core V1 验收计划

来源：用户 107 节原始附件（2026-09-08）。本计划保持完整阶段范围，完成状态必须由代码与实际验证证明。

1. Session / Awakening：跨午夜、开始日归属、时区快照、精确/估算夜醒、观察三态、来源预留、重叠与时间序列校验。
2. 计算：实际时长扣夜醒、卧床、潜伏期、BigDecimal 效率；后端唯一计算；修改/删除重算旧日和新日。
3. Daily：Sleep Session 为真源；日汇总快照、夜间/午睡/其他/总量；经 DailySummaryService 同步总量和午睡，显式标识历史夜间语义，禁止手工覆盖已由 Sleep 管理的数值。
4. Reference / Target：可追溯 AASM 官方年龄数据与 Provider；家庭目标、有效期、睡前提醒；参考范围与家庭目标分别展示。
5. Trend：7/30/90 日、缺失日不当零、逐指标样本数、跨午夜时间均值、作息离散度、周末差异、达标/晚睡/不足天数。
6. Rules：配置阈值、有效日门槛、单晚不严重告警、周级去重、打鼾仅观察提示；复用 Alert 与通知渠道。
7. 联动：SLEEP 时长任务、目标入睡时间任务、提醒调度、GUARDIAN_ONLY Timeline、Dashboard。
8. Web：首页昨夜卡、快速/高级录入、夜醒编辑、三类趋势图与睡眠时段图、设置/目标、移动布局、Admin 按儿童和日期查询。
9. 安全：复用 Child Permission；Owner/Admin/Guardian 读写、Viewer 只读、PickupOnly/无关系用户禁止；资源 IDOR、Admin CHILD_READ 与审计。
10. SQL：新 V019、同步 full_schema.sql/Compose；新库全量与升级等价验证；不修改历史迁移。
11. 验证：附件 81–100/104 项场景、实际 MySQL、完整后端回归、Vue 构建、桌面与移动浏览器、尝试 Docker Build。
12. 交付：sleep-module / sleep-calculation / sleep-reference / sleep-alert-rules 四份文档、README、IMPLEMENTATION_SUMMARY，逐项审计后才完成目标。

可选扩展（月历、周末不同家庭目标、设备接入、复杂课程调度）不替代以上必需能力。设备数据源仅预留，当前无设备同步与诊断功能。

## 开发检查点（2026-09-08，尚未完整验收）

已落地：六张表与 V019/full_schema/Compose 同步；Session/Awakening CRUD、计算、同儿童并发重叠锁、Daily 汇总、历史 basis、权限与 Timeline；AASM Provider、家庭目标 CRUD；7/30/90 趋势与圆周分析；配置化 Sleep 规则和周级通用 Alert 去重。

已验证：全量 SQL 在隔离 MySQL 8.4 新库执行成功；Sleep 计算、圆周单元测试以及真实 MySQL 生命周期/角色/时区/并发/缺失值/目标/规则回归。此检查点不是全项目完成声明。

上述任务、提醒、Web/Admin、统计口径、HTTP安全、规则与SQL等价验证已逐步完成，最新证据见 sleep-acceptance-audit.md。完整后端140项、全站浏览器16项通过。最终构建确认仍保留完整命令要求；Docker CLI/运行环境缺失，不能将阶段标记完全完成。
