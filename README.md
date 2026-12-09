
# children-assistantor

## v0.1.9

新增基于菜谱的膳食计划生成、餐次组合模板、学校菜单导入与 Agent 周计划能力，完善飞书儿童告警路由和账号设置。已有数据库部署前需执行 `sqls/upgrade/V044__meal_composition_template.sql`；新空库使用完整建表脚本。

以儿童为中心的健康成长与家庭管理平台。仓库包含 Spring Boot API、Vue Web 家庭端/管理端、MySQL migrations，以及可收发群消息和图文告警的飞书机器人。

## API Key 与 Agent 接入

账号设置支持按业务分类搜索、逐项授权和全选，可配置指定儿童或整个账号。Agent 用 `/api/v1/agent/capabilities` 查询已选业务接口，调用时沿用签发账号的业务权限。有效密钥可随时改配或撤销。部署前须升级至 V043。详见 [Agent API 接入文档](docs/agent-api.md)。

支持 Agent Skills 的客户端可安装[儿童关爱 Skill](skills/children-care-agent/SKILL.md)。配置系统地址和 API Key 后，即可用自然语言查询权限、读取记录及办理已授权的业务。[安装与连接](docs/agent-api.md#使用-agent-skill)

## Reports & Longitudinal Record Core V1（Phase 14B）

V033 接入 15 类报告、不可变快照与历史修订、数据库异步任务、儿童时区计划、私有中文 PDF/HTML/JSON、报告通知和重要事件长期档案。家庭入口为儿童菜单“报告”，管理入口为 `/admin/reports`。部署前按顺序执行到 V033，或在新空库执行 `sqls/full_schema.sql`，不要在已有库重复执行全量脚本。

设计和 API 见 [报告架构](docs/report-architecture.md)、[快照版本](docs/report-snapshot-versioning.md)、[私有导出](docs/report-pdf.md)、[长期档案](docs/longitudinal-record.md)、[安全边界](docs/report-security.md)。本阶段不包含 AI，也不假定尚未交付的完整 Medical 工作流可用；缺失章节显式标记。验收与剩余边界见 `IMPLEMENTATION_SUMMARY.md` 的 Phase 14B 章节。

## Development & Behavior Core V1（Phase 12）

发展与行为、学校学习、兴趣优势、专业评估和私有附件已接入家庭端与管理端；数据库续至 V030。保留来源、版本、历史月龄和缺失值，不自动诊断或生成训练处方。默认没有未经核验的里程碑年龄种子；需管理员导入并由家庭明确选定版本。参见 [模块说明](docs/development-module.md)、[里程碑与来源](docs/development-milestones.md)、[安全边界](docs/development-safety-boundary.md)。最终验收证据与限制见 IMPLEMENTATION_SUMMARY.md。

## Medical Core（Phase 10 开发中）

Phase 11 Preventive Care Core V1 已补齐疫苗计划/记录、视力/验光/眼轴/处方、牙科/牙位事件、体检与真实 Growth/Vision 关联、共享私有附件、Task/Alert/Timeline 和家庭 Web/Admin；迁移续至 V028。Admin 支持 JSON / CSV 预览及人工确认发布，没有预置未经核验的疫苗时间表。[交付范围、验收与部署边界](docs/preventive-care.md)列出实际能力；Docker 和真实飞书发送仍需环境验收。

首批V022已接入Medical Visit CRUD、计划/实际状态、Episode关联、权限审计与主Timeline；共享私有附件于 Phase 11 补齐。Diagnosis、Medication、Lab、Examination、Follow-up及完整 Medical Web/Admin仍未交付。完整121节范围与Phase9依赖缺口见[Medical实施计划](docs/medical-implementation-plan.md)，当前Visit接口见[就医记录](docs/medical-visit.md)。不自动诊断或开药。

## Health Event Core / Symptom / Temperature / Health Episode（Phase 9 开发中）

V021 已增加八张结构化健康表与23种症状定义，第一批实现包含体温 CRUD、儿童时区校验、最新/最高体温计算、跨日计算基础和 Daily 专业字段保护。症状/Episode生命周期、健康趋势/规则/任务及完整Web/Admin尚未交付；详见[Phase 9 实施计划](docs/health-implementation-plan.md)。本阶段不自动诊断、不生成无来源临床阈值，也不包含处方模块。部署新代码前须执行V021。

## Activity Core / Outdoor / Screen Time（开发中）

V020、记录 CRUD、独立指标汇总/趋势、WHO 参考、家庭目标与 Daily/Task/Timeline 联动已加入；课程支持明确确认实际参与后记录。专用 Activity Web/Admin、规则/调度、零屏幕观察和 Dashboard 目标状态均已实现，正在补齐完整浏览器与逐项验收。当前证据与剩余门槛见 [Activity 实施进度](docs/activity-implementation-plan.md)，提醒规则和通知边界见 [Activity 告警规则](docs/activity-alert-rules.md)；请勿将功能存在视为完整阶段已交付。

## Sleep Core V1

专业睡眠记录、夜醒、时区快照、每日汇总、AASM 年龄参考、家庭目标、7/30/90 日趋势、任务与提醒已接入。入口为儿童菜单「睡眠」，管理端支持按儿童查询并审计。

数据库新增 V019；旧 Daily 夜间睡眠值保留原口径，专业 Sleep 汇总采用含午睡的总睡眠。详见 [模块说明](docs/sleep-module.md)、[计算规则](docs/sleep-calculation.md)、[参考来源](docs/sleep-reference.md)、[告警规则](docs/sleep-alert-rules.md)。

阶段仍在最终验收中，详见 [验收计划](docs/sleep-implementation-plan.md)；不将日志通知视为真实飞书群联调，也不将本地构建视为 Docker 镜像验证。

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

默认让浏览器使用一个地址访问页面和 `/api/`。局域网 IP、域名或非默认端口均可；同域部署可留空 `APP_CORS_ALLOWED_ORIGINS` 和 `VITE_API_BASE_URL`。

**Docker Compose**：复制 `.env.example` 为 `.env`，填写数据库密码和 JWT 密钥，再启动：

```bash
docker compose up -d
```

**主机部署**：准备 Java 21、Maven、Node.js 24+ 和 MySQL 8，初始化新库后构建后端和静态页面：

```bash
mysql -u root -p family_growth < sqls/full_schema.sql  # 仅用于新建空库
mvn -DskipTests package
(cd web && npm ci && npm run build)
```

将 `web/dist/` 发布到站点根目录，前端路由回退到 `index.html`。同机网关部署示例（在服务环境设置 `DB_HOST`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD` 和 `JWT_SECRET`）：

```bash
SERVER_ADDRESS=127.0.0.1 SERVER_FORWARD_HEADERS_STRATEGY=framework \
  java -jar target/children-assistantor-*.jar --spring.profiles.active=prod
```

在已有 HTTP/HTTPS 网关上将 `/api/` 原路径转发到 `http://127.0.0.1:8080`。若网关与后端分机部署，将地址改成对应内网地址，限制后端仅接受可信网关访问。Nginx 配置示例见下文「入口与跨域配置」。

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

## 儿童群告警设置

升级已有数据库时先执行 `sqls/upgrade/V039__child_alert_route.sql`。在家庭端选择儿童，进入 **账号设置 → 群告警设置**。儿童 owner 可选择沿用部署默认、关闭或发送至指定群，并设置最低等级。首次使用默认继承部署配置。

升级至 V041 后，已配置群命令机器人的 Owner 可在群告警设置中选择「使用应用机器人」，从该儿童已授权的群 ID 中选一个接收告警。投递沿用应用的平台和凭据；停用应用会暂停投递，更换应用或移除所选群后需要重新选择。

Webhook 模式下，在目标群添加自定义机器人，选择飞书或 Lark，粘贴 Webhook 地址或 token；机器人启用签名时填入签名密钥。保存后对该儿童的后续告警立即生效。Webhook 凭据加密保存，部署可用 `FEISHU_SETTINGS_KEY` 设置独立稳定的加密密钥，默认从 JWT 密钥派生。更换加密密钥后需重新录入已有凭据。个人站内通知和浏览器推送仍在「通知设置」中管理。

## 飞书机器人

已有数据库升级至 V040 后，儿童 Owner 可在 **账号设置 → 当前儿童的群命令机器人** 选择飞书或 Lark，填写 App ID、App Secret、Verification Token 和允许接收命令的群 ID，启用并保存。系统按平台选择 API 域名。开放平台需开启机器人及相应 IM 权限，订阅 `im.message.receive_v1`，使用页面显示的公网 HTTPS 回调地址（每个儿童独立）及明文事件模式。将应用发布并加入允许的群。每个独立回调应使用独立应用。

家庭成员在同一卡片生成该儿童专用的十分钟绑定码，在允许的群里 @机器人并发送绑定命令。换应用或平台后需重新绑定。该机器人仅执行当前儿童范围内、且绑定成员有权执行的命令。

部署级应用机器人可用 `FEISHU_PLATFORM=FEISHU` 或 `LARK` 选择应用令牌、群消息及回复 API 所用平台，并配置该平台应用的凭据和事件回调。

支持两种主动告警方式，可同时启用：

1. 飞书应用机器人：使用 `FEISHU_APP_ID` / `FEISHU_APP_SECRET` 获取 tenant token，向 `FEISHU_ALERT_CHAT_IDS`（逗号分隔）发送交互式卡片。
2. 自定义机器人 webhook：配置 `FEISHU_WEBHOOK_URL`，启用签名时同时配置 `FEISHU_WEBHOOK_SECRET`。

接收群消息需在飞书开放平台为应用开启机器人能力，订阅 `im.message.receive_v1`，把回调 URL 配为：

```text
https://你的域名/api/v1/integrations/feishu/events
```

将开放平台的 Verification Token 配为 `FEISHU_VERIFICATION_TOKEN`。当前使用 verification-token 明文事件模式（生产必须 HTTPS），不要开启 Encrypt Key。`FEISHU_ENABLED=true` 时必须设置 Verification Token；用 `FEISHU_ALLOWED_CHAT_IDS` 明确列出可执行命令的群，白名单为空时命令入口会 fail-closed，不处理任何群命令。

```bash
export FEISHU_ENABLED=true
export FEISHU_APP_ID=cli_xxx
export FEISHU_APP_SECRET=xxx
export FEISHU_VERIFICATION_TOKEN=xxx
export FEISHU_ALERT_CHAT_IDS=oc_xxx,oc_yyy
export FEISHU_ALLOWED_CHAT_IDS=oc_xxx
export FEISHU_ALERT_IMAGE_KEY=img_xxx  # 可选，卡片配图需先上传取得 image_key
```

用户在 Web“账号设置”生成 10 分钟一次性绑定码，再由本人飞书账号在已授权群发送 `/fg bind <绑定码>`。系统从经过飞书校验的事件取得真实发送者 `open_id`；不允许客户端直接填写 Open ID。绑定后群内 @机器人可用：

```text
/fg help
/fg bind <一次性绑定码>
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
- Growth：真实 WHO LMS 参考、官方源文件 manifest 与运行时 SHA-256 校验、身高/体重/BMI、可追溯分析、3/6/12 月趋势、ECharts 曲线及谨慎告警；CHINA 标准未接入时明确不可用。
- Daily Record：结构化每日 Check-in、白名单快速更新、Child 时区、当日/七日生活趋势。
- Daily Task / Timeline：模板幂等生成、课程/接送引用任务、统一成长时间轴、按儿童时区执行的缺失记录 NOTICE 提醒。
- Nutrition：28 个营养素定义、食品/份量/冲调规则、Meal 与不可变快照、牛奶/特殊配方、补充剂、Daily/7-day 汇总、coverage、中国 DRI 2023 已核验子集、自定义目标、谨慎告警及家庭端/管理端页面。
- Allergy & Meal Planning：标准过敏原、儿童过敏/反应事件/偏好、食品过敏映射、可计算菜谱、过敏硬约束、确定性 1–14 天计划、年龄份量、锁定重优化，以及显式 plan-to-actual 执行。

数据库升级规则见 [sqls/README.md](sqls/README.md)。认证、权限、邀请、Web、后台、安全与旧 Child Owner 迁移说明见 [docs](docs)。当前结构版本为 V018。

## Phase 14A：Notification Core V1

新增独立 Event → Recipient → Delivery 通知核心、个人通知中心／铃铛、分类与儿童偏好、静默时段、Web Push 订阅、模板版本及管理员投递审计。IN_APP 与 WEB_PUSH 已实现；不替代 Alert 或 Daily Task，不新增飞书机器人。Web Push 默认关闭，需配置自己的 VAPID 密钥并由用户主动授权。

数据库升级顺序为 V031、V032；全量 SQL 与 Compose 初始化已同步。V032 修正 UTC 默认时间及区分大小写的幂等键，不重写历史业务迁移。界面入口：`/app/notifications`、`/app/settings/notifications`、`/admin/notifications`、`/admin/notification-templates`。

详见 [架构](docs/notification-architecture.md)、[Provider](docs/notification-provider.md)、[Web Push 部署与真机验收](docs/notification-web-push.md)、[偏好](docs/notification-preferences.md)、[安全](docs/notification-security.md)、[业务接入与依赖缺口](docs/notification-integration.md)。Medical Intake／Followup／Lab Recheck 当前只有内部适配协议，不能当作已完成业务工作流；真实 Push 与 Docker 验收受本地凭据／运行环境限制。

通知浏览器回归必须显式设置 `API_TEST_URL=http://localhost:8080` 和 `WEB_TEST_URL=http://localhost:15173`（或实际端口）。不要依赖各历史测试的默认后端端口。测试必须使用隔离数据库与测试账号。

## 后续规划（历史条目）

膳食计划加餐与更细的菜谱推荐评分、课程临时调整、ShedLock 多实例调度、可靠通知 outbox 与重试，以及后续睡眠、运动与医疗模块。

## 验证

`mvn clean test` / `mvn clean package`；前端 `npm install`、`npm run build`。

真实 MySQL 集成测试需先在隔离测试库执行 full_schema.sql，再设置 MYSQL_TEST_URL（JDBC URL）、MYSQL_TEST_USER、MYSQL_TEST_PASSWORD 后运行 Maven；不要指向生产库。未配置时只有 MySQL 集成测试跳过，单元回归照常运行。

浏览器验收：启动后端 localhost:18080 和前端 localhost:15173（VITE_API_BASE_URL 指向前者），在 web 目录执行 `npx playwright install chromium`、`npx playwright test`。测试注册独立测试家庭，覆盖桌面/移动端，勿对生产服务执行。

资源 ID 在 JSON 中为十进制字符串；分页数、年龄、测量值仍是数字。保留 com.familygrowth Java 命名空间和 family_growth 历史数据库名以兼容已有部署，正式项目名统一 children-assistantor。

第 5 个会话 Daily / Daily Task / Timeline 的历史要求、现有能力、本轮修复与验收边界见 [Daily 恢复核对记录](docs/daily-restoration-audit.md)。

### 大陆节假日与学校课表

后端订阅 [ShuYZ 大陆放假日历](https://github.com/lanceliao/china-holiday-calender) 的 `holidayCal-HO.ics`。启动时加载内置快照或上次成功同步的缓存，一分钟后检查更新，此后每 24 小时同步一次。缓存保存在后端持久化目录 `private-health/calendar`，下载或解析失败时继续沿用已有数据。

放假日期会跳过学校课程及关联的接送提醒。兴趣课、培训课和独立接送计划照常执行。周课表模板保留原有安排，调休补班日不自动补排学校课程。

### 入口与跨域配置

| 部署方式 | 配置 |
|---|---|
| Compose 同域 HTTP | 使用默认值，入口为 3000。 |
| 已有网关直接提供页面并终止 HTTPS | 网关保留外部 Host（含端口），覆盖协议头，再将 `/api/` 转发给后端。Spring Boot 使用 `SERVER_FORWARD_HEADERS_STRATEGY=framework`，Compose 已配置。 |
| 上层代理终止 HTTPS，再进入项目 Web 的 3000 | 配置一次 `TRUSTED_PROXY`（Web 看到的直接代理地址，如 IPv4 /32）；上层代理保留 Host 并覆盖 X-Forwarded-Proto。局域网 HTTP 仍可直连。旧变量 `SAMWAF_TRUSTED_PROXY` 继续有效，新变量优先。 |
| Web 镜像与后端分开部署 | 设置 Web 运行环境的 `API_UPSTREAM` 为 Web 可达的后端地址，例如 `http://10.0.0.8:8080`，仅含协议、主机和可选端口。 |
| 浏览器直接访问另一来源的 API | 构建前端时设置 `VITE_API_BASE_URL` 为 API 地址，在后端设置 `APP_CORS_ALLOWED_ORIGINS` 为允许的完整前端来源（多个用逗号分隔）。 |

主机 Nginx **直接接收浏览器 HTTP 或终止 TLS** 时，在现有站点的 `server` 块中加入以下配置。将 root 改为实际静态文件目录：

```nginx
root /srv/children-assistantor/web/dist;
location / {
    try_files $uri $uri/ /index.html;
}
location /api/ {
    client_max_body_size 11m;
    proxy_pass http://127.0.0.1:8080;
    proxy_set_header Host $http_host;
    proxy_set_header X-Forwarded-Host $http_host;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_set_header X-Forwarded-Port "";
    proxy_set_header X-Forwarded-Prefix "";
    proxy_set_header X-Forwarded-Ssl "";
    proxy_set_header Forwarded "";
    proxy_set_header X-Forwarded-For $remote_addr;
}
```

若代理回源与局域网直连在 Web 看来使用同一来源 IP，无法用 IP 区分两者。Compose 保留 `127.0.0.1:3001` 供同机 HTTPS 代理专用回源。

**可选排查**：Compose 可设置 `BACKEND_ACCESS_LOG_ENABLED=true` 后重建 backend，再执行 `bash verify-samwaf.sh` 检查域名、协议和登录预检。主机部署可传入同格式的 Nginx 和 Tomcat 访问日志文件：`bash verify-samwaf.sh --logs /path/to/web-access.log /path/to/backend-access.log`。Tomcat access log pattern 为 `%t host=%{Host}i proto=%{X-Forwarded-Proto}i %m %U %s`。日志和诊断脚本均为按需启用。
