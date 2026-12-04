package com.familygrowth.sleep.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.*;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.sleep.entity.SleepTarget;
import com.familygrowth.sleep.mapper.SleepTargetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.*;

/** Invoked by the existing Daily reminder scheduler; no separate reminder table or scheduler. */
@Service @RequiredArgsConstructor @Slf4j
public class SleepTargetReminderService {
 private final SleepTargetMapper targets;private final ChildTimeService time;private final AlertService alerts;
 private final SleepTaskIntegrationService tasks;
 public void scan(){
  long cursor=0;
  while(true){
   var batch=targets.selectList(new LambdaQueryWrapper<SleepTarget>().eq(SleepTarget::getStatus,"ACTIVE")
    .gt(SleepTarget::getId,cursor).orderByAsc(SleepTarget::getId).last("LIMIT 200"));
   if(batch.isEmpty())return;
   for(var target:batch)try{remind(target);}catch(Exception e){log.error("Sleep target reminder failed targetId={}",target.getId(),e);}
   cursor=batch.getLast().getId();
  }
 }
 public void remind(SleepTarget target){
  var now=time.zonedNow(target.getChildId());LocalDate today=now.toLocalDate();
  if(applies(target,today))tasks.refresh(target.getChildId(),today);
  if(!Boolean.TRUE.equals(target.getReminderEnabled())||target.getTargetBedTime()==null)return;
  // Tomorrow is required when the lead time crosses midnight.
  for(LocalDate date:new LocalDate[]{today,today.plusDays(1)}){
   if(!applies(target,date))continue;
   var local=date.atTime(target.getTargetBedTime());var offsets=now.getZone().getRules().getValidOffsets(local);
   if(offsets.size()!=1)continue;
   var bedtime=ZonedDateTime.ofStrict(local,offsets.getFirst(),now.getZone());
   var due=bedtime.minusMinutes(target.getRemindBeforeMinutes());
   if(now.isBefore(due)||!now.isBefore(bedtime))continue;
   var event=new AlertEvent();event.setChildId(target.getChildId());event.setSourceType(SourceType.CUSTOM);event.setSourceId(target.getId());
   event.setAlertType(AlertType.SLEEP_BEDTIME_REMINDER);event.setAlertLevel(AlertLevel.NOTICE);event.setTitle("准备睡觉");
   event.setContent("距离家庭目标上床时间 "+target.getTargetBedTime()+" 还有约 "+Math.max(1,Duration.between(now,bedtime).toMinutes())+" 分钟。");
   event.setScheduledAt(due.toLocalDateTime());event.setDedupKey("sleep-bedtime:"+target.getChildId()+":"+date);alerts.createAndNotify(event);
  }
 }
 private boolean applies(SleepTarget t,LocalDate d){return !d.isBefore(t.getValidFrom())&&(t.getValidTo()==null||!d.isAfter(t.getValidTo()));}
}
