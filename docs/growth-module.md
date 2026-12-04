# Growth 模块

child_growth_record 保存每次实际测量；同一日期可多次记录。身高 cm、体重 kg 以及 BMI 使用 BigDecimal，BMI = kg / (cm/100)²，由后端统一计算并保留两位小数；客户端不能提交 BMI 作为真值。可选头围、腰围、体脂率、来源与备注。测量日期不得早于生日或晚于儿童当地今天。

child_growth_analysis 是按 record + standard 缓存的分析结果，保留标准版本、来源、测量时月龄、Z-score/percentile 和 COMPLETED/PARTIAL/UNSUPPORTED 状态。生日或性别变化后读分析会重算；不支持的指标清空，不能展示旧计算值。

## API 与权限

- 儿童路径 /api/v1/children/{childId}/growth-records：POST、GET 分页（from/to/page/size）。
- /api/v1/growth-records/{id}：GET/PUT/DELETE；/{id}/analysis GET。
- 儿童路径 /growth/summary、/growth/trend：GET，可传 standardCode；summary 同时返回待确认 Growth Alert 数量和最近一条 Growth Alert。
- /api/v1/growth-standards、/{code}/curve：标准元信息与 P3/P10/P25/P50/P75/P90/P97 曲线。
- /api/v1/admin/growth-records：必须明确 childId；/{id}/analysis 提供管理读取，写入审计。

OWNER/ADMIN 全权，GUARDIAN 读取及新增，VIEWER 只读，PICKUP_ONLY/无关系用户拒绝。平台管理员不会因此自动获得家庭权限。

## 趋势

ChildAgeCalculator 以生日和测量日计算完整年月日、完整月龄及日龄。趋势/曲线按日期选择当天最新 created_at/id 测量，但历史列表保留所有记录。3/6/12 月变化选目标日期之前最近测量，最多容许 45 天偏差；不足返回 null。年化速度选择至少间隔 30 天的最近历史点，用实际天数和 365.25 计算；它不是生长预测。头围等附加字段目前只记录，不冒充已有标准分析。

Growth 的增改删与 GUARDIAN_ONLY 时间轴快照在同一事务中联动。分析规则复用 AlertService 及原飞书渠道；Summary 和儿童 Dashboard 展示最近 Growth Alert，但不作疾病诊断。详见 growth-alert-rules.md。
