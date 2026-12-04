# Reports & Longitudinal Record Core V1

Phase 14B 使用 V033（8 张表、15 类模板、24 类章节），不新增业务计算引擎。ReportDataCollector 连接既有 Growth、Nutrition、Sleep、Activity、Health、Medical、Preventive、Development、Course/Timeline 服务；只读事实，不创建诊断或重算告警。

## 请求与执行

POST /api/v1/children/{childId}/reports 接收 reportType、periodStart、periodEnd、可选 includeSections/sourceId。返回 PENDING 元数据；GET /api/v1/reports/{id}/status 轮询。日期必须出生后、不晚于儿童今天，包含首尾最多 366 天。GET child/reports 返回最近 200 条；大型历史分页尚待扩展。

数据库任务通过 FOR UPDATE SKIP LOCKED、claim token 与租约领取。默认批次 10、租约 900 秒、最多 3 次；临时数据库异常退避重试，非临时失败返回安全错误码。持久化前校验 token，快照/章节/状态在同一事务写入。过期租约恢复；耗尽重试转 FAILED。进程重启不丢任务。

## 运维

reports.enabled、max-attempts、lease-seconds、batch-size、max-range-days、good-coverage、partial-coverage、low-coverage、font-path 可配置。reports.worker-cron 默认每 15 秒，schedule-cron 每分钟，cleanup-cron 凌晨执行；设为 - 禁用对应调度。

终态任务默认保留 90 天，已软删除报告的私有导出文件 30 天后清理；活跃年度快照不自动删除。READY/PARTIAL 通过既有 Notification Core 的 REPORT_READY 模板投递，使用 report id 去重和私有站内跳转；不发送正文到公开链接。

## 当前依赖边界

Medical Visit 可用；完整 Diagnosis、Medication、Lab、Examination、Follow-up 尚未交付。相关章节明确 NOT_AVAILABLE/PARTIAL，不生成空处方或声称依赖齐备。Health Episode 只读取已有结构化关联事实，不补造生命周期。AI 枚举是扩展预留，没有 AI 调用。
