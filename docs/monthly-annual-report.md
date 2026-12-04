# 月度、季度、年度与自定义报告

MONTHLY、QUARTERLY、ANNUAL、CUSTOM_RANGE、COMPREHENSIVE 共用版本化快照管线。月度自动任务在配置日期/时间生成上一个月；年度自动任务在一月生成上一年。出生不足整周期时从生日截断。季度支持手动生成，不提供单独季度自动开关。

GROWTH、NUTRITION、SLEEP、ACTIVITY、PREVENTIVE_CARE、DEVELOPMENT 专项类型仅选择相应章节。CUSTOM_RANGE/COMPREHENSIVE 页面允许指定章节，权限仍在后端逐项校验。

生长周期变化复用 GrowthTrendService 的首末不同日期测量，少于两次不计算差值。没有年度健康打分、疾病预测、未经核验参考线或自动训练处方。年度最大 366 天；长期档案另用事件视图。

当前图表提供身高、睡眠、活动/户外、屏幕与营养能量的快照折线；其他指标在事实行和 JSON 中保留，PDF 使用简化事实行而非浏览器图表截图。
