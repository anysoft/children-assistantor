# Phase 6B 膳食计划

Food 是食品目录条目，Recipe 是带原料和份数的配方，Meal 是多个菜品构成的一餐。本阶段复用 MealPlanService、RecipeService、AllergenSafetyService、NutritionCalculator、DriEngine 和现有营养快照。原来的 generate 和 regenerate 每餐按游标轮换一个食品，未使用菜谱。新增组合生成和评分实现见 recipe-based-generator.md。

日常流程为周日生成下周早餐、收到菜单后导入本周校餐，再生成晚餐。周中变动只导入涉及日期，然后重新生成该日未锁定晚餐。学校来源、餐次锁、人工条目锁和实际摄入记录分别保存。周末默认参考已有午餐；AUTO_GENERATE_LUNCH 会在晚餐前生成周末家庭午餐。未提供校餐时不能称为学校午餐。

新安装使用 full_schema.sql；从 V043 升级执行 V044__meal_composition_template.sql。具体请求见 meal-planning-api.md；周任务和执行状态见 children-care-agent-integration.md。已有历史重叠计划需家长先选择或整理，服务不会猜测要覆盖的版本。
