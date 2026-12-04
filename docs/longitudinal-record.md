# 长期档案

GET /api/v1/children/{childId}/longitudinal-record?from=YYYY-MM-DD&to=YYYY-MM-DD 返回既有 Timeline 重要事件，家庭页面 /app/children/{childId}/record 按年份展示和类别筛选。

白名单含生长测量、疫苗、视力、牙科/牙位、体检、就医、健康事件、发展里程碑/评估/兴趣/学校事件。只有源模块实际发布的事件才出现。普通吃饭、屏幕、日常任务不进入；PRIVATE 与 ADMIN_ONLY 排除，再按儿童领域权限过滤。

不新建另一份事实数据库，不把长期档案当病历诊断。范围最多 25 年、最多 10000 个可选事件，超限要求缩短范围，避免静默截断。
