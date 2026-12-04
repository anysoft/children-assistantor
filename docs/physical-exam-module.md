# Physical Exam 与专业模块关联

V027 包含体检、指标定义、指标值三张表。体检只保存 growthRecordId / visionExamId，不复制身高体重或视力。创建可提交嵌套 GrowthRecordRequest / Vision ExamRequest，统一事务中调用既有专业服务创建真实记录；失败整体回滚。也可关联已存在的同儿童记录。

修改体检使用关联 ID；专业测量修改通过对应专业模块，不用体检 PUT 隐式创建重复测量。删除体检保留专业测量。详情实时读取专业服务；已删除的专业记录返回空测量但保留历史关联 ID。

指标定义为 NUMERIC / TEXT / BOOLEAN；每个值必须且只能匹配一种类型。数值、原始单位、报告参考范围与报告标记原样记录，不使用成人血压阈值判断儿童。未记录的 resultFlag 明确为 NOT_RECORDED。相同体检/定义幂等覆盖值，单项不生成 Timeline。

API：儿童 `/physical-exams` POST/GET，`/physical-exams/{id}` GET/PUT/DELETE，`/{id}/metrics` POST；儿童 `/physical-exam-metric-definitions` 查询。Admin 定义查询/创建要求 PHYSICAL_METRIC_MANAGE；体检显式儿童搜索要求 CHILD_READ 并审计。Owner/Admin/Guardian 读写，Viewer/PickupOnly/非成员禁止。

Web 支持体检记录、创建时附带身高体重/视力、编辑详情读取真实 Growth/Vision、指标录入、医生建议和授权附件。明确 nextExamDate 通过现有调度生成任务及告警，不自行推荐检查周期。
