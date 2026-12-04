# 数据库脚本

MySQL 8.0+，InnoDB，utf8mb4。

最新迁移为 V043。在 V042 家庭食品之后执行 `upgrade/V043__agent_business_grants.sql`，支持保存逐项授权的 Agent 接口清单。已有密钥保持原有授权。

V041；在 V040 之后执行 `upgrade/V041__app_bot_alert_chat.sql`，为儿童群告警增加应用机器人的目标群。

V040，新增儿童应用机器人、成员绑定与命令事件去重表。升级到 V039 后执行 `upgrade/V040__child_command_bot.sql`。

V039，新增按儿童保存的群告警设置。已有数据库请先执行缺失迁移，再执行 `upgrade/V039__child_alert_route.sql`。

V038：在 V036 菜谱标签、V037 过敏原编码修复之后新增 `auth_api_key`，支持按儿童和操作范围授权的 Agent API Key。部署此功能前须按序执行缺失迁移；已有数据卷不会自动升级。新库的 `full_schema.sql` 和 Compose 初始化链已同步。API Key 数据库存摘要、时间使用 UTC，接入说明见 [Agent API](../docs/agent-api.md)。

Phase 14B 最新为 V033：在 V031–V032 Notification Core 后新增报告模板/章节、设置、报告、不可变快照、生成作业和私有导出索引，共 8 张表。新空库全量脚本与 V001–V033 顺序升级均已实际验证：129 张表、33 个版本，列与索引差异 0。15 类报告模板有种子；没有医学标准种子。以下 Phase 12 内容为历史验收记录，不代表最新迁移上限。

最新增量已续至 V030：V029 Development/Behavior/Learning/School/Assessment 17 张结构化表，V030 可空兴趣开始日期。V029 仅预置领域与学科分类及 DEVELOPMENT_STANDARD_MANAGE 权限，不预置未经核验的里程碑年龄表。V022–V028 为 Medical Visit、儿童保健与共享附件。部署前按序执行缺失迁移。

Phase 12：两个独立 MySQL 8.4 空库分别验证 full_schema 和 V001–V030，均 112 表、30 版本；列、索引、CHECK、外键元数据逐项一致。没有修改既有迁移。

2026-09-12 在两个独立 MySQL 8.4 新库分别验证 full_schema 与 V001–V028：95 表、28 版本；1594 列、538 索引行、53 CHECK 和 97 外键元数据行逐项一致。Compose 初始化链与完整脚本同步；已有数据库卷不会自动执行新增迁移。

- 新部署：在 `sqls` 目录执行 `mysql -uUSER -p DATABASE < full_schema.sql`。全量文件不依赖其他脚本，亦可从仓库根目录执行 `mysql -uUSER -p DATABASE < sqls/full_schema.sql`。
- 老版本升级：按版本号顺序，仅执行尚未执行的 `upgrade/Vxxx__*.sql`。
- 每次结构变化都必须新增下一个 Vxxx 文件，并同步 `full_schema.sql`。
- 已发布 migration 不得修改。`schema_version` 记录人工执行历史；生产环境应由发布流水线校验并执行。

当前版本顺序：V001 基础版本表、V002 儿童档案、V003 课程与周课表、V004 接送与告警、V005 用户认证、V006 儿童成员、V007 邀请、V008 平台 RBAC、V009 审计日志、V010 每日记录与设置、V011 每日任务、V012 儿童时间轴、V013 生长测量与分析、V014 每日协作增强、V015 未知观察与任务提醒索引、V016 Nutrition Core V1、V017 Allergy & Meal Planning Core V1、V018 飞书一次性安全绑定、V019 Sleep Core V1、V020 Activity Core V1、V021 Health Event Core V1（开发中；新代码部署前需执行）。

V006 不会为既有 Child 猜测 Owner。升级旧环境后必须按 [既有 Child Owner 迁移说明](../docs/migration-child-owner.md) 完成人工核验和绑定。
