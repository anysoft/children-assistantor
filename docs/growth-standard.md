# 生长参考标准与可追溯数据

WHO 已接入真实公开 LMS 表；CHINA 仅保留接口，available=false，明确显示暂不可用，绝不拿 WHO 值冒充中国标准。

## 来源与边界

[WHO Child Growth Standards](https://www.who.int/tools/child-growth-standards)（2006，婴幼儿）和 [Growth Reference 5–19 years](https://www.who.int/tools/growth-reference-data-for-5to19-years)（2007）。参考文件为各指标页面下载的男女 expanded LMS spreadsheets：

- 0–5 岁：length-height-for-age / weight-for-age / body-mass-index-for-age 的 expanded tables。
- 5–19 岁：height-for-age、BMI-for-age 的 expanded LMS tables。
- [体重年龄参考只覆盖 5–10 岁](https://www.who.int/tools/growth-reference-data-for-5to19-years/indicators/weight-for-age-5to10-years)，超出范围不计算该项。

已规范化为 `src/main/resources/growth/who/lms.csv`：11934 条数据，列 `gender,metric,age_value,age_unit,l,m,s,version`。加载时检查行数、重复键和 SHA-256；不匹配时应用拒绝启动。产物 SHA-256 为 `4a3222eeb533c017790e729d63ddbe8f331ac36ba7b5071b5351590faddadb13`，并通过 Growth Standards API 的 `artifactSha256` 和 `sourceManifest` 字段公开。

机器可读追溯清单位于 `src/main/resources/growth/who/manifest.properties`，记录 2026-09-08 获取的 12 份 WHO 官方男女/指标工作簿的稳定标识、原始下载 URL、逐文件 SHA-256、转换产物路径、产物行数及哈希。来源分组是：

- WHO-2006：男女各自的 length/height-for-age、weight-for-age、BMI-for-age 日龄表，共 6 份，0–1856 日。
- WHO-2007：男女各自的 height-for-age、BMI-for-age 61–228 月表，以及 weight-for-age 61–120 月表，共 6 份。

本轮重新下载上述 12 份官方工作簿并独立抽取 `age/L/M/S` 后，与规范化 CSV 全量比较：official=11934、normalized=11934、missing=0、extra=0、mismatch=0。原始工作簿不复制进运行包，审计人可按 manifest URL 和 SHA-256 复取同一来源；若 WHO 以后替换文件，必须人工核验新版本、更新 manifest 与产物，并重新计算既有分析，不能静默接受。

数据版本标签 WHO-2006 / WHO-2007。0–60 完整月龄按实际日龄选日表（覆盖至 1856 日）；61–228 月龄按完整月龄选月表，不做插值。图上月参考点的婴幼儿日龄取 round(月龄 × 30.4375)，所以仅作月采样曲线。2 岁前使用卧位身长，之后站立身高；本阶段不自动补偿不同测量姿势，录入人须确认测量条件。

## 算法

[WHO 官方计算说明](https://www.who.int/docs/default-source/child-growth/growth-reference-5-19-years/computation.pdf)规定 LMS 计算。L=0 使用对数形式；体重/BMI 超出 ±3 SD 后按相邻 2–3 SD 的距离延伸，不直接外推偏态尾部。百分位由标准正态累积分布近似计算，仅是连续参考位置，不能据此作医学诊断。测试覆盖官方示例及表中中位数。

UNKNOWN 性别、缺失生日和超出范围明确失败/返回不支持状态。身高/BMI 有结果而体重年龄不支持时返回 PARTIAL。精确个体临床评价仍需核对测量条件、适用标准和专业意见。
