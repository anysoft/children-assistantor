# 睡眠参考与家庭目标

已装载 AASM 2016《Recommended Amount of Sleep for Pediatric Populations》，J Clin Sleep Med 12(6):785–786，DOI 10.5664/jcsm.5866。官方来源：

- [AASM 共识原文](https://aasm.org/resources/pdf/pediatricsleepdurationconsensus.pdf)
- [AASM 儿童睡眠健康建议](https://aasm.org/advocacy/position-statements/child-sleep-duration-health-advisory/)

检索日期 2026-09-08。SQL 中保存 standard_code、standard_version、source、retrieved_at 与文献说明。这里只整理共识的年龄/每日总时长范围，不宣称完成设备或医学诊断验证。

| 完成年龄（月，上界不含） | 每日总睡眠（含午睡） |
| --- | --- |
| 4–12 | 12–16 小时 |
| 12–36 | 11–14 小时 |
| 36–72 | 10–13 小时 |
| 72–156 | 9–12 小时 |
| 156–228 | 8–10 小时 |

SleepReferenceProvider 支持替换/增加权威来源。AASM Provider 按记录日年龄匹配数据库范围，不把年龄分支散落在业务中。出生日期缺失、年龄不支持、标准未装载时明确不可用；未知标准不回退为 AASM。不把家庭作息目标当作权威推荐。

child_sleep_target 保存父母自定义目标时间、总分钟数、有效日期和提醒配置。当前写入 source_type 固定 PARENT_DEFINED；SYSTEM_REFERENCE / PROFESSIONAL_DEFINED 只作为未来来源，不允许普通家庭接口冒充专业机构目标。同一儿童有效目标日期不能重叠；目标可缺省部分字段，但至少一项有值。启用睡前提醒必须设置上床时间。
