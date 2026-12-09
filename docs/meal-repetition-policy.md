# 重复度和饮食偏好

已选菜谱按日期及周一开始的自然周累计，使用 sameDay、weekly、primary、protein、nutrition、favorite、preference、complexity 等权重。重复限制属于软约束，回避和过敏筛选优先执行。超出 weeklyRepeat 的选择会提示 WEEKLY_REPEAT。

菜谱原料可标记 PRIMARY、SECONDARY、SEASONING、COOKING_OIL、GARNISH、OTHER、UNKNOWN。已有重量的未知原料可按重量占比估算主要食材，排除油和 OTHER；显式调味料不参与。已明确食品分组优先，缺乏细分类时使用基础食品类别。儿童设置 foodGroups 支持按食品 ID 校正分组，如 BEEF、FISH。repeatStaples、repeatDairy、repeatEgg 以及具体菜谱、食材、组例外可调整重复惩罚。这些例外不影响过敏评估。
