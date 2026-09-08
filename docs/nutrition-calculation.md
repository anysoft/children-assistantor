# 营养计算与覆盖率

统一使用 `NutritionCalculator`、`BigDecimal`、18 位有效数字和 `HALF_UP`。每 100 单位成分的摄入公式为 `amount × actual / basis`。同一营养素若存在多个标签 basis，只选择与产品默认 basis 最匹配且能由输入份量换算的一条，禁止重复累加。

维生素 D 内部统一为 UG，唯一特殊换算为 `1 µg = 40 IU`。其他质量单位仅在 G、MG、UG 间确定性换算；无法证明的密度换算会拒绝。

覆盖率定义为：当天所有有效 food item 与 supplement intake 中，对该营养素具有已知快照的条目数 / 总条目数。它衡量“已记录条目的成分数据覆盖”，不声称真实饮食记录完整。家长另需显式标记 `recordingComplete`；只有记录完整、值已知且覆盖达到阈值的日期才是趋势有效日。

日汇总分别返回 food、milk/formula、supplement 和 total。部分覆盖下的 total 是“已知小计”，UI 同时展示 coverage。无已知成分返回 NULL，不返回 0。
