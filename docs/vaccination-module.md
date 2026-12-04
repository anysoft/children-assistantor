# Vaccine：记录、计划与提醒

儿童接口（均校验儿童权限）：

- GET vaccine-definitions、vaccination-standards、vaccination-standards/{standardId}/entries
- GET/PUT vaccination-setting
- GET vaccination-schedule；尚未选择返回 null，不是“无需接种”
- GET/POST vaccinations

上述路径前缀为 `/api/v1/children/{childId}/`。单条记录 GET/PUT/DELETE 使用 `/api/v1/vaccinations/{id}`。

平台接口：`/api/v1/admin/vaccine-definitions` GET/POST、`vaccination-standards` GET、`vaccination-standards/import` POST JSON、`vaccination-standards/{id}/entries` GET，均要求 VACCINATION_STANDARD_MANAGE。`/api/v1/admin/vaccinations?childId=...` 要求 CHILD_READ，并记录 ADMIN_READ 审计；平台权限不授予家庭写权限。

接种日期采用 DATE，保存儿童当时的时区；修改保持原时区。不得早于出生或晚于当地今日。PUT 是完整替换可编辑字段，nullable 字段可清空，持有儿童行锁后重新读取记录。请求不能修改 childId、审计人、删除标志。

新增/修改发布唯一 VACCINATION Timeline，删除移除对应事件并立即影响下次计划计算。不为单个计划项产生 Timeline。家庭 Web 支持版本选择、提前提醒设置、历史分页、记录本剂、产品信息及授权证明附件；Admin 提供字典、计划导入与显式儿童查询。

现有 DailyReminderScheduler 定期投影 Task/Alert，来源 PREVENTIVE、稳定去重。实际接种完成待办；删除实际记录后恢复系统自动完成的任务，重开被取消的提醒，但不撤销用户已确认的告警。前序剂次缺失或日期冲突保持 UNKNOWN。

## CSV / JSON 导入

JSON 由后端校验并原子发布。Admin 可选择 UTF-8 CSV（可带 BOM），转换为可检查的 JSON 后，人工确认来源再发布；不会跳过后端验证。最多 500 条剂次、1 MB。支持引号、逗号、换行与双引号转义，vaccineId 保留十进制字符串精度，isRequired 仅接受 true/false。

CSV 必须包含以下全部列，选填项留空；每行重复相同标准元数据，不允许混合来源或版本：

```text
standardCode,standardName,countryCode,regionCode,version,sourceName,sourceUrl,effectiveFrom,effectiveTo,vaccineId,doseNumber,recommendedAgeMinDays,recommendedAgeMaxDays,recommendedIntervalDays,isRequired,notes,sortOrder
```

regionCode 留空表示国家级标准，不是自动猜测地区。先创建疫苗字典，再导入引用该字典的剂次；无临床种子数据。
