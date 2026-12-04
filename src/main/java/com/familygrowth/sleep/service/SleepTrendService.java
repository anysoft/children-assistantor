package com.familygrowth.sleep.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.mapper.SleepDailyMapper;
import com.familygrowth.sleep.reference.SleepReferenceProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;

@Service @RequiredArgsConstructor
public class SleepTrendService {
 private final SleepDailyMapper days;private final ChildPermissionService permissions;private final ChildTimeService time;
 private final SleepTargetService targets;private final SleepRegularityAnalyzer regularity;
 public record Metric(Double average,int sampleDays) {}
 public record Point(LocalDate date,SleepDaily summary,SleepReferenceProvider.Reference reference,SleepTarget target,boolean valid) {}
 public record Trend(LocalDate from,LocalDate to,List<Point> points,int validDays,
  Metric averageTotalSleepMinutes,Metric averageNightSleepMinutes,Metric averageNapMinutes,
  Metric averageSleepLatency,Metric averageAwakeningCount,Metric averageSleepEfficiency,
  SleepRegularityAnalyzer.Timing bedtime,SleepRegularityAnalyzer.Timing sleepOnset,SleepRegularityAnalyzer.Timing wakeTime,
  SleepRegularityAnalyzer.Timing weekdayBedtime,SleepRegularityAnalyzer.Timing weekendBedtime,
  SleepRegularityAnalyzer.Timing weekdayWakeTime,SleepRegularityAnalyzer.Timing weekendWakeTime,
  Double socialJetlagMinutes,int targetAchievedDays,int targetSampleDays,int lateDays,int lateSampleDays,int lowDays,int referenceSampleDays) {}
 public Trend trend(long child,LocalDate from,LocalDate to,String period){
  permissions.require(child,ChildAction.VIEW_SLEEP);return analyze(child,from,to,period);
 }
 public Trend analyze(long child,LocalDate from,LocalDate to,String period){
  int length=switch(period==null?"7d":period){case "7d"->7;case "30d"->30;case "90d"->90;default->throw new BusinessException("period 仅支持 7d、30d、90d");};
  if(to==null)to=time.today(child).minusDays(1);if(from==null)from=to.minusDays(length-1L);
  if(from.isAfter(to)||ChronoUnit.DAYS.between(from,to)>365||to.isAfter(time.today(child)))throw new BusinessException("趋势日期范围无效，最多366天且不含未来日期");
  var rows=days.selectList(new LambdaQueryWrapper<SleepDaily>().eq(SleepDaily::getChildId,child).between(SleepDaily::getSummaryDate,from,to));
  Map<LocalDate,SleepDaily> indexed=new HashMap<>();rows.forEach(d->indexed.put(d.getSummaryDate(),d));
  var points=new ArrayList<Point>();
  int achieved=0,targetSamples=0,late=0,lateSamples=0,low=0,referenceSamples=0;
  for(LocalDate date=from;!date.isAfter(to);date=date.plusDays(1)){
   var d=indexed.get(date);if(d!=null&&"EMPTY".equals(d.getCalculationStatus()))d=null;
   var ref=targets.referenceInternal(child,date,"AASM");var target=targets.effective(child,date);
   boolean valid=d!=null&&"RECORDED".equals(d.getCalculationStatus());points.add(new Point(date,d,ref,target,valid));
   if(!valid)continue;
   if(ref.supported()){referenceSamples++;if(d.getTotalSleepMinutes()<ref.range().getMinRecommendedMinutes())low++;}
   if(target!=null&&target.getTargetSleepMinutes()!=null){targetSamples++;if(d.getTotalSleepMinutes()>=target.getTargetSleepMinutes())achieved++;}
   if(target!=null&&target.getTargetSleepOnsetTime()!=null&&d.getSleepOnsetTime()!=null){lateSamples++;if(regularity.difference(d.getSleepOnsetTime(),target.getTargetSleepOnsetTime())>0)late++;}
  }
  var valid=points.stream().filter(Point::valid).map(Point::summary).toList();
  var observed=points.stream().map(Point::summary).filter(Objects::nonNull).toList();
  var weekday=valid.stream().filter(d->d.getSummaryDate().getDayOfWeek().getValue()<6).toList();
  var weekend=valid.stream().filter(d->d.getSummaryDate().getDayOfWeek().getValue()>=6).toList();
  var weekdayMid=midpoint(weekday);var weekendMid=midpoint(weekend);
  return new Trend(from,to,points,valid.size(),metric(valid,SleepDaily::getTotalSleepMinutes),metric(valid,SleepDaily::getNightSleepMinutes),
   metric(observed,SleepDaily::getNapMinutes),metric(observed,SleepDaily::getSleepLatencyMinutes),metric(valid,SleepDaily::getAwakeningCount),metric(observed,SleepDaily::getSleepEfficiencyPercent),
   timing(valid,SleepDaily::getBedTime),timing(valid,SleepDaily::getSleepOnsetTime),timing(valid,SleepDaily::getWakeUpTime),
   timing(weekday,SleepDaily::getBedTime),timing(weekend,SleepDaily::getBedTime),timing(weekday,SleepDaily::getWakeUpTime),timing(weekend,SleepDaily::getWakeUpTime),
   weekdayMid==null||weekendMid==null?null:(double)regularity.difference(weekendMid,weekdayMid),achieved,targetSamples,late,lateSamples,low,referenceSamples);
 }
 private Metric metric(List<SleepDaily> rows,Function<SleepDaily,? extends Number> fn){
  var values=rows.stream().map(fn).filter(Objects::nonNull).toList();
  return new Metric(values.isEmpty()?null:values.stream().mapToDouble(Number::doubleValue).average().orElseThrow(),values.size());
 }
 private SleepRegularityAnalyzer.Timing timing(List<SleepDaily> rows,Function<SleepDaily,LocalTime> fn){return regularity.analyze(rows.stream().map(fn).toList());}
 private LocalTime midpoint(List<SleepDaily> rows){
  var times=rows.stream().filter(d->d.getSleepOnsetTime()!=null&&d.getWakeUpTime()!=null).map(d->{
   int start=d.getSleepOnsetTime().toSecondOfDay(),end=d.getWakeUpTime().toSecondOfDay();return LocalTime.ofSecondOfDay((start+(end-start+86400)%86400/2)%86400);
  }).toList();return regularity.analyze(times).average();
 }
}
