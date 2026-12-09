# 餐次组合模板

默认模板存放在 meal_composition_template。相同 meal_type、slot_order 的 recipe_type 为可选角色。早餐默认主食和主菜，午晚餐默认主食、主菜和配菜，汤可由家庭模板加入。儿童设置中的 templates 覆盖对应餐次；每个槽位为角色数组。多角色或多餐次的菜谱用 classification 接口设置，空集合沿用现有类型和早餐、正餐标签。

例如在 GET settings 的完整返回值中设置 "templates":{"DINNER":[["STAPLE"],["MAIN_DISH"],["SIDE_DISH","VEGETABLE"]]}，再整体 PUT。maxItems 限制菜品数，maxCookMinutes 限制单道菜烹饪时间。年龄通过儿童当日 DRI 目标和已有食品份量推荐影响份量。家长可针对不同儿童分别设置模板。
