# children-care-agent 周菜单

使用仓库 skills/children-care-agent/scripts/weekly_meals.py。五个命令和参数见同目录上一级 SKILL.md。先查询实际授权，所有选菜和营养计算在服务端完成。账号密钥保存在现有本机配置或环境变量中。

调度器按儿童时区配置。下面是支持 CRON_TZ 的外部 cron 示例，变量由部署环境注入。周一的命令应由菜单文件获取成功触发；空文件或无文件不能代表已导入。

```cron
CRON_TZ=Asia/Shanghai
0 20 * * 0 python3 /opt/children-care-agent/scripts/weekly_meals.py generate-weekly-breakfast --child "$CHILD_ID" --timezone "$CHILD_TZ"
```

```bash
python3 /opt/children-care-agent/scripts/weekly_meals.py import-school-lunch --child "$CHILD_ID" --timezone "$CHILD_TZ" --menu "$MENU_FILE" --plan-dinners
```

没有菜单时工作流返回 WAITING_FOR_SCHOOL_MENU。校方风险或匹配问题返回 REVIEW_REQUIRED。已有清晰可用的午餐上下文才自动生成晚餐。补录单日菜单使用 --changed-date 和新 --revision。手工接受午餐缺失可调用 generate-weekly-dinner --allow-missing-lunch。
