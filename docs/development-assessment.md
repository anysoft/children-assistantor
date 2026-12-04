# 专业评估档案

本模块保存既有专业报告，不提供在线诊断问卷、不复制受版权保护量表题目、不重新计算报告结论。

结构字段：评估日期/类型/名称、工具代码与版本（成对填写）、来源名称/链接、机构/专业人员、rawScore/standardScore/percentile、结果摘要、原建议、来源、同儿童 MedicalVisit/PhysicalExam 引用、明确 nextFollowupDate、Timeline 开关。原始分和标准分允许未知；百分位仅验证 0–100，不转换严重程度。

POST /api/v1/development-assessments/{id}/domain-scores 按领域保存原始分、标准分、百分位、原等级文本、备注；同一评估/领域幂等更新。专业观察仍不写入 Medical Diagnosis。报告来源、工具与版本必须在比较前人工理解，系统不跨量表排名。

附件 DEVELOPMENT_ASSESSMENT 使用已有私有存储：单文件 PDF/JPEG/PNG 最大 10 MB，服务端 MIME 校验、归属授权、审计、no-store 下载；页面无公开磁盘路径。DEVELOPMENT_LEARNING、DEVELOPMENT_SCHOOL 同样复用。管理员查询审计不自动授予下载权。

开启发展提醒后，仅用户实际填写的复查日期到期才生成 INFO Alert 与 CUSTOM DailyTask；稳定去重，手动完成后不重复新建任务。取消提醒或删除来源会取消仍待办的自动提醒；不会取消家庭主动创建的练习。
