package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.activity.service.ActivityCalculationService.*;
import com.familygrowth.common.service.TimeIntervalMergeService.Interval;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityDailySummaryService {
    private final ActivitySessionMapper activities;
    private final ScreenSessionMapper screens;
    private final ActivityDailyMapper daily;
    private final ChildDailyRecordMapper locks;
    private final ActivityCalculationService calculator;
    private final DailySummaryService summaries;
    private final TimelineService timeline;
    private final ActivityTaskIntegrationService tasks;

    public ActivityDaily find(long childId, LocalDate date) {
        return daily.selectOne(new LambdaQueryWrapper<ActivityDaily>().eq(ActivityDaily::getChildId, childId)
                .eq(ActivityDaily::getSummaryDate, date));
    }

    public List<ActivitySession> activities(long childId, LocalDate date) {
        return activities.selectList(new LambdaQueryWrapper<ActivitySession>().eq(ActivitySession::getChildId, childId)
                .eq(ActivitySession::getActivityDate, date).eq(ActivitySession::getStatus, "ACTIVE").orderByAsc(ActivitySession::getId));
    }

    public List<ScreenSession> screens(long childId, LocalDate date) {
        return screens.selectList(new LambdaQueryWrapper<ScreenSession>().eq(ScreenSession::getChildId, childId)
                .eq(ScreenSession::getScreenDate, date).eq(ScreenSession::getStatus, "ACTIVE").orderByAsc(ScreenSession::getId));
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ActivityDaily recalculate(long childId, LocalDate date) {
        locks.lockChild(childId);
        var activityRows = activities(childId, date);
        var screenRows = screens(childId, date);
        var result = calculator.calculate(activityRows.stream().map(s -> new Activity(timing(s.getStartUtc(),s.getEndUtc(),s.getDurationMinutes()),
                Boolean.TRUE.equals(s.getIsExercise()),Boolean.TRUE.equals(s.getIsOutdoor()),Boolean.TRUE.equals(s.getIsBoneStrengthening()),s.getIntensityLevel())).toList(),
                screenRows.stream().map(s -> new Screen(timing(s.getStartUtc(),s.getEndUtc(),s.getDurationMinutes()),
                        Boolean.TRUE.equals(s.getIsEducational()),Boolean.TRUE.equals(s.getIsBackgroundScreen()))).toList());
        var row = find(childId,date);
        boolean created = row == null;
        if (created) { row = new ActivityDaily(); row.setChildId(childId); row.setSummaryDate(date); row.setStatus("ACTIVE"); }
        row.setTotalActivityMinutes(result.totalActivityMinutes()); row.setExerciseMinutes(result.exerciseMinutes());
        row.setMvpaMinutes(result.mvpaMinutes()); row.setVigorousMinutes(result.vigorousMinutes()); row.setOutdoorMinutes(result.outdoorMinutes());
        row.setBoneStrengtheningMinutes(result.boneStrengtheningMinutes()); row.setScreenMinutes(result.screenMinutes());
        row.setEducationalScreenMinutes(result.educationalScreenMinutes()); row.setBackgroundScreenMinutes(result.backgroundScreenMinutes());
        row.setActivitySessionCount(result.activitySessionCount()); row.setScreenSessionCount(result.screenSessionCount());
        row.setActivityContainsEstimates(result.activityContainsEstimates()); row.setScreenContainsEstimates(result.screenContainsEstimates());
        row.setCalculationStatus(activityRows.isEmpty() && screenRows.isEmpty() ? "EMPTY" : "RECORDED");
        row.setCalculationVersion("ACTIVITY_V1"); row.setCalculatedAt(LocalDateTime.now());
        if (created) daily.insert(row); else daily.updateById(row);
        summaries.updateActivitySummary(childId,date,result.exerciseMinutes(),result.outdoorMinutes(),result.screenMinutes());
        tasks.refresh(childId,date);
        if ("EMPTY".equals(row.getCalculationStatus())) timeline.removeSource(childId,"ACTIVITY_DAILY",row.getId());
        else timeline.publishAt(childId,TimelineEventType.EXERCISE,"每日活动与屏幕摘要",
                "运动 " + label(result.exerciseMinutes()) + " · MVPA " + label(result.mvpaMinutes()) + " · 户外 " + label(result.outdoorMinutes()) + " · 屏幕 " + label(result.screenMinutes()),
                "ACTIVITY_DAILY",row.getId(),AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"activity-daily:"+childId+":"+date,
                SecurityUtils.currentUserIdOrNull(),date.atStartOfDay());
        return row;
    }

    private Timing timing(LocalDateTime start, LocalDateTime end, int duration) {
        return start == null ? new Timing(null,duration) : new Timing(new Interval(start.toInstant(ZoneOffset.UTC),end.toInstant(ZoneOffset.UTC)),null);
    }
    private String label(Integer minutes) { return minutes == null ? "未记录" : minutes+" 分钟"; }
}
