# Development & Behavior Core V1

children-assistantor Phase 12 使用独立结构化记录表，不以 JSON 覆盖全部业务。V029 新增 17 表、12 个领域分类及 7 个学科分类；V030 允许兴趣开始日期未知。既有 V001–V028 保持不变。

## 入口与接口

家庭菜单「发展与行为」：/app/children/:childId/development。首页提供发展摘要；管理入口 /admin/development。所有接口沿用 /api/v1、JWT、ChildPermissionService 和审计。

儿童资源：development/milestone-observations、behavior-observations、emotion-observations、social-observations、school-profiles、learning-profiles、learning-observations、subject-progress、school-adaptation、interests、development-assessments。列表 GET 和创建 POST 位于 /children/{childId}/资源；单条 GET/PUT/DELETE 位于 /资源/{id}，里程碑不提供 PUT。列表 from/to 必填、source 可选，最多十年、1000 条；超限明确要求缩小日期范围，不静默截断。

development/summary、development/milestones、development/trend、development/definitions、development/setting 提供汇总、按来源历史、趋势、字典、配置。趋势支持 7d/30d/90d/1y 和历史截止日期、领域、来源；每日记录数 null 表示未记录。页面表格和条数图不是心理评分。

## 年龄

月龄依据儿童生日与记录当日，用完整日历月计算；时间记录保存儿童时区、当地日期和 UTC。未来实际观察、出生前观察拒绝。年龄阶段为产品导航：0–11 月 INFANT、12–35 月 TODDLER、36–71 月 PRESCHOOL、72–143 月 SCHOOL_AGE、144–216 月 ADOLESCENT；非临床标准。能力年龄范围来自显式选择的来源版本，不由阶段名称推断。

## 权限与联动

儿童所有者、儿童管理员、监护人拥有五组发展/行为/学习/学校/评估读写动作；Viewer、PickupOnly、无关用户无权查看。管理员记录查询要求 CHILD_READ 且审计，字典/版本管理要求 DEVELOPMENT_STANDARD_MANAGE；系统角色不自动获得家庭附件下载权。

里程碑达成、学校、兴趣和评估按记录显式选择写入 GUARDIAN_ONLY Timeline。普通观察不刷主时间轴。删记录撤销对应 Timeline，使用逻辑删除。课程/就诊/体检必须同一儿童；不复制专业测量或创建诊断。共享附件复用 Medical 存储。

手动练习 POST development/practice-tasks，包含 title、description、taskDate、requestId(UUID)，只创建既有 CUSTOM DailyTask，source=DEVELOPMENT。请求幂等，日期限今天至一年内；完成只改变任务状态，不自动宣布能力达成。自动任务仅来自明确录入的评估复查日期，且提醒默认关闭。

## 运行与验收

本轮使用 Java 21、MySQL 8.4 独立数据库。full_schema 与 V001–V030 逐条升级均为 112 表、30 个版本；列、索引、外键、CHECK 元数据一致。全量 clean test / clean package 262 项测试通过；前端类型/生产构建、8 项 CSV 单元测试与 34 项桌面/手机 Playwright 全量回归通过。详细证据见 IMPLEMENTATION_SUMMARY.md。Docker/Podman 未安装，真实飞书凭据未提供，不能宣称容器或群发送验收通过。

Phase 9/10 仍有既有依赖缺口：Diagnosis、Medication、Lab、Examination、完整 Episode 生命周期等不是本阶段实现。此阶段只关联已存在的 Medical Visit、Physical Exam、Course 和共享附件，不伪称前置阶段全完成。
