
# children-assistantor

以儿童为中心的健康成长与家庭管理平台。仓库包含 Spring Boot API、Vue Web 家庭端/管理端、MySQL migrations，以及可收发群消息和图文告警的飞书机器人。

## 技术栈

截至 2026-09-07 选用的稳定 GA 版本：

| 组件 | 版本 |
|---|---:|
| Java | 21 |
| Spring Boot | 4.1.1 |
| MyBatis-Plus | 3.5.17 |
| MySQL Server | 8.4 LTS（兼容 8.0+） |
| MySQL Connector/J | 9.7.0（由 Spring Boot BOM 管理） |
| SpringDoc OpenAPI | 3.1.0 |
| Vue / Vite | 3.5.42 / 8.2.2 |
| Element Plus | 2.14.5 |

其他组件：Spring Validation、Spring Security 基础框架、Spring Scheduling、Jackson、Lombok、JUnit 5、Mockito、Testcontainers。

## 环境与启动

需要 JDK 21、Maven 3.6.3+、Node.js 24+、MySQL 8.0+。推荐直接启动本地环境：

```bash
export JWT_SECRET="$(openssl rand -base64 48)"
docker compose up --build
```

手动启动：

```bash
cd sqls
mysql -uroot -p family_growth < full_schema.sql
cd ..
export DB_HOST=localhost DB_NAME=family_growth DB_USERNAME=family_growth DB_PASSWORD=family_growth
mvn spring-boot:run
```

Web 开发模式：

```bash
cd web
npm install
npm run dev
```

- Web: <http://localhost:3000>（Compose）或 <http://localhost:5173>（开发模式）
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- 健康检查: <http://localhost:8080/actuator/health>

## 项目结构

`com.familygrowth` 下按 `children`、`course`、`pickup`、`alert`、`member`、`growth`、`daily`、`nutrition`、`planning`、`system`、`integration.feishu` 分模块。`web/` 是 Vue 3 单页应用，以 FamilyLayout 和 AdminLayout 区分家庭端与平台后台。

## 登录与管理员初始化

用户可在 `/login` 注册或使用用户名密码登录。Access Token 为短周期 JWT，Refresh Token 会轮换且数据库只存摘要。默认不内置任何管理员账号。

仅首次部署需要管理员时显式设置下列环境变量；创建完成后应关闭开关：

```bash
export BOOTSTRAP_ADMIN_ENABLED=true
export BOOTSTRAP_ADMIN_USERNAME=platform-admin
export BOOTSTRAP_ADMIN_PASSWORD='由密码管理器生成的至少 12 位强密码'
```

## 两套权限模型

- 平台 RBAC：`SUPER_ADMIN`、`SYSTEM_ADMIN`、`OPERATOR`、`AUDITOR`，只控制 `/admin`。
- 儿童权限：`CHILD_OWNER`、`CHILD_ADMIN`、`GUARDIAN`、`VIEWER`、`PICKUP_ONLY`，存放在 `child_member`，按 Child 单独授权。

两者不会互相继承。平台管理员不会因此获得儿童资料访问权，家庭 Owner 也不会因此进入后台。所有儿童资源 API 都执行服务端权限检查。

## 飞书机器人

支持两种主动告警方式，可同时启用：

1. 飞书应用机器人：使用 `FEISHU_APP_ID` / `FEISHU_APP_SECRET` 获取 tenant token，向 `FEISHU_ALERT_CHAT_IDS`（逗号分隔）发送交互式卡片。
2. 自定义机器人 webhook：配置 `FEISHU_WEBHOOK_URL`，启用签名时同时配置 `FEISHU_WEBHOOK_SECRET`。

接收群消息需在飞书开放平台为应用开启机器人能力，订阅 `im.message.receive_v1`，把回调 URL 配为：

```text
https://你的域名/api/v1/integrations/feishu/events
```

将开放平台的 Verification Token 配为 `FEISHU_VERIFICATION_TOKEN`。当前使用 verification-token 明文事件模式（生产必须 HTTPS），不要开启 Encrypt Key。用 `FEISHU_ALLOWED_CHAT_IDS` 限制可执行命令的群；为空表示不限制。

```bash
export FEISHU_ENABLED=true
export FEISHU_APP_ID=cli_xxx
export FEISHU_APP_SECRET=xxx
export FEISHU_VERIFICATION_TOKEN=xxx
export FEISHU_ALERT_CHAT_IDS=oc_xxx,oc_yyy
export FEISHU_ALLOWED_CHAT_IDS=oc_xxx
export FEISHU_ALERT_IMAGE_KEY=img_xxx  # 可选，卡片配图需先上传取得 image_key
```

用户需先通过登录后的账号接口绑定飞书 `open_id`。群内 @机器人后可用：

```text
/fg help
/fg alerts <childId>
/fg ack <alertId>
/fg pickup <pickupRecordId>
```

应用机器人发送/回复消息需要相应 IM 权限，并需要被加入目标群。密钥只能通过环境变量或密钥管理系统注入，不得提交到仓库。

## 当前模块

- Auth：注册、登录、短期 JWT、Refresh Token 轮换、退出和飞书账号绑定。
- Child Member：多用户/多儿童关系、儿童级权限、唯一 Owner、Owner 转移与邀请链接。
- Children：REST CRUD、分页过滤、逻辑删除、生日和 IANA 时区校验；创建者自动成为 Owner。
- Course / Schedule：学校/培训/兴趣/其他课程共用模型；日期、星期、今日、周课表；时间和有效期校验；显式“最后一节课”及重叠冲突校验。
- Pickup：接送计划、按有效课表懒生成当日记录、幂等确认接到。
- Alert：提前、到点、超时告警，数据库唯一键去重，单条通知故障隔离，日志与飞书通知。
- Admin / Audit：平台 RBAC、用户启停、数据概览、关系排查、系统信息与关键操作审计。
- Web：家庭 Dashboard、儿童切换、档案、周课表、接送、告警、成员邀请、每日记录、成长时间轴、提醒设置和管理后台。
- Growth：真实 WHO LMS 参考、身高/体重/BMI、可追溯分析、3/6/12 月趋势、ECharts 曲线及谨慎告警；CHINA 标准未接入时明确不可用。
- Daily Record：结构化每日 Check-in、白名单快速更新、Child 时区、当日/七日生活趋势。
- Daily Task / Timeline：模板幂等生成、课程/接送引用任务、统一成长时间轴、按儿童时区执行的缺失记录 NOTICE 提醒。
- Nutrition：28 个营养素定义、食品/份量/冲调规则、Meal 与不可变快照、牛奶/特殊配方、补充剂、Daily/7-day 汇总、coverage、中国 DRI 2023 已核验子集、自定义目标、谨慎告警及家庭端/管理端页面。
- Allergy & Meal Planning：标准过敏原、儿童过敏/反应事件/偏好、食品过敏映射、可计算菜谱、过敏硬约束、确定性 1–14 天计划、年龄份量、锁定重优化，以及显式 plan-to-actual 执行。

数据库升级规则见 [sqls/README.md](sqls/README.md)。认证、权限、邀请、Web、后台、安全与旧 Child Owner 迁移说明见 [docs](docs)。

## 后续规划

膳食计划加餐与更细的菜谱推荐评分、课程临时调整、ShedLock 多实例调度、可靠通知 outbox 与重试，以及后续睡眠、运动与医疗模块。

## 验证

`mvn clean test` / `mvn clean package`；前端 `npm install`、`npm run build`。

真实 MySQL 集成测试需先在隔离测试库执行 full_schema.sql，再设置 MYSQL_TEST_URL（JDBC URL）、MYSQL_TEST_USER、MYSQL_TEST_PASSWORD 后运行 Maven；不要指向生产库。未配置时只有 MySQL 集成测试跳过，单元回归照常运行。

浏览器验收：启动后端 localhost:18080 和前端 localhost:15173（VITE_API_BASE_URL 指向前者），在 web 目录执行 `npx playwright install chromium`、`npx playwright test`。测试注册独立测试家庭，覆盖桌面/移动端，勿对生产服务执行。

资源 ID 在 JSON 中为十进制字符串；分页数、年龄、测量值仍是数字。保留 com.familygrowth Java 命名空间和 family_growth 历史数据库名以兼容已有部署，正式项目名统一 children-assistantor。
