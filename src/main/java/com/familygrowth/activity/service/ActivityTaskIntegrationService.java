package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.ActivityTargetType;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.*;
import com.familygrowth.daily.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ActivityTaskIntegrationService {
    public static final String SOURCE="ACTIVITY_TARGET";
    private final ActivityTargetMapper targets;
    private final ActivityDailyMapper summaries;
    private final ChildDailyTaskMapper tasks;
    private final ChildDailySettingMapper settings;
    private final ChildDailyRecordMapper locks;
    private final ChildTimeService time;
    private final DailyTaskEvaluationService evaluation;

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void refresh(long childId,LocalDate date) {
        locks.lockChild(childId);
        var active=targets.selectList(new LambdaQueryWrapper<ActivityTarget>().eq(ActivityTarget::getChildId,childId)
                .eq(ActivityTarget::getStatus,"ACTIVE").eq(ActivityTarget::getSourceType,"PARENT_DEFINED")
                .le(ActivityTarget::getValidFrom,date).and(w->w.isNull(ActivityTarget::getValidTo).or().ge(ActivityTarget::getValidTo,date)));
        var setting=settings.selectOne(new LambdaQueryWrapper<ChildDailySetting>().eq(ChildDailySetting::getChildId,childId));
        var rows=tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId)
                .eq(ChildDailyTask::getTaskDate,date).eq(ChildDailyTask::getSourceType,SOURCE).last("FOR UPDATE"));
        if(setting==null||!Boolean.FALSE.equals(setting.getTaskAutoGenerateEnabled())) {
            for(var target:active) {
                if(rows.stream().anyMatch(t->target.getId().equals(t.getSourceId())))continue;
                var task=new ChildDailyTask();task.setChildId(childId);task.setTaskDate(date);task.setTaskType(taskType(target.getTargetType()));
                task.setTitle(label(target.getTargetType())+" "+target.getTargetValueMinutes()+" 分钟");
                task.setDescription("家庭目标快照；按专业活动/屏幕记录核对，未记录不视为零");
                task.setTargetValue(BigDecimal.valueOf(target.getTargetValueMinutes()));task.setTargetUnit("分钟");
                task.setComparisonType(target.getTargetType()==ActivityTargetType.SCREEN_MAX?TaskComparisonType.MAX_TARGET:TaskComparisonType.MIN_TARGET);
                task.setSourceType(SOURCE);task.setSourceId(target.getId());task.setDedupKey("activity-target:"+target.getId()+":"+date);
                task.setTaskStatus(DailyTaskStatus.PENDING);task.setStatus("ACTIVE");task.setSortOrder(60+target.getTargetType().ordinal());
                tasks.insert(task);rows.add(task);
            }
        }
        var day=summaries.selectOne(new LambdaQueryWrapper<ActivityDaily>().eq(ActivityDaily::getChildId,childId).eq(ActivityDaily::getSummaryDate,date));
        for(var task:rows) {
            boolean effective=active.stream().anyMatch(t->t.getId().equals(task.getSourceId()));
            if(!effective&&!date.isBefore(time.today(childId))&&!"MANUAL".equals(task.getCompletionMode())
                    &&task.getTaskStatus()!=DailyTaskStatus.SKIPPED&&task.getTaskStatus()!=DailyTaskStatus.CANCELLED) {
                task.setTaskStatus(DailyTaskStatus.CANCELLED);task.setCompletedValue(null);task.setCompletedAt(null);task.setCompletedBy(null);tasks.updateById(task);
                continue;
            }
            evaluation.evaluateMetric(task,metric(day,task.getTaskType()));
        }
        // These professional metrics have no legacy numeric column in child_daily_record.
        for(var task:tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId)
                .eq(ChildDailyTask::getTaskDate,date).in(ChildDailyTask::getTaskType,Set.of(DailyTaskType.ACTIVITY,DailyTaskType.MVPA)).last("FOR UPDATE"))) {
            if(!SOURCE.equals(task.getSourceType()))evaluation.evaluateMetric(task,metric(day,task.getTaskType()));
        }
    }

    private BigDecimal metric(ActivityDaily day,DailyTaskType type) {
        if(day==null)return null;
        Integer value=switch(type){case ACTIVITY->day.getTotalActivityMinutes();case EXERCISE->day.getExerciseMinutes();
            case MVPA->day.getMvpaMinutes();case OUTDOOR->day.getOutdoorMinutes();case SCREEN->day.getScreenMinutes();default->null;};
        return value==null?null:BigDecimal.valueOf(value);
    }
    private DailyTaskType taskType(ActivityTargetType type) {
        return switch(type){case TOTAL_ACTIVITY->DailyTaskType.ACTIVITY;case EXERCISE->DailyTaskType.EXERCISE;case MVPA->DailyTaskType.MVPA;
            case OUTDOOR->DailyTaskType.OUTDOOR;case SCREEN_MAX->DailyTaskType.SCREEN;};
    }
    private String label(ActivityTargetType type) {
        return switch(type){case TOTAL_ACTIVITY->"活动至少";case EXERCISE->"运动至少";case MVPA->"中高强度活动至少";case OUTDOOR->"户外至少";case SCREEN_MAX->"屏幕不超过";};
    }
}
