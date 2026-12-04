# Sleep Core V1

专业睡眠模块复用现有 Child/Permission、ChildTimeService、DailySummaryService、Daily Task、Alert、Timeline、Audit 和 Web Layout。Sleep Session 为真源，Daily 与 Sleep Daily 是摘要。当前状态：功能正在联调，最终全范围验收尚未完成。

## 数据库

V019 新增 child_sleep_session、child_sleep_awakening、child_sleep_daily、sleep_reference_standard、sleep_duration_reference、child_sleep_target，并给既有 Daily 增加 sleep_minutes_basis。全量 SQL 与 Compose 已同步；不得把新完整 SQL 再执行到已有数据库，应顺序应用升级文件。

历史 LEGACY_NIGHT 原值保留；新专业摘要 TOTAL 已含午睡。Daily 原 averageSleepMinutes/sleepSampleDays 保留为手工夜间样本统计，排除 TOTAL，避免混合口径；专业总量和独立样本由 Sleep trend 提供。Web 明确区分入口。

## API

基础路径 /api/v1：

- POST children/{childId}/sleep-sessions（或 /quick）；PUT/GET/DELETE sleep-sessions/{id}。
- GET children/{childId}/sleep-sessions：from、to、sleepType、page、size。
- POST sleep-sessions/{id}/recalculate。
- POST sleep-sessions/{sessionId}/awakenings；PUT/DELETE sleep-awakenings/{id}。
- GET children/{childId}/sleep/today、sleep/{date}、sleep/trend?period=7d|30d|90d。
- GET sleep-standards；GET children/{childId}/sleep/reference?date=...&standardCode=AASM。
- GET/POST children/{childId}/sleep-targets；PUT/DELETE sleep-targets/{id}。
- GET admin/sleep-records：必填 childId，可选 from、to、sleepType、page、size；需要 CHILD_READ，读取写审计。

快速写入只需 sleepType、sleepOnsetAt、wakeUpAt。时间必须包含日期；高级时间、主观观察和备注可选。计算结果、childId、timezone、来源等由后端决定，不接受客户端直接写计算值。

OWNER/ADMIN/GUARDIAN 读写；VIEWER 只读；PICKUP_ONLY 与无关系用户不能访问。Session、Awakening、Target 的资源 ID 均先解析归属并检查儿童权限。平台管理员查询走单独受权限控制且审计的端点，不在管理首页暴露儿童睡眠数据。

## 页面

家庭端 /app/children/:childId/sleep；设置 /sleep/settings。默认昨晚日期来自服务器返回的儿童本地当天，不使用浏览器本地日历推断儿童日期。高级模式支持夜醒编辑、三态打鼾/噩梦、可选卧床数据。趋势缺失处断线，展示参考上下限和独立家庭目标。

Dashboard 读取专业 Sleep Daily 展示昨夜、午睡、总量与入睡/醒来时间。Admin 的睡眠记录搜索要求显式儿童 ID。

## 未来来源

data_source 预留 DEVICE、APPLE_HEALTH、HEALTH_CONNECT、SMART_WATCH、IMPORT；当前手工来源 PARENT_REPORTED。external_source_id 与 child_id/data_source 组成导入幂等约束；逻辑删除不释放该外部唯一标识，未来恢复/重导需显式处理。当前没有设备接入、疾病判断、药物建议或复杂课程推算。

详见 sleep-calculation.md、sleep-reference.md、sleep-alert-rules.md。完整验收进度见 sleep-implementation-plan.md；构建成功不能代替移动端、权限和联动验收。
