# 菜谱模块

`recipe` 支持系统菜谱和家庭私人菜谱；`owner_user_id` 为空且 visibility=SYSTEM 表示管理员维护的公共菜谱，普通用户创建的 V1 菜谱固定为 PRIVATE。只有管理员创建的菜谱可标记 verified，防止用户输入冒充核验数据。

`recipe_ingredient` 引用已有 Food/Serving，保留输入数量、单位和换算后的克/毫升快照。保存菜谱时批量锁定并读取食品目录，通过统一 `NutritionCalculator` 按 PER_100_G、PER_100_ML、PER_PREPARED_100_ML 或 PER_SERVING 计算；不能证明的密度换算与未知营养值不填补。

`recipe_nutrition_value` 保存每份营养快照、覆盖率、算法版本与计算时间。菜谱更新时替换其派生明细与营养快照，但已经写入 Meal/Plan 的名称、数量和版本快照不被目录变更反向修改。

菜谱的过敏结果不是人工布尔字段，而是每次由原料的 Food Allergen Mapping 和儿童当前 Allergy/Avoidance 计算。任一原料冲突则菜谱冲突；可能含有或未知保持对应状态。自动计划只考虑明确安全的数据，系统/已核验菜谱可在后续候选评分中获得软优先级，但不能越过过敏硬约束。
