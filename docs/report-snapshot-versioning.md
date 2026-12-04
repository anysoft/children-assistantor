# 快照与模板版本

child_report 保存逻辑键、修订、前一报告 id、日期、时区、模板版本和生成者。child_report_snapshot 保存 schemaVersion=1、dataVersion=REPORT_V1、规范化 JSON SHA-256 与生成时间；child_report_section 保存已渲染摘要、事实、来源和覆盖率。生成后不原地改写。

相同儿童/类型/周期/来源/章节集合的初次请求幂等。POST /api/v1/reports/{id}/regenerate 明确产生下一修订。补录不改变旧快照；UI 可查看各修订。模板克隆创建禁用的新版本，人工启用后仅影响之后生成的报告。

ReportNarrativeEnhancer 当前只做白名单变量替换，无脚本执行、无外部 AI。模板管理只提供列表、启停和版本克隆，不提供任意脚本或所见即所得编辑器。

覆盖率、数据来源与原始数据质量是不同维度。无法可靠归一化来源的章节质量保持 UNKNOWN；原业务结构中的来源/估算信息保留在 JSON，当前没有全域质量分布图。不能把 UNKNOWN 当作“已验证”。事件型覆盖率为 null，而不是 100%。
