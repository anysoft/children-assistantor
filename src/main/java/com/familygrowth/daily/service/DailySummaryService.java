package com.familygrowth.daily.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.AlertEventStatus;
import com.familygrowth.alert.mapper.AlertEventMapper;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.*;
import com.familygrowth.daily.vo.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
@Service @RequiredArgsConstructor
public class DailySummaryService {
 private final ChildDailyRecordMapper records;private final ChildDailyTaskMapper tasks;private final AlertEventMapper alerts;private final ChildPermissionService permissions;private final ChildTimeService time;private final DailyTaskEvaluationService evaluation;
 public DailySummaryView today(long childId){permissions.require(childId,ChildAction.VIEW_DAILY);return at(childId,time.today(childId));}
 public DailySummaryView at(long childId,LocalDate date){
  permissions.require(childId,ChildAction.VIEW_DAILY);if(date==null||date.isAfter(time.today(childId)))throw new BusinessException("记录日期无效");var r=find(childId,date);var all=tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId).eq(ChildDailyTask::getTaskDate,date));
  long pending=all.stream().filter(t->t.getTaskStatus()==DailyTaskStatus.PENDING||t.getTaskStatus()==DailyTaskStatus.IN_PROGRESS).count();
  long completed=all.stream().filter(t->t.getTaskStatus()==DailyTaskStatus.COMPLETED).count();
  long alertCount=alerts.selectCount(new LambdaQueryWrapper<AlertEvent>().eq(AlertEvent::getChildId,childId).eq(AlertEvent::getEventStatus,AlertEventStatus.TRIGGERED));
  if(r==null)r=new ChildDailyRecord();
  var meals=Map.of("breakfast",meal(r.getBreakfastStatus()),"lunch",meal(r.getLunchStatus()),"dinner",meal(r.getDinnerStatus()));
  int fields=(int)meals.values().stream().filter(m->m!=MealStatus.NOT_RECORDED).count();
  for(Integer v:Arrays.asList(r.getMilkMl(),r.getWaterMl(),r.getSleepMinutes(),r.getExerciseMinutes(),r.getOutdoorMinutes()))if(v!=null)fields++;
  return new DailySummaryView(date,meals,r.getMilkMl(),r.getWaterMl(),done(r.getFruitStatus()),done(r.getVegetableStatus()),r.getSleepMinutes(),r.getExerciseMinutes(),r.getOutdoorMinutes(),r.getScreenMinutes(),r.getAppetiteLevel(),r.getEnergyLevel(),pending,alertCount,r.getEggCount(),meal(r.getFruitStatus()),meal(r.getVegetableStatus()),r.getMoodLevel(),completed,all.size(),pending,alertCount,fields,8);
 }
 public WeeklySummaryView week(long childId){
  permissions.require(childId,ChildAction.VIEW_DAILY);var to=time.today(childId);var from=to.minusDays(6);
  var rows=records.selectList(new LambdaQueryWrapper<ChildDailyRecord>().eq(ChildDailyRecord::getChildId,childId).between(ChildDailyRecord::getRecordDate,from,to));
  var taskRows=tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId).between(ChildDailyTask::getTaskDate,from,to));
  long total=taskRows.stream().filter(t->t.getTaskStatus()!=DailyTaskStatus.CANCELLED).count();
  long completed=taskRows.stream().filter(t->t.getTaskStatus()==DailyTaskStatus.COMPLETED).count();
  return new WeeklySummaryView(from,to,rows.size(),avg(rows,ChildDailyRecord::getMilkMl),avg(rows,ChildDailyRecord::getWaterMl),avg(rows,ChildDailyRecord::getSleepMinutes),avg(rows,ChildDailyRecord::getExerciseMinutes),avg(rows,ChildDailyRecord::getOutdoorMinutes),avg(rows,ChildDailyRecord::getScreenMinutes),rows.stream().filter(r->done(r.getBreakfastStatus())).count()/7.0,rows.stream().filter(r->done(r.getFruitStatus())).count(),rows.stream().filter(r->done(r.getVegetableStatus())).count(),rows.stream().filter(r->r.getStoolStatus()!=null&&!Set.of(StoolStatus.NOT_RECORDED,StoolStatus.NORMAL).contains(r.getStoolStatus())).count(),rows.stream().filter(r->Boolean.TRUE.equals(r.getHasSymptom())).count(),samples(rows,ChildDailyRecord::getMilkMl),samples(rows,ChildDailyRecord::getWaterMl),samples(rows,ChildDailyRecord::getSleepMinutes),samples(rows,ChildDailyRecord::getExerciseMinutes),samples(rows,ChildDailyRecord::getOutdoorMinutes),samples(rows,ChildDailyRecord::getScreenMinutes),rows.stream().filter(r->meal(r.getBreakfastStatus())!=MealStatus.NOT_RECORDED).count(),rows.stream().filter(r->Boolean.TRUE.equals(r.getHasFever())).count(),total==0?null:(double)completed/total);
 }
 @Transactional public void updateMilkSummary(long childId,LocalDate date,int value,SummarySource source){range(value,5000);updateCalculated(childId,date,r->{r.setMilkMl(value);r.setMilkSourceType(source);});}
 @Transactional public void updateSleepSummary(long childId,LocalDate date,int value,SummarySource source){range(value,1440);updateCalculated(childId,date,r->{r.setSleepMinutes(value);r.setSleepSourceType(source);});}
 @Transactional public void updateExerciseSummary(long childId,LocalDate date,int value,SummarySource source){range(value,1440);updateCalculated(childId,date,r->{r.setExerciseMinutes(value);r.setExerciseSourceType(source);});}
 private void range(int v,int max){if(v<0||v>max)throw new BusinessException("摘要值超出范围");}
 private void updateCalculated(long childId,LocalDate date,java.util.function.Consumer<ChildDailyRecord> updater){
  if(date.isAfter(time.today(childId)))throw new BusinessException("不能写入未来摘要");
  records.lockChild(childId);var existing=records.findCurrent(childId,date);var delta=new ChildDailyRecord();updater.accept(delta);
  if(existing!=null){delta.setId(existing.getId());records.updateById(delta);updater.accept(existing);evaluation.evaluate(existing);return;}
  delta.setChildId(childId);delta.setRecordDate(date);delta.setRecordStatus("DRAFT");delta.setStatus("ACTIVE");
  try{records.insert(delta);}catch(DuplicateKeyException race){existing=records.findCurrent(childId,date);var retry=new ChildDailyRecord();retry.setId(existing.getId());updater.accept(retry);records.updateById(retry);updater.accept(existing);evaluation.evaluate(existing);return;}
  evaluation.evaluate(delta);
 }
 private ChildDailyRecord find(long childId,LocalDate date){return records.selectOne(new LambdaQueryWrapper<ChildDailyRecord>().eq(ChildDailyRecord::getChildId,childId).eq(ChildDailyRecord::getRecordDate,date).last("LIMIT 1"));}
 private long samples(List<ChildDailyRecord> rows,Function<ChildDailyRecord,Integer> fn){return rows.stream().map(fn).filter(Objects::nonNull).count();}
 private Double avg(List<ChildDailyRecord> rows,Function<ChildDailyRecord,Integer> fn){var result=rows.stream().map(fn).filter(Objects::nonNull).mapToInt(Integer::intValue).average();return result.isPresent()?result.getAsDouble():null;}
 private MealStatus meal(MealStatus s){return s==null?MealStatus.NOT_RECORDED:s;}
 private boolean done(MealStatus s){return s!=null&&s!=MealStatus.NOT_RECORDED&&s!=MealStatus.SKIPPED;}
}
