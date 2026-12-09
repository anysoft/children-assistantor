# Phase 6B 膳食计划 API

以下示例使用 Bash、curl 和已授权的 API Key。BASE 是 HTTPS 站点根地址，CHILD_ID 为 discover 中的儿童 ID，CHILDREN_API_KEY 从本机环境注入。JWT 用户使用 /api/v1 路径和 Authorization Bearer 头。Agent 使用独立方法和路径授权，并继续执行儿童成员权限检查。

```bash
: "${BASE:?}" "${CHILD_ID:?}" "${CHILDREN_API_KEY:?}"
api="$BASE/api/v1/agent/business"
plans="$api/children/$CHILD_ID/meal-plans"
auth=(-H "X-API-Key: $CHILDREN_API_KEY" -H 'Content-Type: application/json')
curl -fsS "${auth[@]}" "$api/children/$CHILD_ID/recipes"
curl -fsS "${auth[@]}" "$plans/settings"
curl -fsS "${auth[@]}" "$plans/week?startDate=2026-12-14"
curl -fsS "${auth[@]}" -H "Idempotency-Key: breakfast-$CHILD_ID-20261214-v1" \
  -d '{"startDate":"2026-12-14","endDate":"2026-12-20","mealTypes":["BREAKFAST"],"dryRun":true}' "$plans/generate"
curl -fsS "${auth[@]}" -H "Idempotency-Key: school-$CHILD_ID-20261214-v1" \
  -d '{"startDate":"2026-12-14","endDate":"2026-12-20","days":[{"date":"2026-12-14","meals":[{"mealType":"LUNCH","items":[{"recipeName":"番茄炒蛋"},{"foodName":"苹果"}]}]}]}' "$plans/import-school-menu"
curl -fsS "${auth[@]}" -H "Idempotency-Key: dinner-$CHILD_ID-20261214-v1" \
  -d '{"startDate":"2026-12-14","endDate":"2026-12-20","mealTypes":["DINNER"],"considerActualIntake":false}' "$plans/generate"
curl -fsS "${auth[@]}" -H "Idempotency-Key: dinner-$CHILD_ID-20261216-v2" \
  -d '{"startDate":"2026-12-16","days":1,"mealTypes":["DINNER"],"overwriteExistingGeneratedMeals":true}' "$plans/generate"
```

新接口：

| 方法与路径（相对 /api/v1） | 用途 |
|---|---|
| GET /children/{childId}/meal-plans/week?startDate=YYYY-MM-DD | 指定日起七天相交的计划详情 |
| GET、PUT /children/{childId}/meal-plans/settings | 查看及整体保存儿童排餐设置 |
| POST /children/{childId}/meal-plans/import-school-menu | 批量校方菜单导入或预览 |
| POST /meal-plan-meals/{id}/lock、/unlock | 餐次锁 |
| GET、PUT /recipes/{id}/classification | 查看多餐次、菜品角色和别名；拥有者可维护 |
| POST /recipes/batch-import | 有完整配方的私人菜谱列表，正文为 recipes 数组；匹配已有菜谱时返回已有条目 |

增强 POST /children/{childId}/meal-plans/generate，兼容 startDate+days。保留现有菜谱列表、详情、创建、修改，计划列表、详情、确认、再生成，以及餐次条目增改删、条目锁和 record-as-eaten。现有菜谱列表原本没有独立全文搜索服务；家庭页面按名称筛选。资源 ID 路径按现有 Agent 规则要求账号范围授权，儿童 ID 路径支持限定儿童的授权。业务账号的成员权限仍适用。

幂等键对正式生成和学校菜单导入生效。同一账号、儿童、操作、键和请求重试返回保存的响应。相同键更改请求返回 HTTP 409。预览不占用键。部分更新需新键。生成缺少必需角色时返回 success=false，整批不写；学校导入会列出跳过和待核实项。请检查响应正文。

GET /children/{childId}/recipes/catalog 提供排餐用菜谱目录。严格过敏策略要求菜谱原料完整性已经确认（ingredientsComplete=true）。同一计划可以在允许的最长 14 天范围内扩展；请求横跨多个已存在的计划会被拒绝。
