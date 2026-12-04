package com.familygrowth.system.apikey.agent;

import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.AlertEventStatus;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.children.entity.Child;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.course.entity.Course;
import com.familygrowth.course.service.CourseService;
import com.familygrowth.course.service.ScheduleService;
import com.familygrowth.course.vo.ScheduleView;
import com.familygrowth.daily.dto.DailyRecordPatchRequest;
import com.familygrowth.daily.dto.DailyTaskStatusRequest;
import com.familygrowth.daily.entity.ChildDailyRecord;
import com.familygrowth.daily.entity.ChildDailyTask;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.daily.service.DailyRecordService;
import com.familygrowth.daily.service.DailyTaskService;
import com.familygrowth.growth.dto.GrowthRecordRequest;
import com.familygrowth.growth.entity.GrowthRecord;
import com.familygrowth.growth.service.GrowthRecordService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildMemberService;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.vo.MyChildView;
import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Explicit Agent surface. New application endpoints do not automatically become key-accessible. */
@Tag(name = "Agent API")
@SecurityRequirement(name = "AgentApiKey")
@RestController
@RequestMapping("/api/v1/agent")
@RequiredArgsConstructor
public class AgentController {
    private final ChildService children;
    private final ChildMemberService members;
    private final ChildPermissionService permissions;
    private final DailyRecordService records;
    private final DailyTaskService tasks;
    private final ChildTimeService time;
    private final GrowthRecordService growth;
    private final AlertService alerts;
    private final CourseService courses;
    private final ScheduleService schedules;

    public record AgentIdentity(Long apiKeyId, String name, Set<String> scopes, Set<Long> childIds, boolean accountWide) {}

    @Operation(summary = "查询当前 API Key 的授权范围")
    @GetMapping("/me")
    public ApiResponse<AgentIdentity> me() {
        ApiKeyContext key = SecurityUtils.currentApiKey();
        Set<Long> available = members.myChildren().stream()
                .map(MyChildView::childId).filter(key::includesChild).collect(Collectors.toSet());
        return ApiResponse.success(new AgentIdentity(key.id(), key.name(), key.scopes(), Set.copyOf(available), key.accountWide()));
    }

    @Operation(summary = "查询 API Key 可读取的儿童")
    @GetMapping("/children")
    public ApiResponse<List<MyChildView>> children() {
        ApiKeyContext key = SecurityUtils.currentApiKey();
        key.requireScope("CHILD_READ");
        return ApiResponse.success(members.myChildren().stream()
                .filter(child -> key.includesChild(child.childId()))
                .filter(child -> permissions.can(child.memberRole(), ChildAction.VIEW_PROFILE)).toList());
    }

    @Operation(summary = "读取授权儿童档案")
    @GetMapping("/children/{childId}")
    public ApiResponse<Child> child(@PathVariable long childId) {
        require("CHILD_READ", childId);
        return ApiResponse.success(children.getAuthorized(childId));
    }

    @Operation(summary = "分页读取每日记录")
    @GetMapping("/children/{childId}/daily-records")
    public ApiResponse<PageResponse<ChildDailyRecord>> dailyRecords(@PathVariable long childId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        require("DAILY_READ", childId);
        validatePage(page, size);
        return ApiResponse.success(records.list(childId, from, to, page, size));
    }

    @Operation(summary = "读取儿童当地今天的每日记录")
    @GetMapping("/children/{childId}/daily-records/today")
    public ApiResponse<ChildDailyRecord> dailyToday(@PathVariable long childId) {
        require("DAILY_READ", childId);
        return ApiResponse.success(records.today(childId));
    }

    @Operation(summary = "按日期读取每日记录")
    @GetMapping("/children/{childId}/daily-records/{date}")
    public ApiResponse<ChildDailyRecord> dailyRecord(@PathVariable long childId, @PathVariable LocalDate date) {
        require("DAILY_READ", childId);
        return ApiResponse.success(records.get(childId, date));
    }

    @Operation(summary = "按日期保存每日记录")
    @PutMapping("/children/{childId}/daily-records/{date}")
    public ApiResponse<ChildDailyRecord> putDailyRecord(@PathVariable long childId, @PathVariable LocalDate date,
            @Valid @RequestBody DailyRecordPatchRequest request) {
        require("DAILY_WRITE", childId);
        return ApiResponse.success(records.upsert(childId, date, request, false));
    }

    @Operation(summary = "按日期更新每日记录字段")
    @PatchMapping("/children/{childId}/daily-records/{date}")
    public ApiResponse<ChildDailyRecord> patchDailyRecord(@PathVariable long childId, @PathVariable LocalDate date,
            @Valid @RequestBody DailyRecordPatchRequest request) {
        require("DAILY_WRITE", childId);
        return ApiResponse.success(records.upsert(childId, date, request, true));
    }

    @Operation(summary = "分页读取成长测量记录")
    @GetMapping("/children/{childId}/growth-records")
    public ApiResponse<PageResponse<GrowthRecord>> growthRecords(@PathVariable long childId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        require("GROWTH_READ", childId);
        validatePage(page, size);
        return ApiResponse.success(growth.list(childId, from, to, page, size));
    }

    @Operation(summary = "新增成长测量记录")
    @PostMapping("/children/{childId}/growth-records")
    public ApiResponse<GrowthRecord> createGrowthRecord(@PathVariable long childId,
            @Valid @RequestBody GrowthRecordRequest request) {
        require("GROWTH_WRITE", childId);
        return ApiResponse.success(growth.create(childId, request));
    }

    @Operation(summary = "读取指定日期的已有每日任务，默认儿童当地今天")
    @GetMapping("/children/{childId}/daily-tasks")
    public ApiResponse<List<ChildDailyTask>> dailyTasks(@PathVariable long childId,
            @RequestParam(required = false) LocalDate date) {
        require("TASK_READ", childId);
        return ApiResponse.success(tasks.list(childId, date == null ? time.today(childId) : date));
    }

    @Operation(summary = "更新每日任务状态")
    @PatchMapping("/children/{childId}/daily-tasks/{taskId}")
    public ApiResponse<ChildDailyTask> taskStatus(@PathVariable long childId, @PathVariable long taskId,
            @Valid @RequestBody DailyTaskStatusRequest request) {
        require("TASK_WRITE", childId);
        // The service verifies taskId belongs to childId before changing it.
        return ApiResponse.success(tasks.status(childId, taskId, request));
    }

    @Operation(summary = "分页读取儿童告警")
    @GetMapping("/children/{childId}/alerts")
    public ApiResponse<PageResponse<AlertEvent>> alerts(@PathVariable long childId,
            @RequestParam(required = false) AlertEventStatus status,
            @RequestParam(defaultValue = "1") long page, @RequestParam(defaultValue = "20") long size) {
        require("ALERT_READ", childId);
        validatePage(page, size);
        return ApiResponse.success(alerts.listChild(childId, status, page, size));
    }

    @Operation(summary = "确认儿童告警")
    @PostMapping("/children/{childId}/alerts/{alertId}/ack")
    public ApiResponse<AlertEvent> acknowledge(@PathVariable long childId, @PathVariable long alertId) {
        require("ALERT_WRITE", childId);
        if (!Long.valueOf(childId).equals(alerts.get(alertId).getChildId())) {
            throw new ResourceNotFoundException("告警", alertId);
        }
        return ApiResponse.success(alerts.acknowledge(alertId));
    }

    @Operation(summary = "读取课程")
    @GetMapping("/children/{childId}/courses")
    public ApiResponse<List<Course>> courses(@PathVariable long childId) {
        require("COURSE_READ", childId);
        return ApiResponse.success(courses.list(childId));
    }

    @Operation(summary = "读取课表")
    @GetMapping("/children/{childId}/course-schedules")
    public ApiResponse<List<ScheduleView>> schedules(@PathVariable long childId,
            @RequestParam(required = false) LocalDate date, @RequestParam(required = false) Integer dayOfWeek) {
        require("COURSE_READ", childId);
        return ApiResponse.success(schedules.list(childId, date, dayOfWeek));
    }

    @Operation(summary = "读取今日课表")
    @GetMapping("/children/{childId}/course-schedules/today")
    public ApiResponse<List<ScheduleView>> todaySchedule(@PathVariable long childId) {
        require("COURSE_READ", childId);
        return ApiResponse.success(schedules.list(childId, time.today(childId), null));
    }

    @Operation(summary = "读取指定周课表")
    @GetMapping("/children/{childId}/course-schedules/week")
    public ApiResponse<List<ScheduleView>> weekSchedule(@PathVariable long childId,
            @RequestParam(required = false) LocalDate weekOf) {
        require("COURSE_READ", childId);
        return ApiResponse.success(schedules.week(childId, weekOf == null ? time.today(childId) : weekOf));
    }

    private void require(String scope, long childId) {
        ApiKeyContext key = SecurityUtils.currentApiKey();
        key.requireScope(scope);
        key.requireChild(childId);
    }

    private void validatePage(long page, long size) {
        if (page < 1 || size < 1 || size > 100) throw new BusinessException("分页参数无效");
    }
}
