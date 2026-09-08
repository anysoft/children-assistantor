# 数据库脚本

MySQL 8.0+，InnoDB，utf8mb4。

- 新部署：在 `sqls` 目录执行 `mysql -uUSER -p DATABASE < full_schema.sql`。全量文件不依赖其他脚本，亦可从仓库根目录执行 `mysql -uUSER -p DATABASE < sqls/full_schema.sql`。
- 老版本升级：按版本号顺序，仅执行尚未执行的 `upgrade/Vxxx__*.sql`。
- 每次结构变化都必须新增下一个 Vxxx 文件，并同步 `full_schema.sql`。
- 已发布 migration 不得修改。`schema_version` 记录人工执行历史；生产环境应由发布流水线校验并执行。

当前版本顺序：V001 基础版本表、V002 儿童档案、V003 课程与周课表、V004 接送与告警、V005 用户认证、V006 儿童成员、V007 邀请、V008 平台 RBAC、V009 审计日志、V010 每日记录与设置、V011 每日任务、V012 儿童时间轴、V013 生长测量与分析、V014 每日协作增强、V015 未知观察与任务提醒索引、V016 Nutrition Core V1、V017 Allergy & Meal Planning Core V1。

V006 不会为既有 Child 猜测 Owner。升级旧环境后必须按 [既有 Child Owner 迁移说明](../docs/migration-child-owner.md) 完成人工核验和绑定。
