# Vision / Refraction / Axial / Prescription

V024 保存视力检查与左右眼验光；V025 保存眼轴及眼镜处方。检查使用儿童当地日期及历史时区，禁止出生前/未来实际记录。每个检查每只眼最多一条验光。原始视力必须携带 DECIMAL、LOGMAR 或 FIVE_POINT 标度；不自动换算。

`VisionCalculationService` 使用 BigDecimal 计算 `sphere + cylinder / 2`；任一缺失返回 null，不当作零。散瞳是 YES/NO/UNKNOWN。前端提交不能覆盖计算后的 SE。检查、眼轴、处方允许单眼数据。趋势保留标度、测量方法、散瞳状态和设备分组，没有医学阈值或诊断。

接口：儿童 `/vision-exams` 创建/列表、`/vision/trend`，单条 `/vision-exams/{id}` GET/PUT/DELETE。眼轴使用 `/axial-lengths`，处方使用 `/glasses-prescriptions`，分别提供儿童创建/列表与单条 CRUD。列表需要 from/to，单次最多十年及 1000 条；超限明确拒绝而非静默截断。

Owner/Admin/Guardian 可读写，Viewer/PickupOnly/非成员拒绝。Admin 视力列表/详情要求 CHILD_READ 并记录审计；不赋予家庭写权限。Medical Visit 及 Vision 关联须属于同一儿童且未删除。主检查生成唯一 GUARDIAN_ONLY Timeline，验光不逐项刷屏；删除检查保留验光历史并隐藏主事件。处方和眼轴修改/删除均审计。

明确填写的 nextFollowupDate 接入现有 DailyReminderScheduler → Daily Task / Alert。它是用户录入的医生建议，不是系统推断检查频率。附件通过共享 HealthAttachment 服务。
