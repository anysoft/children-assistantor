package com.familygrowth.daily.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.daily.entity.ChildDailyTaskTemplate;
import com.familygrowth.daily.mapper.ChildDailyTaskTemplateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Slf4j @Component @RequiredArgsConstructor
public class DailyTaskScheduler {
 private final ChildDailyTaskTemplateMapper templates;private final DailyTaskService tasks;private final ChildTimeService time;
 @Scheduled(cron="${children-assistantor.daily.task-cron:0 5 * * * *}") public void generate(){
  long cursor=0;
  while(true){
   var batch=templates.selectList(new LambdaQueryWrapper<ChildDailyTaskTemplate>().eq(ChildDailyTaskTemplate::getEnabled,true).eq(ChildDailyTaskTemplate::getStatus,"ACTIVE").gt(ChildDailyTaskTemplate::getId,cursor).orderByAsc(ChildDailyTaskTemplate::getId).last("LIMIT 200"));
   if(batch.isEmpty())return;
   for(Long childId:batch.stream().map(ChildDailyTaskTemplate::getChildId).distinct().toList()){
    try{tasks.generate(childId,time.today(childId));}catch(Exception ex){log.error("Daily task generation failed childId={}",childId,ex);}
   }
   cursor=batch.getLast().getId();
  }
 }
}
