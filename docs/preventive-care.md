# Phase 11 — Preventive Care Core V1

2026-09-12 按历史附件 `9f2a6741-3096-440f-b2fc-79560793f7f3/pasted-text.txt` 核对实际实现并恢复开发；不以 git diff 判断历史完成情况。此前只有疫苗后端部分代码，本次补齐四域保健、共享私有附件、提醒联动和 Web/Admin。

## 交付范围

| 模块 | 实现 |
| --- | --- |
| Vaccine | 字典、来源/地区/版本、确定性计划、家庭显式选择、剂次 CRUD、历史分页；计划可打开带剂次关联的新记录表单 |
| Schedule | Admin JSON 或 CSV 预览后发布；人工核验来源确认；500 剂次上限；原子发布、不覆盖旧版本，原记录可追溯历史条目 |
| Vision | 独立眼别与原始标度、BigDecimal 球镜/柱镜/SE、散瞳 UNKNOWN 和方法；眼轴、处方 CRUD；分组趋势与缺失断线 |
| Dental | 52 个可追溯 FDI 定义，牙科就诊、乳牙/恒牙事件、最新事件和完整牙位历史、医生明确复查日期 |
| Physical | 体检和类型化指标；直接创建或关联真实同儿童 Growth/Vision；详情实时读取，删除体检保留专业测量 |
| Attachment | Medical 共享 FileStorageService，七类主记录共用；授权上传/下载/删除、归属校验、随机私有键与审计 |
| Reminder | 现有 DailyReminderScheduler → 既有 Task/Alert/通知通道；稳定去重、来源失效取消；实际接种完成待办，删除后恢复自动完成的任务 |
| Timeline | 接种、视力主检查、牙科就诊、体检各一条主事件；更新幂等、删除隐藏；验光/单项指标不刷屏 |
| Web/Admin | 家庭首页摘要、七个保健页签、记录表单、图表、体检专业详情与附件；管理定义、计划导入、显式儿童只读搜索、视力详情与审计 |

## 权限与数据语义

Owner / Child Admin / Guardian 读写；Viewer / PickupOnly / 非成员拒绝。真实 MySQL 测试覆盖六类角色在 Vaccine、Vision、Dental、Physical、Attachment 的读写。额外覆盖匿名 HTTP 附件下载拒绝、跨儿童归属拒绝、逻辑删除不可下载。通用 Task、Alert 与 Daily 摘要过滤无保健权限成员的数据。

日期按儿童时区校验并保留历史时区。缺失值不是零或正常；不同标度不自动换算，趋势保留方法、散瞳和设备差异。牙位未记录不表示健康。只使用明确录入的复查日期，不推断频率；完成待办不会生成检查或诊断。

未导入真实疫苗时间表，测试标准均标注合成数据。真实地区标准须人工核实权威来源后导入。没有自动补种、禁忌判断或近视、弱视、龋齿、儿童高血压诊断。`NOT_APPLICABLE` 计算能力不代表已提供临床排除项管理。

## 数据库与验收

- 续写 V024–V028，不修改 V001–V023；full_schema 和 Compose 同步。
- 全新 full_schema 与 V001–V028 顺序升级：各 95 表、28 版本；1594 列、538 索引行、53 CHECK、97 外键元数据行逐项一致。
- Java 21 干净打包：50 类、245 项测试，0 失败/错误/跳过，含真实 MySQL；Vue 类型/生产构建通过，CSV 5 项单元测试通过。最终桌面/手机 Playwright 30 项全部通过、0 跳过；活动日期场景另重复 6 次通过。详细说明见实施摘要。
- E2E 使用隔离数据库及显式管理员环境变量，通过测试 API 创建合成食品样本，不依赖旧库或生产种子。睡眠测试避免凌晨写入未来醒来记录。

后端配置隔离库的 `MYSQL_TEST_URL`、`MYSQL_TEST_USER`、`MYSQL_TEST_PASSWORD`，使用 Java 21 执行 `mvn clean test` / `mvn clean package`。web 目录执行 `npm run test:unit` / `npm run build`；后端和 Vite 启动后设置 `API_TEST_URL`、`WEB_TEST_URL`、`E2E_ADMIN_USERNAME`、`E2E_ADMIN_PASSWORD` 执行 `npx playwright test --workers=1`。不得对生产库运行写入测试。

A/B：显式版本、生日计划及实际接种完成/删除重算；C/K：授权附件、跨儿童与 PickupOnly 拒绝；D/E：视力趋势、独立眼别、精确 SE；F/G：乳牙脱落、恒牙萌出及历史；H：明确牙科复查 Task/Alert 去重与取消；I/J：真实 Growth/Vision；L：无自动诊断。代码依据为 VaccinationMySqlTest、VaccinationScheduleServiceTest、VisionCalculationServiceTest、MemberPermissionTest、PrivateFileStorageTest 和 web/e2e/preventive.spec.ts。

## 部署边界

本机没有 Docker/Podman，未完成容器构建/启动验收；配置已同步 V028 和私有附件卷。未提供真实飞书凭据，已复用现有通知通道，但真实群发送未联调。LOCAL 附件不是防病毒服务，无 OCR；逻辑删除仍保留私有字节，上线须制定备份、保留与清理策略。

Phase 9/10 的 Diagnosis、Medication、Lab、Examination、Episode 等历史缺口没有被本阶段冒充完成。共享附件解决了本阶段依赖，不代表完整 Medical 阶段交付。

领域文档：[疫苗](vaccination-module.md)、[计划计算](vaccination-schedule-engine.md)、[视力](vision-module.md)、[牙科](dental-module.md)、[体检](physical-exam-module.md)、[附件](health-attachments.md)。
