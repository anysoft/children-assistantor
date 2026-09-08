# Nutrition Core V1 架构

营养链路为 `Meal / Supplement Intake → immutable snapshot → Daily Nutrition → DRI → 7-day trend → Rule → Alert`。所有写操作先复用儿童行锁，再调用现有 `DailySummaryService`、Daily Task、Timeline、Alert 与 Audit；控制器不计算营养数值。

权限沿用 Child Member：Owner、Admin、Guardian 可录入，Viewer 只读，PickupOnly 和无关系用户不可访问。时间边界使用 `ChildTimeService`，日期不得早于生日或晚于儿童当地今天。

`nutrient_definition` 是营养素字典，食品成分采用键值关系，不以固定几十列扩展。Meal Item 和 Supplement Intake 创建时写入营养快照，后续产品配方编辑不会改变历史。删除或修改实际摄入后，只从仍有效的快照重建日汇总。

本阶段不提供疾病诊断、医学处方、食品识别或 LLM 数值估算。所有数值由确定性 Java 计算器生成。
