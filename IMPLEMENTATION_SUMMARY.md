# children-assistantor 实施摘要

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
