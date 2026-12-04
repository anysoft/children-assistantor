# 第 5 个会话 Daily 历史需求复核

复核日期：2026-09-08。依据原始 75 节附件、当前实现、数据库结构与实际测试；历史实现的存在与否不以当前 Git diff 判断。

## 后续模块接入后的再次复验

### 第 5 个会话再次续接核查（2026-09-08）

本次重新完整阅读 75 节 Daily 原始附件（`8e4b168e-85d9-4ba4-96de-a9792abef2a9/pasted-text.txt`），未将后续 Nutrition 或 Activity 附件误作本阶段需求。以下是本次重新执行的结果，不是复用历史测试数字：

- Daily、Growth、成员权限定向后端测试共 51 项通过，包含真实 MySQL 的 11 项 Growth/Daily 集成测试：双家长并发、外层事务旧快照、自动任务、设置清空、Growth 快照、真实接送、Timeline 权限和缺失日统计。
- Daily collaboration / Growth 浏览器测试桌面和 Pixel 5 共 4 项通过；`npm run build` 通过（仍有非阻断的 bundle 大小提示）。
- 随后执行完整 `mvn test`：42 个测试类、194 项测试，0 failures / errors / skipped，使用真实 MySQL 8.4.11。此轮未重跑 clean/package，不将历史构建记录算作本次执行。
- 实际代码确认 PATCH 使用仅含提交字段的 delta 更新，而非旧整行回写；此轮没有再次改写已经修复的业务代码。
- 当前迁移最大版本为 V020；下表中 V018 是历史 Daily 恢复验证基线，不是当前仓库最大版本。本次未修改数据库结构或历史迁移。
- 再次执行 `docker compose build` 返回 127：环境没有 Docker CLI。真实飞书投递仍需机器人凭据；这两项不能标记为已验收。

本次重新检查实际 Service、调度、统计与浏览器用例，确认下述历史补修已在当前工作区落地，不需要重复创建 Daily 模块。

- 修复共享提醒入口的故障隔离：Sleep 或 Activity 整批扫描异常时，仍继续其他模块、Daily 记录和模板提醒；新增双扫描同时异常的回归测试。
- 全量回归发现不支持的 HTTP 方法被通用异常处理误报 500，现保留 Allow 响应头并返回 405，已由真实 HTTP 集成测试覆盖。
- 当前 `mvn clean test` 与 `mvn clean package`：192 tests，0 failures / errors / skipped（真实 MySQL 8.4.11）；`npm run build` 通过。此数量包含后续模块回归，不表示本次新增了 192 项 Daily 测试。
- 本轮重新执行 `daily-collaboration.spec.ts`、`daily-growth.spec.ts`：桌面 Chrome / Pixel 5 共 4 项全部通过，覆盖局部自动保存、日期切换、双家长字段保留、模板/任务、5 天睡眠样本、Dashboard、Growth 增改、Timeline 筛选、WHO/CHINA 状态及响应式布局。
- 浏览器首轮因同时执行 clean 删除运行中 JAR 导致校验资源读取失败；重新打包并重启服务后独立重跑通过，不将首轮环境故障记为产品修复。Docker 构建再次执行仍为 CLI 缺失（exit 127），真实飞书投递仍待凭据联调。
- 本轮不修改 Schema。下表 V018 为原始 Daily 恢复时的验证基线；当前工作区已有后续 Sleep V019、Activity V020，不能将历史空库比较结果冒充当前 V020 的新验证。

## 原有能力与本轮处理

| 原始范围 | 核查结果 |
| --- | --- |
| 项目名、架构、复用（1–4、70） | 项目、前端标题、Maven artifact 与部署说明使用 children-assistantor。保留兼容已有部署的 com.familygrowth 命名空间和 family_growth 数据库名。 |
| Daily 结构、缺失值、日期、API、并发（5–15、37、41–42） | 结构化 DTO、字段级 PUT/PATCH、数值校验、儿童时区、同日唯一、人员审计已存在。本轮验证双家长并发，补专业汇总外层事务旧快照回归和修复。 |
| 模板、实例、生成、自动完成、来源（16–23） | V010/V011/V014 已有模板与实例、幂等键、分页调度、数值自动完成、手工跳过及 Course/Pickup 来源引用。本轮补任务完成值和模板可选目标字段的清空。 |
| Timeline、来源联动、隐私（24–34、63–64） | Daily/Growth/Pickup/重要 Alert 已接统一快照；业务表仍是真源。真实 Pickup 确认、家庭称呼、执行人、分页、重要告警过滤和 Pickup Only 隔离均有回归。 |
| 汇总与近 7 天统计（35–37） | 独立 sampleDays、NULL 不当零、早餐明确跳过算已记录、任务完成率已实现。API 与浏览器验证 5 天 × 540 分钟仍为均值 540、样本 5。 |
| 设置、提醒、降噪（38–40） | 复用通用 Alert，同一儿童同一天共用去重键。本轮使“未记录时提醒”与“综合缺失提醒”独立生效，验证清空时区覆盖和自动生成开关。 |
| Daily/Settings/Timeline/Dashboard/趋势页面（43–56） | 原有卡片录入、450ms 防抖、串行提交、日期切换、失败重试、任务、筛选与响应式布局。本轮补明确的无症状/未发热选项、加载期间编辑保护及设置加载竞态修复。 |
| Admin 与 Audit（57–58） | Daily Admin 查询需 CHILD_READ，必须显式指定儿童，并记录 ADMIN_READ。API 回归验证家庭 Owner 不能越权进入平台查询。 |
| Schema、索引、边界（59–64） | Daily 使用 V010–V012、V014–V015；历史恢复验证时最大版本 V018，当前已至 V020。Daily 补修无需 Schema 变更，未修改历史迁移。历史完整 SQL 与 V001–V018 两个新库的列及索引一致。 |
| 验收、文档、构建（65–75） | 覆盖角色、IDOR、历史/未来日期、无效数值、并发写入、专业真源、调度异常隔离、任务状态、Timeline 和浏览器场景。最终数量记录于 IMPLEMENTATION_SUMMARY.md。 |

## 本轮修复细节

- DailySummaryService 可能在 Nutrition 等调用者已经开启的 REPEATABLE READ 事务中执行。先前普通查询可能看不到另一位家长已经提交的当日行；现在先在儿童行锁下原子确保当日行存在，再对已存在行当前读，并只更新专业模块负责的字段。
- 任务改为跳过/重置时，NULL completedValue 显式写回数据库；模板取消目标或单位时也清空原值。
- 综合缺失提醒不再隐式依赖“未记录时提醒”开关。
- 症状、发热可从未知状态直接记录 false。页面展示平均睡眠时先取整，再拆分小时/分钟。
- Daily Settings 加载期间禁用编辑与保存；切换儿童和重新读取时清理响应中省略的空时区字段，避免旧值留在页面。

## 保留的明确边界

- PATCH 的 null 仍表示未提供，不是清空数字。显式 0 是有效观察；枚举可使用 NOT_RECORDED 重置。
- 快捷加量提交的是绝对值；同字段跨设备并发按最后写入生效，尚无跨设备原子加量 API。
- 后续 Activity 已增加 SCREEN 的 MAX_TARGET 比较，未知不自动完成，手工完成/跳过仍受保护；MEAL/CUSTOM 等无法可靠推导的任务保留手工确认，PICKUP 必须通过接送真源操作。
- 通知复用飞书渠道，但当前无真实机器人凭据，未声称完成真实群投递。通知 outbox/可靠重试不在本阶段实现。
- 当前环境无 Docker CLI；以本地 Java、MySQL、Vue 与 Chromium 验收替代，不能声称已实际构建镜像。
