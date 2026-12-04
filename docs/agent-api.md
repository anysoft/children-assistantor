# API Key 与 Agent 接入

账号设置 `/app/account` 提供 API Key 的创建、查看状态和撤销。Agent 可通过独立的 `/api/v1/agent` 接口读取关爱信息，以及在明确授权后更新每日记录、成长测量、任务和告警。此版本交付接入接口，不包含自主运行的 Agent 或定时自动操作。

## 部署

已有数据库按顺序执行尚未执行的迁移，包括 V036、V037，再执行 `sqls/upgrade/V038__agent_api_keys.sql`。新空库可使用 `sqls/full_schema.sql`，Compose 初始化链也已加入 V038。已有 MySQL 数据卷不会自动执行新迁移。部署后更新前后端服务。

迁移只新增 `auth_api_key` 和版本记录，不生成任何默认密钥。API Key 依赖现有用户和儿童成员关系，无需另配服务器主密钥。

## 授权模型

1. 使用正常账号登录，在账号设置中创建密钥；填写名称，明确选择儿童、操作权限和有效期（1–365 天，默认 90 天）。不支持通配儿童或自动授权未来加入的儿童。
2. 创建时检查每个儿童与每项操作是否都在当前成员权限内。拥有平台管理员角色不会额外获得儿童访问权。
3. 每次业务请求同时满足：密钥有效、所属账号有效、密钥包含该儿童和 scope、账号当前仍有对应儿童成员权限。
4. 完整密钥只随创建响应返回一次；列表仅返回公开前缀和元信息。数据库只存 SHA-256 摘要，客户端不持久化完整密钥。丢失后创建新密钥，切换调用方配置，再撤销旧密钥。
5. 撤销后的新请求返回 401；撤销不会中断已经开始执行的请求。密钥不能管理其他密钥、修改成员、转移 Owner、删除儿童或进入平台后台。

密钥由安全随机数生成，格式为 `ca_<公开前缀>.<随机凭据>`。所有密钥时间按 UTC 存储，API 返回带 `Z` 的时间，界面按浏览器时区显示。资源 ID（包括 `childIds`）在 JSON 中使用字符串。

| Scope | 操作 | 对应儿童权限 |
|---|---|---|
| `CHILD_READ` | 儿童列表和档案 | `VIEW_PROFILE` |
| `DAILY_READ` | 查询每日记录 | `VIEW_DAILY` |
| `DAILY_WRITE` | 保存、更新每日记录 | `MANAGE_DAILY` |
| `GROWTH_READ` | 查询成长测量 | `VIEW_GROWTH` |
| `GROWTH_WRITE` | 新增成长测量 | `CREATE_GROWTH` |
| `TASK_READ` | 查询已有每日任务 | `VIEW_DAILY` |
| `TASK_WRITE` | 更新已有任务状态及完成值 | `MANAGE_DAILY` |
| `ALERT_READ` | 查询告警 | `VIEW_ALERT` |
| `ALERT_WRITE` | 确认已查看告警 | `ACK_ALERT` |
| `COURSE_READ` | 查询课程与课表 | `VIEW_COURSE` |

写 scope 不自动包含读 scope，需分别选择。页面默认只选儿童、每日记录、任务、告警的读取权限；授权儿童必须手动选择。

## 调用方式

通过 HTTPS 使用 `X-API-Key` 请求头，或 `Authorization: Bearer <完整密钥>`，每次请求只使用一种凭据。重复鉴权头、同时提交 API Key 和账号 JWT 均返回 401。不要把密钥放入 URL、查询参数、日志或源码。

下面示例假定在调用环境中已安全配置 `CHILDREN_API_KEY`、`CHILDREN_API_BASE_URL` 和 `CHILD_ID`；`CHILDREN_API_BASE_URL` 为服务域名，不含 `/api/v1`。

```bash
curl --fail-with-body \
  -H "X-API-Key: ${CHILDREN_API_KEY}" \
  "${CHILDREN_API_BASE_URL}/api/v1/agent/me"

curl --fail-with-body \
  -H "X-API-Key: ${CHILDREN_API_KEY}" \
  "${CHILDREN_API_BASE_URL}/api/v1/agent/children"

# 日期使用儿童所在时区的记录日期。
curl --fail-with-body -X PATCH \
  -H "X-API-Key: ${CHILDREN_API_KEY}" \
  -H 'Content-Type: application/json' \
  -d '{"waterMl":800,"remark":"家庭关爱助手协助记录"}' \
  "${CHILDREN_API_BASE_URL}/api/v1/agent/children/${CHILD_ID}/daily-records/2026-12-05"
```

返回结构沿用 `{"code":0,"message":"success","data":...}`。401 表示密钥不可用或账号无效；403 表示 scope、儿童范围或当前成员权限不足；400 表示参数未通过业务校验。Swagger 的 “Agent API” 分组已声明 `X-API-Key` 鉴权，可查看具体请求和响应模型。

## Agent 接口

以下路径均以 `/api/v1/agent` 为前缀。`GET /me` 返回 `apiKeyId`、名称、授予的 scopes 和当前仍有活跃成员关系的 childIds；它用于连接检查，具体业务能力还需通过对应接口验证。

| 方法 | 路径 | Scope / 参数 |
|---|---|---|
| GET | `/me` | 有效 API Key |
| GET | `/children` | `CHILD_READ`，返回授权范围与当前档案读取权限的交集 |
| GET | `/children/{childId}` | `CHILD_READ` |
| GET | `/children/{childId}/daily-records` | `DAILY_READ`；可选 `from,to,page,size` |
| GET | `/children/{childId}/daily-records/today` | `DAILY_READ`；儿童当地今天 |
| GET | `/children/{childId}/daily-records/{date}` | `DAILY_READ`；日期 `YYYY-MM-DD` |
| PUT / PATCH | `/children/{childId}/daily-records/{date}` | `DAILY_WRITE`；沿用 `DailyRecordPatchRequest` |
| GET | `/children/{childId}/growth-records` | `GROWTH_READ`；可选 `from,to,page,size` |
| POST | `/children/{childId}/growth-records` | `GROWTH_WRITE`；`measurementDate,heightCm,weightKg,measurementSource` 必填 |
| GET | `/children/{childId}/daily-tasks` | `TASK_READ`；可选 `date`，默认儿童当地今天 |
| PATCH | `/children/{childId}/daily-tasks/{taskId}` | `TASK_WRITE`；`{"status":"COMPLETED","completedValue":30}` |
| GET | `/children/{childId}/alerts` | `ALERT_READ`；可选 `status,page,size` |
| POST | `/children/{childId}/alerts/{alertId}/ack` | `ALERT_WRITE` |
| GET | `/children/{childId}/courses` | `COURSE_READ` |
| GET | `/children/{childId}/course-schedules` | `COURSE_READ`；可选 `date,dayOfWeek` |
| GET | `/children/{childId}/course-schedules/today` | `COURSE_READ`；儿童当地今天 |
| GET | `/children/{childId}/course-schedules/week` | `COURSE_READ`；可选 `weekOf`，默认儿童当地本周 |

分页默认 `page=1,size=20`，`size` 上限 100。每日记录与成长测量沿用原系统的字段校验、未来日期限制和专业模块字段保护。任务读取只查询已有任务，不触发生成或刷新；接送任务仍须通过原接送流程确认，不能通过任务状态接口代替。

成长测量新增接口未提供幂等键。调用方遇到响应丢失应先查询已有记录确认结果，避免盲目重试 POST 生成重复测量。任务和告警按资源 ID 操作时仍会验证资源属于路径中的儿童。

## 浏览器管理接口

以下接口仅接受现有账号登录凭据；API Key 访问返回 403。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/me/api-keys` | 只列出自己的密钥元信息 |
| GET | `/api/v1/me/api-keys/scopes` | 可授权范围的代码、名称和描述 |
| POST | `/api/v1/me/api-keys` | `{name,scopes,childIds,expiresInDays}`，返回 `{apiKey,secret}` |
| DELETE | `/api/v1/me/api-keys/{id}` | 撤销自己的密钥，重复撤销不改变状态 |

密钥列表、创建响应及 Agent 响应设置 `Cache-Control: no-store`。Agent 业务接口拒绝账号 JWT，避免调用方误用登录会话。

## 审计与验证

创建和撤销写入现有审计日志，操作为 `API_KEY_CREATE`、`API_KEY_REVOKE`。已通过鉴权的 Agent 请求额外记录 `operator_type=API_KEY`、密钥 ID、所属账号、方法、路径、儿童 ID、HTTP 状态与结果；业务操作继续保留原业务审计。密钥元信息记录最近通过鉴权的时间和连接来源 IP，来源使用服务端看到的对端地址（经代理部署时可能为代理 IP）。不会记录请求头、查询参数、正文、响应或完整密钥。未知/无效密钥未能解析出身份，不产生该密钥的请求审计。

回归测试包含真实 Spring Security 过滤器链、真实 MyBatis + 隔离 H2 的密钥持久化、儿童范围与 scope 拒绝、当前成员权限变化、账号停用、过期/撤销、跨账号撤销、跨儿童资源 ID、儿童时区和浏览器一次性展示。前端 Playwright 使用隔离 mock API，不访问业务数据库。真实 MySQL 与部署联调需在隔离环境另行执行。

本次验证：API Key 专项 36 项通过；完整后端回归 222 项通过、115 项因未配置隔离 MySQL 而跳过，Maven 打包成功；前端生产构建、11 项单元测试与桌面/手机 2 项 API Key 浏览器回归通过。V038 与全量 SQL 内容一致、迁移版本无重复、Compose 初始化链完整。本机使用 JDK 26，验证时显式开启注解处理、预加载 Mockito agent 并使用 AWT headless 模式；项目目标仍为 Java 21。本次未连接真实 MySQL，也未执行线上迁移或部署。
