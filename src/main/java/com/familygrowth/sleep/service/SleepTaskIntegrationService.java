package com.familygrowth.sleep.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.daily.entity.ChildDailyTask;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.*;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.mapper.*;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service @RequiredArgsConstructor
public class SleepTaskIntegrationService {
 public static final String SOURCE="SLEEP_TARGET_ONSET";
 private final SleepTargetMapper targets;
 private final SleepDailyMapper summaries;
 private final ChildDailyTaskMapper tasks;
 private final ChildDailyRecordMapper locks;
 private final ChildTimeService time;
 private final SleepRegularityAnalyzer regularity;
 @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
 public void refresh(long child,LocalDate date){
  locks.lockChild(child);
  var target=targets.selectOne(new LambdaQueryWrapper<SleepTarget>().eq(SleepTarget::getChildId,child).eq(SleepTarget::getStatus,"ACTIVE")
   .le(SleepTarget::getValidFrom,date).and(w->w.isNull(SleepTarget::getValidTo).or().ge(SleepTarget::getValidTo,date)).last("LIMIT 1 FOR UPDATE"));
  var task=tasks.selectOne(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,child).eq(ChildDailyTask::getTaskDate,date)
   .eq(ChildDailyTask::getSourceType,SOURCE).last("LIMIT 1 FOR UPDATE"));
  if(target==null||target.getTargetSleepOnsetTime()==null){
   if(task!=null&&!"MANUAL".equals(task.getCompletionMode())){task.setTaskStatus(DailyTaskStatus.CANCELLED);task.setCompletedValue(null);task.setCompletedAt(null);task.setCompletedBy(null);tasks.updateById(task);}
   return;
  }
  boolean fresh=task==null;
  if(fresh){
   task=new ChildDailyTask();task.setChildId(child);task.setTaskDate(date);task.setTaskType(DailyTaskType.SLEEP);
   task.setSourceType(SOURCE);task.setDedupKey("sleep-onset:"+child+":"+date);task.setStatus("ACTIVE");task.setSortOrder(50);
  }
  if(!fresh&&("MANUAL".equals(task.getCompletionMode())||task.getTaskStatus()==DailyTaskStatus.SKIPPED))return;
  task.setSourceId(target.getId());task.setTitle(target.getTargetSleepOnsetTime()+" 前入睡");task.setDescription("家庭目标，根据专业睡眠记录自动核对");
  task.setTargetValue(BigDecimal.ONE);task.setTargetUnit("次");
  var day=summaries.selectOne(new LambdaQueryWrapper<SleepDaily>().eq(SleepDaily::getChildId,child).eq(SleepDaily::getSummaryDate,date).last("FOR UPDATE"));
  boolean recorded=day!=null&&"RECORDED".equals(day.getCalculationStatus())&&day.getSleepOnsetTime()!=null;
  boolean complete=recorded&&regularity.difference(day.getSleepOnsetTime(),target.getTargetSleepOnsetTime())<=0;
  boolean alreadyComplete=task.getTaskStatus()==DailyTaskStatus.COMPLETED;
  task.setCompletionMode("AUTO");task.setTaskStatus(complete?DailyTaskStatus.COMPLETED:recorded?DailyTaskStatus.IN_PROGRESS:DailyTaskStatus.PENDING);
  task.setCompletedValue(recorded?(complete?BigDecimal.ONE:BigDecimal.ZERO):null);
  if(!complete){task.setCompletedAt(null);task.setCompletedBy(null);}
  else if(!alreadyComplete){task.setCompletedAt(time.now(child));task.setCompletedBy(SecurityUtils.currentUserIdOrNull());}
  if(fresh)tasks.insert(task);else tasks.updateById(task);
 }
}
