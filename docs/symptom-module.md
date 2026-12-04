# 症状记录与观察

状态：数据库、实体、计算以及CRUD/观察/恢复API已实现；页面、自动跨日刷新与完整HTTP边界验收待完成。

symptom_definition含23个首批症状代码、中文名、分类和是否支持频次/持续时间。SHORTNESS_OF_BREATH是家长的症状描述，不是系统诊断。

symptom_date必有，started_at可以为空；时间均使用儿童时区快照。一个持续症状一条SymptomRecord，变化追加SymptomObservation。严重度仅NOT_RECORDED/MILD/MODERATE/SEVERE，不做100分评分。

计算某日时只读取该日及以前的观察，不能用后一天MODERATE覆盖前一天MILD。initial_severity_level保留初始值，severity_level用于当前展示和筛选，后续变化保存在Observation。症状恢复日仍计入当天有症状；之后没有新观察不等于明确健康。日期级且非持续记录仅计当天。

不得自动生成感冒、流感、肺炎等诊断。新增/编辑/删除按原新日期范围重算；已有观察后不能把开始时间移到观察之后。观察按时间顺序追加，已恢复症状不接受后续观察；恢复需要明确时间，普通编辑不得静默重新开启。列表、Observation及resolve端点已提供，但完整Web/Admin和最终验收仍未完成。
