# Children 模块

儿童档案是当前聚合根，`family_id` 可空以便下一阶段迁移到家庭聚合。姓名必填；生日通过 Bean Validation 禁止未来日期；时区在服务层由 `ZoneId.of` 校验，因此只接受有效 IANA 时区。删除使用 MyBatis-Plus 逻辑删除，查询默认排除已删除记录。
