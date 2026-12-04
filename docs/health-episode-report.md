# 健康事件与就医报告

HEALTH_EPISODE 必须选择当前儿童已有 sourceId；MEDICAL_VISIT 必须选择已有就医记录，并具备医疗查看权限。GET /api/v1/children/{childId}/report-sources?type=HEALTH_EPISODE|MEDICAL_VISIT 返回授权后的最小来源列表（最多 200 条）。

事件章节保留已有 episode、关联症状和体温事实；就医章节复用 MedicalVisitService。跨儿童 sourceId 被拒绝。不会根据体温自动命名疾病，也不会根据原始主诉生成诊断。完整用药、诊断、化验、随访工作流仍缺失，报告明确提示依赖未齐备。

默认 Timeline 是所选周期内有权限的共享重要记录，可能包含同周期其他事项；不应当作所有记录均由该疾病造成的因果关系。原始事件关联以 HEALTH/MEDICAL 的 sourceId 事实为准。报告只用于记录整理，不替代医生评估。
