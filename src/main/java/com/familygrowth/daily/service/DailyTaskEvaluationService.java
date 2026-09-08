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
import java.util.Set;
@Service @RequiredArgsConstructor
public class DailyTaskEvaluationService {
 private final ChildDailyTaskMapper tasks;private final ChildTimeService time;
 @Transactional public void evaluate(ChildDailyRecord record){
  if(record==null)return;
  for(var task:tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,record.getChildId()).eq(ChildDailyTask::getTaskDate,record.getRecordDate()).last("FOR UPDATE"))){
   if(task.getTaskStatus()==DailyTaskStatus.SKIPPED||task.getTaskStatus()==DailyTaskStatus.CANCELLED||"MANUAL".equals(task.getCompletionMode()))continue;
   BigDecimal actual=value(task.getTaskType(),record);if(actual==null)continue;
   BigDecimal target=task.getTargetValue()==null?BigDecimal.ONE:task.getTargetValue();
   boolean complete=actual.compareTo(target)>=0;
   if(actual.compareTo(task.getCompletedValue()==null?BigDecimal.valueOf(-1):task.getCompletedValue())==0
      && task.getTaskStatus()==(complete?DailyTaskStatus.COMPLETED:DailyTaskStatus.IN_PROGRESS))continue;
   var update=new LambdaUpdateWrapper<ChildDailyTask>().eq(ChildDailyTask::getId,task.getId()).in(ChildDailyTask::getTaskStatus,Set.of(DailyTaskStatus.PENDING,DailyTaskStatus.IN_PROGRESS,DailyTaskStatus.COMPLETED))
    .and(w->w.isNull(ChildDailyTask::getCompletionMode).or().ne(ChildDailyTask::getCompletionMode,"MANUAL"))
    .set(ChildDailyTask::getCompletedValue,actual).set(ChildDailyTask::getTaskStatus,complete?DailyTaskStatus.COMPLETED:DailyTaskStatus.IN_PROGRESS).set(ChildDailyTask::getCompletionMode,"AUTO")
    .set(ChildDailyTask::getCompletedAt,complete?time.now(record.getChildId()):null).set(ChildDailyTask::getCompletedBy,complete?SecurityUtils.currentUserIdOrNull():null);
   update.set(ChildDailyTask::getUpdatedAt,java.time.LocalDateTime.now()).set(ChildDailyTask::getUpdatedBy,SecurityUtils.currentUserIdOrNull()==null?0L:SecurityUtils.currentUserIdOrNull());
   tasks.update(null,update);
  }
 }
 BigDecimal value(DailyTaskType type,ChildDailyRecord r){
  Number n=switch(type){
   case MILK->r.getMilkMl();case WATER->r.getWaterMl();case EGG->r.getEggCount();
   case SLEEP->r.getSleepMinutes();case EXERCISE->r.getExerciseMinutes();case OUTDOOR->r.getOutdoorMinutes();
   case FRUIT->qualitative(r.getFruitStatus());case VEGETABLE->qualitative(r.getVegetableStatus());
   default->null;
  };return n==null?null:new BigDecimal(n.toString());
 }
 private Integer qualitative(MealStatus s){return s==null||s==MealStatus.NOT_RECORDED?null:done(s)?1:0;}
 private boolean done(MealStatus s){return s==MealStatus.NORMAL||s==MealStatus.SMALL||s==MealStatus.LARGE;}
}
