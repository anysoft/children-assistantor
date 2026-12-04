# Health Episode

状态：结构、实体、同儿童关联约束已实现，完整生命周期服务/API/页面尚待实现。

Episode是事件容器：类型是用户分类，不是系统诊断。OPEN/OBSERVING/IMPROVING为未结束；RECOVERED/CLOSED必须保存当地及UTC结束时间。数据库拒绝结束时间不完整或早于开始。

reported_diagnosis_text只能由用户明确提供，并必须同时指定PARENT_REPORTED/DOCTOR_REPORTED/HOSPITAL_REPORTED/OTHER；不凭症状生成。没有诊断文字时来源也应为空。后续API仅Owner/Admin可改诊断文字，记录Audit。

关联记录保留child_id并使用组合外键，不能引用其他儿童的Episode。体温关联同时校验测量时间在Episode区间内。计划采用Episode逻辑删除、保留专业子记录；结束Episode不会静默结束全部症状，须由用户确认恢复操作。

Episode时间轴将聚合症状、观察、体温、健康状态、排便，主Child Timeline只展示重要开始/恢复事件。不能将未实现的聚合接口当作已交付。
