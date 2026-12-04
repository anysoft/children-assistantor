package com.familygrowth.activity.controller;

import com.familygrowth.activity.dto.*;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.ActivityIntensity;
import com.familygrowth.activity.service.ActivitySessionService;
import com.familygrowth.activity.service.ActivitySessionService.ActivityFilter;
import com.familygrowth.common.api.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class ActivityController {
    private final ActivitySessionService service;
    private final com.familygrowth.activity.service.ActivityTrendService trends;
    private final com.familygrowth.activity.service.ActivitySettingService settings;
    private final com.familygrowth.activity.service.ActivityAlertService alerts;

    @GetMapping("/api/v1/children/{childId}/activity/settings")
    public ApiResponse<ActivitySetting> settings(@PathVariable long childId){return ApiResponse.success(settings.get(childId));}
    @PutMapping("/api/v1/children/{childId}/activity/settings")
    public ApiResponse<ActivitySetting> saveSettings(@PathVariable long childId,@Valid @RequestBody ActivitySettingRequest request){
        var saved=settings.save(childId,request);alerts.evaluate(childId);return ApiResponse.success(saved);
    }

    @GetMapping("/api/v1/children/{childId}/activity/trend")
    public ApiResponse<com.familygrowth.activity.service.ActivityTrendService.Trend> trend(@PathVariable long childId,
            @RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="7d") String period) {
        return ApiResponse.success(trends.trend(childId,from,to,period));
    }

    @GetMapping("/api/v1/children/{childId}/activity-types")
    public ApiResponse<List<ActivityTypeDefinition>> types(@PathVariable long childId) { return ApiResponse.success(service.types(childId)); }
    @GetMapping("/api/v1/children/{childId}/activity/today")
    public ApiResponse<ActivitySessionService.DayView> today(@PathVariable long childId) { return ApiResponse.success(service.day(childId,null)); }
    @GetMapping("/api/v1/children/{childId}/activity/{date}")
    public ApiResponse<ActivitySessionService.DayView> day(@PathVariable long childId,@PathVariable LocalDate date) { return ApiResponse.success(service.day(childId,date)); }

    @PostMapping({"/api/v1/children/{childId}/activities","/api/v1/children/{childId}/activities/quick"})
    public ApiResponse<ActivitySession> createActivity(@PathVariable long childId,@Valid @RequestBody ActivitySessionRequest request) { return ApiResponse.success(service.createActivity(childId,request)); }
    @PostMapping("/api/v1/children/{childId}/schedules/{scheduleId}/record-as-activity")
    public ApiResponse<ActivitySession> recordCourse(@PathVariable long childId,@PathVariable long scheduleId,@Valid @RequestBody CourseActivityRequest request) {
        return ApiResponse.success(service.recordCourse(childId,scheduleId,request));
    }
    @PutMapping("/api/v1/activities/{id}")
    public ApiResponse<ActivitySession> updateActivity(@PathVariable long id,@Valid @RequestBody ActivitySessionRequest request) { return ApiResponse.success(service.updateActivity(id,request)); }
    @DeleteMapping("/api/v1/activities/{id}")
    public ApiResponse<Void> deleteActivity(@PathVariable long id) { service.deleteActivity(id); return ApiResponse.success(); }
    @GetMapping("/api/v1/activities/{id}")
    public ApiResponse<ActivitySession> activity(@PathVariable long id) { return ApiResponse.success(service.getActivity(id)); }

    @PostMapping({"/api/v1/children/{childId}/screen-sessions","/api/v1/children/{childId}/screen-sessions/quick"})
    public ApiResponse<ScreenSession> createScreen(@PathVariable long childId,@Valid @RequestBody ScreenSessionRequest request) { return ApiResponse.success(service.createScreen(childId,request)); }
    @PutMapping("/api/v1/screen-sessions/{id}")
    public ApiResponse<ScreenSession> updateScreen(@PathVariable long id,@Valid @RequestBody ScreenSessionRequest request) { return ApiResponse.success(service.updateScreen(id,request)); }
    @DeleteMapping("/api/v1/screen-sessions/{id}")
    public ApiResponse<Void> deleteScreen(@PathVariable long id) { service.deleteScreen(id); return ApiResponse.success(); }
    @GetMapping("/api/v1/screen-sessions/{id}")
    public ApiResponse<ScreenSession> screen(@PathVariable long id) { return ApiResponse.success(service.getScreen(id)); }

    @GetMapping("/api/v1/children/{childId}/activities")
    public ApiResponse<PageResponse<ActivitySession>> activities(@PathVariable long childId,@RequestParam(required=false) LocalDate from,
            @RequestParam(required=false) LocalDate to,@RequestParam(required=false) Long activityType,@RequestParam(required=false) ActivityIntensity intensity,
            @RequestParam(required=false) Boolean outdoor,@RequestParam(required=false) Boolean mvpa,
            @RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size) {
        return ApiResponse.success(service.activities(childId,new ActivityFilter(from,to,activityType,intensity,outdoor,mvpa),page,size));
    }
    @GetMapping("/api/v1/children/{childId}/screen-sessions")
    public ApiResponse<PageResponse<ScreenSession>> screens(@PathVariable long childId,@RequestParam(required=false) LocalDate from,
            @RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size) {
        return ApiResponse.success(service.screens(childId,from,to,page,size));
    }
    @PreAuthorize("hasAuthority('CHILD_READ')")
    @GetMapping("/api/v1/admin/activity-records")
    public ApiResponse<PageResponse<ActivitySession>> adminActivities(@RequestParam long childId,@RequestParam(required=false) LocalDate from,
            @RequestParam(required=false) LocalDate to,@RequestParam(required=false) Long activityType,@RequestParam(required=false) ActivityIntensity intensity,
            @RequestParam(required=false) Boolean outdoor,@RequestParam(required=false) Boolean mvpa,
            @RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size) {
        return ApiResponse.success(service.adminActivities(childId,new ActivityFilter(from,to,activityType,intensity,outdoor,mvpa),page,size));
    }
    @PreAuthorize("hasAuthority('CHILD_READ')")
    @GetMapping("/api/v1/admin/screen-records")
    public ApiResponse<PageResponse<ScreenSession>> adminScreens(@RequestParam long childId,@RequestParam(required=false) LocalDate from,
            @RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size) {
        return ApiResponse.success(service.adminScreens(childId,from,to,page,size));
    }
}
