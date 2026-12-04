# API Key 与 Agent 接入

在账号设置 `/app/account` 的「API 授权」标签页创建密钥或点击已有密钥的「配置权限」。可搜索接口、逐项勾选、全选一个分类或全选当前范围可授权的操作。保存后，Agent 下次请求使用新配置，密钥字符串保持有效。

## 使用 Agent Skill

将仓库的 `skills/children-care-agent` 整个目录复制到客户端的 Skills 目录。以 Codex 的用户级 Skills 目录为例，在仓库根目录运行以下命令。运行环境需要 Python 3.8 或以上版本。

```sh
mkdir -p ~/.agents/skills
cp -R skills/children-care-agent ~/.agents/skills/
python3 ~/.agents/skills/children-care-agent/scripts/care.py configure
```

在本地终端输入系统根地址和 API Key。脚本会隐藏密钥输入，验证连接后保存到当前用户的配置文件，并显示儿童范围及权限分类。托管 Agent 也可以直接注入 `CHILDREN_API_BASE_URL` 和 `CHILDREN_API_KEY` 两个环境变量。远程地址使用 HTTPS，Compose 本机入口通常是 `http://localhost:3000`。

在能加载该 Skill 的 Agent 中说「用 $children-care-agent 看看我授权了哪些操作」或「查看小雨今天的每日记录」。Agent 会根据实时授权选择接口。自行部署反向代理时，将 `/api/` 和精确路径 `/v3/api-docs` 转发到同一后端，后者提供参数与数据模型。可用 `discover --all` 在终端核对勾选项。[Skill 使用说明](../skills/children-care-agent/SKILL.md)

## 部署

已有数据库按版本顺序执行缺失迁移，直到 `sqls/upgrade/V043__agent_business_grants.sql`，再更新前后端。V043 扩大授权清单的存储容量，已有密钥保留原儿童和操作范围。新空库可使用 `sqls/full_schema.sql` 或 Compose 初始化链。

## 授权范围

- **指定儿童**是默认选项。选择儿童和操作后，Agent 可使用基础接口及目录内带儿童路径参数的授权业务接口。系统检查成员关系和原业务权限。
- **整个账号**包括当前和未来可访问的儿童，支持账号级列表、按资源 ID 操作、创建档案及个人通知。平台后台操作还需要签发人具备相应平台权限，调用时会再次检查。
- **全选可授权操作**保存一份明确的操作清单。系统新增接口后，需要在配置页面再次勾选。选择某个模块的读取权限不会授予同一资源的写入权限。
- 登录、注册、刷新凭据、账号密码及身份修改、API Key 管理、成员授权、邀请、Owner 转移、后台账号状态和角色修改、机器人凭据和推送设备绑定均保留在原认证流程。API Key 可单独授权读取账号资料及脱敏的机器人配置。
- 有效期为 1–365 天，默认 90 天。完整密钥只随创建响应返回一次，数据库保存 SHA-256 摘要。撤销会阻止后续请求。

## 业务接口与发现

使用 `GET /api/v1/agent/capabilities` 获取本密钥已选的扩展业务接口，包含 `category`、`code`、`method`、`path` 和范围要求。后台权限变化也会反映在返回值中。用 `GET /api/v1/agent/me` 查看全部已授予的操作代码、`accountWide` 和当前可用的儿童 ID。

扩展业务接口按原方法和路径提供。例如授权 `POST:/children/{childId}/temperatures` 后，调用 `POST /api/v1/agent/business/children/{childId}/temperatures`。参数、校验、分页、文件上传和下载格式沿用原业务接口。可在 Swagger 或 `/v3/api-docs` 查看模型。后端注册与授权共用[操作目录](../src/main/resources/agent-operations.tsv)。

获取整个账号可授权业务权限的示例流程：

1. 登录账号，在「账号设置 → API 授权」选择「创建 API Key」。
2. 选择「整个账号」和「全选可授权操作」，设置有效期并创建。
3. 将一次性显示的密钥配置为 Agent 的 `X-API-Key`，调用 `/api/v1/agent/capabilities` 获取操作清单。
4. 需要缩权时点「配置权限」，取消操作或改为「指定儿童」，保存后即可生效。

## 基础接口兼容性

以下十项授权继续用于原有的基础关爱接口，升级不会给旧密钥自动追加扩展业务权限。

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

## 基础关爱接口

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
| POST | `/api/v1/me/api-keys` | `{name,scopes,childIds,expiresInDays,accountWide}`，返回 `{apiKey,secret}` |
| PUT | `/api/v1/me/api-keys/{id}/permissions` | 更新 `{accountWide,childIds,scopes}`，仅限本人的有效密钥 |
| DELETE | `/api/v1/me/api-keys/{id}` | 撤销自己的密钥，重复撤销不改变状态 |

`accountWide` 默认为 false，必须提供非空 `childIds`。选择 true 时传空数组。

密钥列表、创建响应及 Agent 响应设置 `Cache-Control: no-store`。Agent 业务接口拒绝账号 JWT，避免调用方误用登录会话。

## 审计与验证

创建、改配和撤销会记录 `API_KEY_CREATE`、`API_KEY_PERMISSIONS` 和 `API_KEY_REVOKE`。已通过鉴权的 Agent 请求额外记录 `operator_type=API_KEY`、密钥 ID、所属账号、方法、路径、儿童 ID、HTTP 状态与结果；业务操作继续保留原业务审计。密钥元信息记录最近通过鉴权的时间和连接来源 IP，来源使用服务端看到的对端地址（经代理部署时可能为代理 IP）。不会记录请求头、查询参数、正文、响应或完整密钥。未知/无效密钥未能解析出身份，不产生该密钥的请求审计。

回归测试包含真实 Spring Security 过滤器链、真实 MyBatis + 隔离 H2 的密钥持久化、儿童范围与 scope 拒绝、当前成员权限变化、账号停用、过期/撤销、跨账号撤销、跨儿童资源 ID、儿童时区和浏览器一次性展示。前端 Playwright 使用隔离 mock API，不访问业务数据库。真实 MySQL 与部署联调需在隔离环境另行执行。
