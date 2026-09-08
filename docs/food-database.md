# 食品数据库

`food_item` 同时表示标准食物、商业食品、牛奶、普通配方和特殊医学用途配方。`data_source`、`data_source_version`、`version_label` 和 `verified` 用于区分品牌新旧配方。

营养值存于 `food_nutrient_value`，唯一键是食品、营养素、basis。支持每 100g、每 100ml、每份和每 100ml 冲调液。没有行或 amount 为 NULL 表示未知，绝不表示零。管理端不得为缺少的标签成分猜值。

`food_serving` 保存“一个”“一杯”等原始份量换算及质量等级。`food_preparation_rule` 分别保存粉重、加水量和最终冲调体积；系统按实际饮用的 prepared ml 计算，绝不把 water ml 当作最终体积。

V1 不预置虚构食品或具体家庭数据。管理员可按权威数据库或产品标签录入，业务测试中的合成牛奶仅存在于隔离测试库。
