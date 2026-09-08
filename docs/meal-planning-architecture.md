# 膳食计划架构

膳食计划表示未来安排，不等于实际饮食。数据层级为 `child_meal_plan -> child_meal_plan_day -> child_meal_plan_meal -> child_meal_plan_item`，每日营养结果写入 `child_meal_plan_nutrition`。计划项支持直接食品（克或毫升二选一）和菜谱（按份），并保留显示名称和来源版本。

生成流程是确定性的：校验儿童当地日期与 1 至 14 天范围，加载回避与偏好，执行过敏硬过滤，稳定按收藏/喜欢、分类、ID 排序，最后由 `PortionRecommendationService` 给出年龄段初始份量。最近七日实际摄入只在覆盖率充分时参与缺口分析。生成结果是 GENERATED，必须由家长确认后才成为 CONFIRMED 或 ACTIVE。

锁定是数据库状态。重新优化只删除和重建未锁定槽位，逐行保留 locked item；锁定项必须先解锁才能修改或删除。计划改动增加版本，并让已确认计划回到待确认状态。确认时再次检查每个食品和菜谱的当前过敏状态。

`record-as-eaten` 是唯一将计划转为实际 Meal 的显式动作。执行前 Actual Nutrition 不增加；执行后创建现有 Nutrition Meal 和不可变明细快照，并把 actual_meal_id 关联到计划餐次。重复执行返回同一个实际 Meal，避免重复计入。菜谱条目会按计划份数展开为食品明细。

Owner/Admin 可创建、优化、锁定和确认；Guardian 可查看并执行 record-as-eaten；Viewer/Pickup-only 不读取计划。确认只写一条 Timeline 事件，不为计划里的每个食材提前制造事件。
