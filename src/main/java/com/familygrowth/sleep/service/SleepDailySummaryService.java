package com.familygrowth.sleep.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.enums.*;
import com.familygrowth.sleep.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class SleepDailySummaryService {
 private final SleepDailyMapper days;
 private final SleepSessionMapper sessions;
 private final ChildDailyRecordMapper locks;
 private final DailySummaryService daily;
 private final ChildTimeService time;
 private final SleepTaskIntegrationService sleepTasks;
 public SleepDaily find(long childId,LocalDate date) {
  return days.selectOne(new LambdaQueryWrapper<SleepDaily>().eq(SleepDaily::getChildId,childId).eq(SleepDaily::getSummaryDate,date));
 }
 @Transactional
 public SleepDaily recalculateDay(long childId,LocalDate date) {
  locks.lockChild(childId);
  var rows=sessions.selectList(new LambdaQueryWrapper<SleepSession>().eq(SleepSession::getChildId,childId).eq(SleepSession::getSleepDate,date).last("FOR UPDATE"));
  var d=days.selectOne(new LambdaQueryWrapper<SleepDaily>().eq(SleepDaily::getChildId,childId).eq(SleepDaily::getSummaryDate,date).last("FOR UPDATE"));
  if(d==null){d=new SleepDaily();d.setChildId(childId);d.setSummaryDate(date);d.setStatus("ACTIVE");}
  d.setNightSleepMinutes(minutes(rows,SleepType.NIGHT_SLEEP));d.setNapMinutes(minutes(rows,SleepType.NAP));d.setOtherSleepMinutes(minutes(rows,SleepType.OTHER));
  d.setTotalSleepMinutes(d.getNightSleepMinutes()+d.getNapMinutes()+d.getOtherSleepMinutes());
  d.setNightSessionCount(count(rows,SleepType.NIGHT_SLEEP));d.setNapSessionCount(count(rows,SleepType.NAP));d.setOtherSessionCount(count(rows,SleepType.OTHER));
  d.setAwakeningCount(rows.stream().mapToInt(SleepSession::getAwakeningCount).sum());d.setAwakeMinutes(rows.stream().mapToInt(SleepSession::getAwakeMinutes).sum());
  d.setSnoringCount((int)rows.stream().filter(s->s.getSnoring()==Observation.YES).count());
  var main=rows.stream().filter(s->s.getSleepType()==SleepType.NIGHT_SLEEP)
   .max(Comparator.comparing(SleepSession::getCalculatedSleepMinutes).thenComparing(SleepSession::getSleepOnsetAt)).orElse(null);
  d.setBedTime(main==null||main.getBedTime()==null?null:main.getBedTime().toLocalTime());
  d.setSleepOnsetTime(main==null?null:main.getSleepOnsetAt().toLocalTime());d.setWakeUpTime(main==null?null:main.getWakeUpAt().toLocalTime());
  var latencies=rows.stream().map(SleepSession::getSleepLatencyMinutes).filter(Objects::nonNull).toList();
  d.setSleepLatencyMinutes(latencies.isEmpty()?null:BigDecimal.valueOf(latencies.stream().mapToInt(Integer::intValue).sum()).divide(BigDecimal.valueOf(latencies.size()),2,RoundingMode.HALF_UP));
  var measured=rows.stream().filter(s->s.getTimeInBedMinutes()!=null&&s.getTimeInBedMinutes()>0).toList();
  d.setSleepEfficiencyPercent(measured.isEmpty()?null:BigDecimal.valueOf(measured.stream().mapToInt(SleepSession::getCalculatedSleepMinutes).sum())
   .multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(measured.stream().mapToInt(SleepSession::getTimeInBedMinutes).sum()),2,RoundingMode.HALF_UP));
  d.setCalculationStatus(rows.isEmpty()?"EMPTY":main==null?"PARTIAL":"RECORDED");d.setCalculationVersion("sleep-core-v1");d.setCalculatedAt(time.now(childId));
  if(d.getId()==null)days.insert(d);else days.updateById(d);
  daily.updateSleepSummary(childId,date,d.getTotalSleepMinutes(),d.getNapMinutes());
  sleepTasks.refresh(childId,date);
  return d;
 }
 private int minutes(List<SleepSession> rows,SleepType type){return rows.stream().filter(s->s.getSleepType()==type).mapToInt(SleepSession::getCalculatedSleepMinutes).sum();}
 private int count(List<SleepSession> rows,SleepType type){return (int)rows.stream().filter(s->s.getSleepType()==type).count();}
}
