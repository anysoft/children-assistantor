# 发展领域、里程碑与来源

默认只装载领域分类，不装载未经核验的临床能力年龄表。管理员在 /admin/development 发布新的来源版本；家庭明确选定版本后才显示其条目，未选择时返回空列表并说明原因。

## 版本导入

POST /api/v1/admin/development/standards/import 接收 standardCode、standardName、organization、version、sourceName、sourceUrl、licenseNote、effectiveDate、sourceVerified=true、milestones。条目包含 milestoneCode、domainId、nameCn、nameEn、description、applicableAgeMinMonths、applicableAgeMaxMonths、sortOrder。0–216 月，范围不得倒置，1–500 条，编码唯一，领域必须存在。HTTP(S) 来源 URL、组织、版本和人工确认必须保留。发布事务原子化，重复 code/version 拒绝；新版本不改旧观察引用。

CSV 在 Web 转换为同一类型化 API，不绕过服务器校验。每行重复同一标准元数据，混合版本/来源拒绝；BIGINT ID 保留字符串；CSV 不携带“自动已核验”，必须额外人工确认。CSV 列名在管理页显示，示例仅允许明确标识合成数据，不充当临床种子。

## 观察历史

状态 NOT_OBSERVED / EMERGING / ACHIEVED / NOT_APPLICABLE / UNKNOWN；每条保存日期、来源、把握程度、备注及 Timeline 选择。里程碑只追加，不原地覆盖；误录逻辑删除并审计。首次达成取截至查询日期最早有效 ACHIEVED，且按来源保留 sourceHistories / latestBySource；教师与家长不强制合成单一状态。

未观察不等于不会。仅年龄适用且无记录时可提供温和记录提醒；不触发发育迟缓诊断。历史月龄按历史日期计算，不能按今天月龄给旧记录重分类。观察状态的最新值和首次达成日期分别展示，不把后来的 EMERGING 隐藏。
