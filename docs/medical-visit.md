# Medical Visit（开发中）

Visit表示一次用户记录的就医行为，Episode表示健康过程，两者不能混为一谈。V022提供child_medical_visit，保留医院/科室自由文本和标准编码扩展、医生、原因、主诉、摘要、病历号及本地/UTC时间快照。

已实现POST/GET `/api/v1/children/{childId}/medical-visits`，GET/PUT/DELETE `/api/v1/medical-visits/{id}`；Admin按显式childId查询并审计。查询分页上限100。

Owner/Admin完整管理；Guardian可查看、创建就医记录，不默认修改/删除其他成员记录。Viewer/PickupOnly/无关系用户禁止医疗读取。平台CHILD_READ允许审计后的显式查询，不授予家庭写权限。

PLANNED可以为未来日期，IN_PROGRESS/COMPLETED不得有未来实际时间。开始时间须与儿童当地visitDate一致；保存时区后编辑保留快照。日期不能早于出生，DST不明确时间拒绝。关联Episode必须同儿童且未删除。

COMPLETED产生每Visit一条GUARDIAN_ONLY主Timeline，更新幂等，改回其他状态或逻辑删除移除快照。普通列表及详情读取也写审计，不将主诉或病历号写进审计详情。当前没有从就医原因自动生成Diagnosis或Medication的逻辑。

当前仅Visit链路，Diagnosis/Advice/药物/检验/附件/复诊及页面尚未交付。子记录接入后须补完整删除/关联变更策略，不能将本阶段局部实现视为Phase10完成。
