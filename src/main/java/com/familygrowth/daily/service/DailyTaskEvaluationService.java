package com.familygrowth.daily.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.ChildDailyTaskMapper;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DailyTaskEvaluationService {
    private final ChildDailyTaskMapper tasks;
    private final ChildTimeService time;
    private static final Set<DailyTaskType> METRICS = Set.of(DailyTaskType.MILK,DailyTaskType.WATER,DailyTaskType.EGG,
            DailyTaskType.SLEEP,DailyTaskType.EXERCISE,DailyTaskType.OUTDOOR,DailyTaskType.SCREEN,DailyTaskType.FRUIT,DailyTaskType.VEGETABLE);

    @Transactional public void evaluate(ChildDailyRecord record) {
        if (record==null) return;
        for (var task:tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,record.getChildId())
                .eq(ChildDailyTask::getTaskDate,record.getRecordDate()).last("FOR UPDATE"))) {
            if (com.familygrowth.sleep.service.SleepTaskIntegrationService.SOURCE.equals(task.getSourceType())
                    || "ACTIVITY_TARGET".equals(task.getSourceType()) || !METRICS.contains(task.getTaskType())) continue;
            evaluateMetric(task,value(task.getTaskType(),record));
        }
    }

    /** Caller locks the child and task before supplying a professional metric snapshot. */
    @Transactional public void evaluateMetric(ChildDailyTask task, BigDecimal actual) {
        if (task.getTaskStatus()==DailyTaskStatus.SKIPPED || task.getTaskStatus()==DailyTaskStatus.CANCELLED || "MANUAL".equals(task.getCompletionMode())) return;
        TaskComparisonType comparison=task.getComparisonType()==null
                ? task.getTaskType()==DailyTaskType.SCREEN?TaskComparisonType.MAX_TARGET:TaskComparisonType.MIN_TARGET : task.getComparisonType();
        boolean complete=comparison.completed(actual,task.getTargetValue());
        DailyTaskStatus next=actual==null?DailyTaskStatus.PENDING:complete?DailyTaskStatus.COMPLETED:DailyTaskStatus.IN_PROGRESS;
        boolean sameValue=actual==null?task.getCompletedValue()==null:task.getCompletedValue()!=null&&actual.compareTo(task.getCompletedValue())==0;
        if(sameValue&&task.getTaskStatus()==next) return;
        boolean previouslyComplete=task.getTaskStatus()==DailyTaskStatus.COMPLETED;
        var update=new LambdaUpdateWrapper<ChildDailyTask>().eq(ChildDailyTask::getId,task.getId())
                .in(ChildDailyTask::getTaskStatus,Set.of(DailyTaskStatus.PENDING,DailyTaskStatus.IN_PROGRESS,DailyTaskStatus.COMPLETED))
                .and(w->w.isNull(ChildDailyTask::getCompletionMode).or().ne(ChildDailyTask::getCompletionMode,"MANUAL"))
                .set(ChildDailyTask::getCompletedValue,actual).set(ChildDailyTask::getTaskStatus,next).set(ChildDailyTask::getCompletionMode,"AUTO")
                .set(ChildDailyTask::getCompletedAt,complete?(previouslyComplete?task.getCompletedAt():time.now(task.getChildId())):null)
                .set(ChildDailyTask::getCompletedBy,complete?(previouslyComplete?task.getCompletedBy():SecurityUtils.currentUserIdOrNull()):null)
                .set(ChildDailyTask::getUpdatedAt,LocalDateTime.now()).set(ChildDailyTask::getUpdatedBy,Objects.requireNonNullElse(SecurityUtils.currentUserIdOrNull(),0L));
        tasks.update(null,update);
    }

    BigDecimal value(DailyTaskType type,ChildDailyRecord r) {
        Number n=switch(type) {
            case MILK->r.getMilkMl(); case WATER->r.getWaterMl(); case EGG->r.getEggCount();
            case SLEEP->r.getSleepMinutes(); case EXERCISE->r.getExerciseMinutes(); case OUTDOOR->r.getOutdoorMinutes(); case SCREEN->r.getScreenMinutes();
            case FRUIT->qualitative(r.getFruitStatus()); case VEGETABLE->qualitative(r.getVegetableStatus());
            default->null;
        };
        return n==null?null:new BigDecimal(n.toString());
    }
    private Integer qualitative(MealStatus status) {
        if(status==null||status==MealStatus.NOT_RECORDED)return null;
        return Set.of(MealStatus.NORMAL,MealStatus.SMALL,MealStatus.LARGE).contains(status)?1:0;
    }
}
