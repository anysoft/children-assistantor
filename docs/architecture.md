# 架构设计

采用模块化单体：单次部署简单，业务边界清晰，后续可按流量或团队边界拆分。调用方向为 Controller → Service → Mapper，DTO 不作为持久化实体使用。公共层只承载无业务倾向的响应、异常、配置与实体审计字段。

```text
Children ← Course/Schedule ← Pickup Plan → Pickup Record → Alert Engine
                                                            ↓
                                                  NotificationSender
                                                    ↙             ↘
                                                 Logging          Feishu
```

`family_id`、`pickup_user_id` 是下一阶段 Family / Guardian 的稳定接入点。完整权限将采用 RBAC + family/child 数据范围；目前 SecurityFilterChain 仅搭建框架并开放接口，不能直接作为公网生产鉴权方案。

调度器每分钟查询 `PENDING + expected_pickup_time` 的有界时间范围，单条隔离异常。`alert_event.dedup_key` 唯一索引是最终幂等屏障。多实例阶段接入 ShedLock（MySQL 锁表）缩减重复计算，但唯一索引仍保留；通知升级为 transactional outbox + 有界重试，解决“事件已提交、通知失败”的可靠投递问题。

课程临时调整建议下一阶段增加 `course_schedule_override(schedule_id, schedule_date, action_type, override_start_time, override_end_time, replacement_course_id)`，查询时先取周模板，再按日期覆盖，不修改历史周模板。
