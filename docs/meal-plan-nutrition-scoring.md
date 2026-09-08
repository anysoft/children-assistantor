# 膳食计划营养评分

每日计划营养快照复用 Nutrition Core 的 28 个动态营养素定义、统一 `NutritionCalculator` 和 `DriEngine`。直接食品按计划克数或毫升计算，菜谱按每份营养值乘计划份数。所有运算使用 BigDecimal；未知成分不补零，coverage覆盖率按该营养素有可信数据的计划项数量计算。

每个 `child_meal_plan_nutrition` 行保存 planned_amount、target_amount、completion_percent、coverage_percent 和 DRI reference_type。没有适龄权威 DRI 时目标保持空值。V1 的核心展示维度是 Energy、Protein、Calcium、Vitamin D、Iron、Zinc 和 Iodine，同时保留全量动态营养素快照供后续评分扩展。

近期缺口由过去七日的实际 Nutrition 汇总分析，计划数据绝不反向进入实际汇总。只有记录完整度和覆盖率足够时才输出 LOW/NORMAL，否则是 UNKNOWN。LOW 可作为候选排序和解释的一部分，但不能越过过敏、家庭回避、启用状态、日期和锁定等硬约束。

V1 的确定性生成优先保证安全、可解释和稳定输出，没有伪装成精确医学处方的总分。后续增加综合分时，应记录算法版本和分项贡献，并继续将覆盖率不足显示为“不确定”，而不是低分或零分。
