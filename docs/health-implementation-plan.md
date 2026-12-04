# Phase 9 — Health Event Core V1 开发与验收计划

原始范围：附件 `9ffbcfaf-c160-40d0-820c-ca33aa6273f2/pasted-text.txt`，完整108节。**本阶段仍在开发，不能以当前体温链路代替全部需求。**

## 已落地的第一批实现

- V021：症状定义、Episode、症状记录、症状观察、体温、整体观察、排便、Health Daily八张结构化表；23种症状种子、平台定义管理权限、独立Daily字段来源。同步full_schema和Compose；不改V001–V020。
- 领域实体/Mapper/枚举、儿童本地时间与UTC快照、DST歧义拒绝、未来/出生前校验。
- 确定性Health计算：持续症状跨日、观察历史严重度、最新/最高体温、各状态独立最新已知值、排便缺失数不当零。不会从体温猜诊断或无来源发热阈值。
- Temperature CRUD服务/API、跨家庭Episode拒绝、六角色权限、改日期重算两天、删除重算、可空元数据清除。
- Symptom CRUD/列表筛选/观察/恢复API已加入；initial_severity_level与当前severity_level分开，观察按时间追加，恢复和删除重算相关日期，观察历史保留。真实MySQL验证单条症状跨四天生命周期。
- HealthDailySummaryService通过DailySummaryService更新专业字段；专业字段被接管后Daily PATCH拒绝覆盖，最后记录删除清空，其他手工字段保留；Daily表单同步禁用被接管字段。
- 新增HealthCalculationTest、HealthTimeTest、HealthMySqlTest；真实新MySQL库已执行full_schema并通过第一轮专项测试。

## 必须继续交付（未完成）

1. 扩充症状API的真实HTTP六角色/字段清空/边界测试，完成页面与当天持续症状调度刷新；已有主生命周期服务与数据库回归不能替代这些验收。
2. Episode创建/编辑/查询/关闭/恢复、用户确认关联症状恢复、诊断文字来源与Owner/Admin专属修改、保留子记录的删除策略、聚合事件时间轴。
3. Health Observation和Bowel CRUD与汇总；体温Episode关联编辑验收、并发与完整HTTP权限/IDOR回归。
4. Health today/date/trend API，7/30/90天独立样本与覆盖率、按范围刷新持续症状/Episode、变化趋势与历史次数。
5. HealthRuleEngine、可追溯Reference与告警配置、事实性变化提醒、共享Alert去重；任何临床阈值启用前核验权威来源，无法核验则明确未装载，不填假规则。
6. 家长手工复测任务、共享Daily Task/Reminder、Episode任务来源与完成规则；不创建服药任务。
7. 主Child Timeline的重要Episode/症状事件和GUARDIAN_ONLY隔离；普通体温只在Episode细节展示。
8. 完整家庭Health Dashboard、症状录入/详情/观察/恢复、体温曲线、Episode列表/详情、状态/排便、7/30日趋势及所有Admin页面；目前尚未提供Health家庭页面。
9. 原始A–L场景的桌面/手机浏览器测试（体温10秒、症状30秒），全量后端/前端回归、clean test/package、最新SQL双路径比对和Docker构建。
10. README、五篇领域文档与IMPLEMENTATION_SUMMARY最终验收证据刷新，不将部分测试当完整交付。

## 运行边界

最新验证：全量`mvn test`共45类、212项通过，无失败/错误/跳过；前端生产构建通过。包含initial_severity_level的最新完整SQL与V001–V021分别在`health_lifecycle_full_20260908`和`health_lifecycle_upgrade_20260908`执行，78表21版本，列/索引/CHECK/外键与所有种子行一致（排除安装时间戳）。这些结果不代替尚未实现的Episode、规则、任务和Web/Admin验收。

仅修改工作区及隔离测试库，没有迁移既有运行数据库或安装Docker。当前运行中的旧版服务不能代表Phase9 API验收。部署新代码前须执行V021；缺少Docker运行时的旧阻塞仍未解除。
