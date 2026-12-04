# Dental 与 FDI 牙齿事件

V026 包含 child_dental_visit、tooth_definition、child_tooth_event。52 个牙位标识采用 FDI 两位编号：恒牙象限 1–4、位置 1–8；乳牙象限 5–8、位置 1–5。每条定义保存来源名称/链接，方向按儿童自身左右。

编号来源：[Australian Dental Association，第 13 版 Schedule and Glossary，Tooth Identification（PDF 第 16 页）](https://tas.ada.org.au/media/iotfammk/ada_handbook_australian-schedule-and-dental-glossary-13th-edition.pdf)，2026-09-12 核验。未复制其收费项目或临床建议。

儿童 `/dental-visits` 和 `/tooth-events` 提供创建/查询；单条资源 GET/PUT/DELETE。`/dental-chart` 返回完整定义及有序历史事件。未记录不表示正常，不根据年龄推断异常；CARIES_RECORDED 只是用户明确录入的事实，不执行照片识别或进一步诊断。

每个牙科 Visit 仅一条 Timeline，Tooth Events 在牙位历史中展示，不刷主 Timeline。事件与 Visit 必须同儿童。删除 Visit 不删除历史牙齿事件；事件可以独立存续，已删除 Visit 不可作为新关联。

明确 nextFollowupDate 接入统一 Daily Task / Alert，Scheduler 重跑幂等，删除/移除日期后取消未完成提醒。任务完成不是自动创建下一次就诊。Owner/Admin/Guardian 读写，其余角色禁止；Admin 显式儿童搜索及修改/删除审计。页面提供牙位网格与事件查看，并非 3D 牙科模型。
