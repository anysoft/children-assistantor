# 家庭成员邀请

Owner 与 Child Admin 可创建邀请。Owner 可邀请 Admin 或普通成员；Child Admin 只能邀请 Guardian、Viewer、Pickup Only。Owner 角色只能通过转移产生。

创建时可以填写已注册用户的用户名、手机号或邮箱，也可以填写尚未注册的手机号/邮箱以生成邀请链接。原始邀请 Token 只返回一次，数据库保存 SHA-256 摘要。默认 72 小时过期，可在 1–168 小时内选择。

状态流为 `PENDING -> ACCEPTED | REJECTED | EXPIRED | CANCELLED`。指定已注册用户的邀请只能由该账号接受；链接邀请由持有链接且已登录的用户接受。接受操作在事务中写入 `child_member`，唯一索引和状态检查共同防止重复绑定。

未登录访问 `/invite/:token` 可先查看邀请摘要，登录或注册后回到原链接接受或拒绝。创建者或当前儿童管理员可以取消尚未处理的邀请。
