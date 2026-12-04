package com.familygrowth.system.apikey;

import com.familygrowth.member.enums.ChildAction;

public enum ApiKeyScope {
    CHILD_READ("儿童档案 · 读取", "读取已授权儿童的档案", ChildAction.VIEW_PROFILE),
    DAILY_READ("每日记录 · 读取", "查询每日记录", ChildAction.VIEW_DAILY),
    DAILY_WRITE("每日记录 · 写入", "创建或更新每日生活记录", ChildAction.MANAGE_DAILY),
    GROWTH_READ("成长记录 · 读取", "查询身高、体重等成长测量", ChildAction.VIEW_GROWTH),
    GROWTH_WRITE("成长记录 · 新增", "新增成长测量，不含修改或删除历史测量", ChildAction.CREATE_GROWTH),
    TASK_READ("关爱任务 · 读取", "查询已有每日任务", ChildAction.VIEW_DAILY),
    TASK_WRITE("关爱任务 · 更新", "更新已有任务状态和完成值", ChildAction.MANAGE_DAILY),
    ALERT_READ("告警 · 读取", "查询儿童告警", ChildAction.VIEW_ALERT),
    ALERT_WRITE("告警 · 确认", "确认已查看告警", ChildAction.ACK_ALERT),
    COURSE_READ("课程与课表 · 读取", "查询课程、今日和每周课表", ChildAction.VIEW_COURSE);

    private final String label;
    private final String description;
    private final ChildAction action;

    ApiKeyScope(String label, String description, ChildAction action) {
        this.label = label;
        this.description = description;
        this.action = action;
    }

    public ChildAction action() { return action; }
    public ScopeView view(java.util.Set<String> allowedRoles) { return new ScopeView(name(), label, description, "基础关爱接口", name().endsWith("_WRITE") ? "WRITE" : "READ", false, null, null, allowedRoles); }
    public record ScopeView(String code, String label, String description, String category, String effect, boolean accountOnly,
                            String method, String path, java.util.Set<String> allowedRoles) {}
}
