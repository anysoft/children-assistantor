# 过敏模块

## 模型与语义

`allergen_definition` 是标准过敏原字典，V017 初始化 MILK、EGG、PEANUT、TREE_NUT、SOY、WHEAT、FISH、SHELLFISH、SESAME、OTHER。`food_allergen_mapping` 保存食品与过敏原的可追溯关系：`CONTAINS`（含有）、`MAY_CONTAIN`（标签提示可能含有）、`DERIVED_FROM`（来源于）、`FREE_FROM`（来源明确声明不含）和 `UNKNOWN`。缺少映射与 UNKNOWN 等价，绝不能推断成 FREE_FROM。

`child_allergy` 保存儿童状态、严重程度、确认来源、日期与回避等级。`SUSPECTED` 仍会进入保守过滤，只有明确 `RESOLVED` 才不参与过滤；解除必须由家长人工操作。医学过敏与 `child_food_preference` 的 AVOID/PARENT_RESTRICTED 分开存储，后者是家庭偏好或限制，不冒充诊断。

`child_allergy_reaction` 只记录一次实际观察事件。食品、餐次和怀疑过敏原都可为空，以支持“只知道症状和可疑食物文本”的真实场景。创建事件会写审计与 Guardian-only Timeline，但不会自动新增、确认或解除过敏档案。

## 安全判定

对每个未 RESOLVED 的儿童过敏档案逐项计算：

- CONTAINS / DERIVED_FROM：冲突；
- MAY_CONTAIN：STRICT 或 AVOID_CONTAINS_AND_MAY_CONTAIN 下是硬冲突，其余为风险；
- UNKNOWN / 缺行：未知；
- 所有项均 FREE_FROM：安全。

菜谱安全性由全部原料的食品安全性聚合。自动计划只接受精确 SAFE，冲突、可能含有和未知均不进入候选；手工加入与确认计划同样重新检查。

## 权限与边界

Owner/Admin 可维护档案；Guardian 可查看并记录反应，但不能改变过敏档案；Viewer/Pickup-only 不读取过敏资料。平台管理员只维护公共字典/食品映射，不因此获得儿童资料权限。

系统可以记录已知过敏、按明确数据过滤食品、记录反应和提示冲突；系统不能诊断食物过敏、判断过敏已消失、指导家庭自行做高风险激发试验，或根据历史事件自动解除/确认过敏。这些动作需要家长和必要时的医疗专业人员确认。
