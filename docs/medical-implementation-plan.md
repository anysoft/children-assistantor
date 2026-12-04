# Phase 10 — Medical Core V1 实施与验收

依据：附件a855d7c5-3cbe-4b94-9836-561efc525c88/pasted-text.txt，完整121节。阶段开发中，不以部分后端代替全范围。

## 当前依赖核查

开始本阶段核查时最大迁移为 V021，随后 V022 实现 Visit；截至 Phase 11 已续至 V028。Health 已有症状/观察/体温服务及 Episode 表，但完整生命周期、聚合页面与规则仍未完成，不能假定前置阶段已验收。共享 FileStorageService、LOCAL 私有文件及授权上传/下载已在 Phase 11 补齐，见 [统一附件](health-attachments.md)；不代表其余 Medical 子模块已完成。

## 交付顺序与未完成范围

1. Medical Visit结构与CRUD、儿童权限、Episode关联、审计、单次就医Timeline。
2. Diagnosis/Advice：明确用户输入来源、Owner/Admin诊断管理，禁止自动诊断。
3. Medication字典/疗程/Intake：名称快照、用户明确服药时间、PRN不生成固定任务、停止取消未来任务、实际takenAt/operator。
4. 复用Daily Task/Reminder/Alert调度，幂等course+scheduledAt、配置化missed宽限期，不推导儿童处方剂量。
5. Lab/Examination：原报告值/单位/范围/标记，趋势按相同单位分组，不自行换算或生成Critical。
6. 敏感附件：统一存储接口、内容/大小校验、防路径穿越、鉴权上传/读取/下载/删除与审计，数据库仅存元数据。
7. Followup：任务/提醒、完成关联真实Visit，Episode聚合Timeline/summary与Health依赖入口。
8. 完整家庭Medical Dashboard、Visit详情、Diagnosis/Advice、Medication/Intake、Lab趋势、Examination、附件、Followup、Episode医疗Tab，Admin字典/显式儿童查询。
9. 六角色HTTP/IDOR、附件安全、计划实际分离、用药停止/PRN、单位不兼容、A–N验收、桌面/手机浏览器；全量clean test/package、Vue build、SQL完整/升级双路径、Docker build。
10. 七篇领域文档、README和IMPLEMENTATION_SUMMARY，记录证据与未完成项。

## 安全边界

首批验证（2026-09-11）：Medical Visit实体/CRUD/权限/Audit/主Timeline已实现；真实MySQL新库full_schema及V001–V022均79表22版本，列/索引/CHECK/外键一致。全量`mvn test`215项通过，无失败/错误/跳过。没有本阶段Web、最终clean test/package或Docker验收。其余各条仍待交付。

Owner/Admin完整管理；Guardian读取、记录就医/实际服药，诊断及疗程修改不默认开放；Viewer与PickupOnly默认无Medical访问。平台管理员仅显式儿童查询且审计，不因平台权限获得家庭写入权。所有关联资源验证同儿童及Visit/Episode一致性。

本阶段保存医疗记录，不提供诊断、药物推荐、剂量校验或自动停药。未安装Docker；既有环境构建阻塞不因新附件自动解除。
