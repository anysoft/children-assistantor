# 儿童成员与权限

`child_member` 是 User 与 Child 的唯一业务授权来源。现实关系 `relation_type` 与系统角色 `member_role` 完全独立；父亲、母亲等关系不会自动产生权限。

| 儿童角色 | 主要能力 |
|---|---|
| CHILD_OWNER | 全部儿童能力、成员管理、Owner 转移和删除儿童 |
| CHILD_ADMIN | 编辑资料、管理课程/接送/告警、管理普通成员 |
| GUARDIAN | 查看资料/课程/接送/告警/成员并确认接送 |
| VIEWER | 只读资料、课程、接送与告警 |
| PICKUP_ONLY | 仅课程时间、接送任务和接送状态确认 |

所有儿童资源先从资源本身解析 `child_id`，再调用统一的 `ChildPermissionService`；更新操作禁止通过请求改变资源所属儿童。平台管理员角色不会绕过这层检查，因此拥有后台权限不等于拥有儿童数据权限。

每个 Child 由数据库生成列唯一索引确保最多一个有效 Owner。Owner 不能直接删除或降级自己，只能通过 Owner Transfer 在同一事务中把旧 Owner 降为 Admin、把目标成员升为 Owner。
