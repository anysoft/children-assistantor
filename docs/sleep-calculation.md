# Sleep Core V1 计算约定

## 真源与日期

child_sleep_session 是真源。NIGHT_SLEEP、NAP、OTHER 由用户明确指定，不按钟点隐式分类。事件用 DATETIME(3) / LocalDateTime 加 timezone 快照保存；另存 UTC 起止用于跨时区重叠校验。9 月 8 日 21:30 至 9 月 9 日 06:30 归属 9 月 8 日。历史记录不会因儿童改时区改变含义。

计算使用 ZoneRules 解析时间，不使用服务器时区。夏令时不存在或重复的当地时间暂拒绝；本版本没有 offset 选择器，不静默选择重复时间的某一侧。

## 计算

- 实际睡眠 = 最终醒来 − 入睡 − 已记录夜醒。
- 卧床 = 真正起床 − 上床；任一缺失则未知。
- 潜伏期 = 入睡 − 尝试入睡；缺失则未知。
- 效率 = 实际睡眠秒数 / 卧床秒数 × 100，BigDecimal 保留两位；界面应显示整数百分比。
- 原始计算以秒为单位，最终分钟向下取整。由于分别取整，显示的分钟加减可能有一分钟差异。
- 精确夜醒必须同时提供起止，后端重算时长；仅知道时长时两个时间均留空，标记 ESTIMATED。手工精确时间仍是 USER_REPORTED，不意味着设备级精度。
- 未录夜醒表示扣除零个“已记录夜醒”，不证明整夜未醒。打鼾、噩梦保留 NOT_RECORDED / NO / YES。

起止顺序、至少一分钟、单 Session 最大值、夜醒范围及重叠均由后端校验。最大值配置 children-assistantor.sleep.max-session-minutes，默认 1440；配置也不得放行 72 小时。跨 Session 用 UTC 半开区间校验，首尾相接允许。写入先锁儿童行，同儿童并发重叠录入不能都成功。

## 汇总与历史兼容

child_sleep_daily 是可重建快照。按 onset 当地日期汇总 night / nap / other / total；最长的夜间 Session 提供当天主作息时间（同长取较晚入睡）。潜伏期按已提供值平均；效率以有完整卧床记录的 Session 合计加权。

有夜间 Session 为 RECORDED，仅午睡或其他为 PARTIAL，删光为 EMPTY。全日总量平均与年龄比较只纳入 RECORDED；PARTIAL 的午睡等已观察指标可单独统计。每个指标独立 sampleDays，缺失不是零。EMPTY 在趋势中展示为缺失。

通过 DailySummaryService 同步 total 到 sleep_minutes、nap 到 nap_minutes，source=SLEEP，basis=TOTAL。原有 Daily 数据原值保留，basis=LEGACY_NIGHT；不能把历史 night-only 直接解释成总睡眠。专业来源接管后 Daily API 拒绝手工改睡眠/午睡。

修改 Session 重算新旧日期；夜醒变更与删除同样重算。Timeline 每 Session 一条，修改更新快照，删除移除，GUARDIAN_ONLY；夜醒不单独产生事件。

## 时间趋势

默认截至儿童当地昨天，支持 7d / 30d / 90d 及最多 366 天自定义范围。today 接口明确是儿童当地当天，并非“昨晚”。

平均作息采用圆周均值，23:50 和 00:10 得到 00:00。围绕圆周均值计算分钟标准差和最小/最大偏移。完全相反、均值无定义的样本返回 null，不制造 12:00。周末按睡眠开始日期的周六/周日划分，不推测学校假期；socialJetlagMinutes 是周末与工作日睡眠中点均值的带符号最短差，仅数据分析。
