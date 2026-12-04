package com.familygrowth.sleep.service;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.SourceType;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.daily.service.ChildTimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;
import java.time.temporal.WeekFields;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.sleep.entity.SleepDaily;
import com.familygrowth.sleep.mapper.SleepDailyMapper;
@Service @RequiredArgsConstructor
public class SleepAlertService {
 private final SleepTrendService trends;private final SleepRuleEngine engine;private final AlertService alerts;private final ChildTimeService time;
 private final SleepDailyMapper days;
 private final com.familygrowth.children.mapper.ChildMapper children;
 private final SleepTargetService targets;
 public void evaluate(long child,LocalDate changedDate){
  LocalDate end=changedDate.isBefore(time.today(child))?changedDate:time.today(child).minusDays(1);
  LocalDate limit=changedDate.plusDays(6).isBefore(time.today(child))?changedDate.plusDays(6):time.today(child).minusDays(1);
  var latest=days.selectOne(new LambdaQueryWrapper<SleepDaily>().eq(SleepDaily::getChildId,child).ge(SleepDaily::getSummaryDate,end)
   .le(SleepDaily::getSummaryDate,limit).ne(SleepDaily::getCalculationStatus,"EMPTY").orderByDesc(SleepDaily::getSummaryDate).last("LIMIT 1"));
  if(latest!=null)end=latest.getSummaryDate();
  var trend=trends.analyze(child,end.minusDays(6),end,"7d");
  String week=end.get(WeekFields.ISO.weekBasedYear())+"-W"+String.format("%02d",end.get(WeekFields.ISO.weekOfWeekBasedYear()));
  var month=trends.analyze(child,end.minusDays(29),end,"30d");
  var daily=days.selectOne(new LambdaQueryWrapper<SleepDaily>().eq(SleepDaily::getChildId,child).eq(SleepDaily::getSummaryDate,end));
  var context=new SleepRuleEngine.Context(children.selectById(child),daily,trend,month,targets.referenceInternal(child,end,"AASM"),targets.effective(child,end));
  for(var candidate:engine.evaluate(context)){
   var event=new AlertEvent();event.setChildId(child);event.setAlertType(candidate.type());event.setAlertLevel(candidate.level());
   event.setTitle(candidate.title());event.setContent(candidate.content());event.setSourceType(SourceType.CUSTOM);event.setScheduledAt(time.now(child));
   event.setDedupKey(candidate.type()+":"+child+":"+week);alerts.createAndNotify(event);
  }
 }
}
