# 既有 Child 的 Owner 迁移

V006 不自动创建用户，也不会猜测 `family_id` 对应的人。升级后，既有 Child 在补齐 `child_member` 前将无法通过家庭端访问，这是有意的安全默认值。

推荐流程：

1. 先执行 V005–V009。
2. 让实际监护人正常注册，取得 `sys_user.id`。
3. 由数据管理员核验儿童与监护人的真实归属。
4. 对每个无 Owner 的 Child 执行显式绑定，并把操作人写入 `created_by/updated_by`。

```sql
INSERT INTO child_member
  (child_id, user_id, relation_type, member_role, display_name,
   is_primary, status, joined_at, created_by, updated_by)
VALUES
  (:child_id, :verified_user_id, :relation_type, 'CHILD_OWNER', :display_name,
   1, 'ACTIVE', NOW(), :operator_user_id, :operator_user_id);
```

迁移后检查：

```sql
SELECT c.id, c.name, COUNT(cm.id) AS active_owner_count
FROM child c
LEFT JOIN child_member cm ON cm.child_id = c.id
  AND cm.member_role = 'CHILD_OWNER' AND cm.status = 'ACTIVE' AND cm.deleted = 0
WHERE c.deleted = 0
GROUP BY c.id, c.name
HAVING active_owner_count <> 1;
```

结果必须为空。不要建立共享“默认 Owner”或虚假用户；无法核验的数据应保持不可访问并进入人工处理清单。
