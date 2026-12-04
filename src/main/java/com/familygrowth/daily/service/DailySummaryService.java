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
  var member=permissions.require(childId,ChildAction.VIEW_DAILY);boolean preventive=member!=null&&permissions.can(member.getMemberRole(),ChildAction.VIEW_VACCINE);if(date==null||date.isAfter(time.today(childId)))throw new BusinessException("记录日期无效");var r=find(childId,date);var all=tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId).eq(ChildDailyTask::getTaskDate,date).and(!preventive,q->q.isNull(ChildDailyTask::getSourceType).or().notIn(ChildDailyTask::getSourceType,java.util.List.of("PREVENTIVE","DEVELOPMENT"))));
  long pending=all.stream().filter(t->t.getTaskStatus()==DailyTaskStatus.PENDING||t.getTaskStatus()==DailyTaskStatus.IN_PROGRESS).count();
  long completed=all.stream().filter(t->t.getTaskStatus()==DailyTaskStatus.COMPLETED).count();
  long alertCount=alerts.selectCount(new LambdaQueryWrapper<AlertEvent>().eq(AlertEvent::getChildId,childId).eq(AlertEvent::getEventStatus,AlertEventStatus.TRIGGERED).notIn(!preventive,AlertEvent::getSourceType,java.util.List.of(com.familygrowth.alert.enums.SourceType.PREVENTIVE,com.familygrowth.alert.enums.SourceType.DEVELOPMENT)));
  if(r==null)r=new ChildDailyRecord();
  var meals=Map.of("breakfast",meal(r.getBreakfastStatus()),"lunch",meal(r.getLunchStatus()),"dinner",meal(r.getDinnerStatus()));
  int fields=(int)meals.values().stream().filter(m->m!=MealStatus.NOT_RECORDED).count();
  for(Integer v:Arrays.asList(r.getMilkMl(),r.getWaterMl(),r.getSleepMinutes(),r.getExerciseMinutes(),r.getOutdoorMinutes()))if(v!=null)fields++;
  return new DailySummaryView(date,meals,r.getMilkMl(),r.getWaterMl(),done(r.getFruitStatus()),done(r.getVegetableStatus()),r.getSleepMinutes(),r.getExerciseMinutes(),r.getOutdoorMinutes(),r.getScreenMinutes(),r.getAppetiteLevel(),r.getEnergyLevel(),pending,alertCount,r.getEggCount(),meal(r.getFruitStatus()),meal(r.getVegetableStatus()),r.getMoodLevel(),completed,all.size(),pending,alertCount,fields,8);
 }
 public WeeklySummaryView week(long childId){
  var member=permissions.require(childId,ChildAction.VIEW_DAILY);boolean preventive=member!=null&&permissions.can(member.getMemberRole(),ChildAction.VIEW_VACCINE);var to=time.today(childId);var from=to.minusDays(6);
  var rows=records.selectList(new LambdaQueryWrapper<ChildDailyRecord>().eq(ChildDailyRecord::getChildId,childId).between(ChildDailyRecord::getRecordDate,from,to));
  var taskRows=tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId).between(ChildDailyTask::getTaskDate,from,to).and(!preventive,q->q.isNull(ChildDailyTask::getSourceType).or().notIn(ChildDailyTask::getSourceType,java.util.List.of("PREVENTIVE","DEVELOPMENT"))));
  long total=taskRows.stream().filter(t->t.getTaskStatus()!=DailyTaskStatus.CANCELLED).count();
  long completed=taskRows.stream().filter(t->t.getTaskStatus()==DailyTaskStatus.COMPLETED).count();
  return new WeeklySummaryView(from,to,rows.size(),avg(rows,ChildDailyRecord::getMilkMl),avg(rows,ChildDailyRecord::getWaterMl),avg(rows,this::legacyNight),avg(rows,ChildDailyRecord::getExerciseMinutes),avg(rows,ChildDailyRecord::getOutdoorMinutes),avg(rows,ChildDailyRecord::getScreenMinutes),rows.stream().filter(r->done(r.getBreakfastStatus())).count()/7.0,rows.stream().filter(r->done(r.getFruitStatus())).count(),rows.stream().filter(r->done(r.getVegetableStatus())).count(),rows.stream().filter(r->r.getStoolStatus()!=null&&!Set.of(StoolStatus.NOT_RECORDED,StoolStatus.NORMAL).contains(r.getStoolStatus())).count(),rows.stream().filter(r->Boolean.TRUE.equals(r.getHasSymptom())).count(),samples(rows,ChildDailyRecord::getMilkMl),samples(rows,ChildDailyRecord::getWaterMl),samples(rows,this::legacyNight),samples(rows,ChildDailyRecord::getExerciseMinutes),samples(rows,ChildDailyRecord::getOutdoorMinutes),samples(rows,ChildDailyRecord::getScreenMinutes),rows.stream().filter(r->meal(r.getBreakfastStatus())!=MealStatus.NOT_RECORDED).count(),rows.stream().filter(r->Boolean.TRUE.equals(r.getHasFever())).count(),total==0?null:(double)completed/total);
 }
 @Transactional public void updateMilkSummary(long childId,LocalDate date,int value,SummarySource source){range(value,5000);updateCalculated(childId,date,r->{r.setMilkMl(value);r.setMilkSourceType(source);});}
 @Transactional public void updateSleepSummary(long childId,LocalDate date,int value,SummarySource source){range(value,1440);updateCalculated(childId,date,r->{r.setSleepMinutes(value);r.setSleepSourceType(source);});}
 @Transactional public void updateSleepSummary(long childId,LocalDate date,int total,int nap){range(total,2880);range(nap,1440);updateCalculated(childId,date,r->{r.setSleepMinutes(total);r.setNapMinutes(nap);r.setSleepMinutesBasis("TOTAL");r.setSleepSourceType(SummarySource.SLEEP);});}
 @Transactional public void updateExerciseSummary(long childId,LocalDate date,int value,SummarySource source){range(value,1440);updateCalculated(childId,date,r->{r.setExerciseMinutes(value);r.setExerciseSourceType(source);});}
 private void range(int v,int max){if(v<0||v>max)throw new BusinessException("摘要值超出范围");}
 /** Only this entry point owns Activity -> Daily synchronization; never overwrite unrelated fields. */
 @Transactional public void updateActivitySummary(long childId,LocalDate date,Integer exercise,Integer outdoor,Integer screen){
  if(date==null)throw new BusinessException("摘要日期不能为空");
  for(Integer value:Arrays.asList(exercise,outdoor,screen))if(value!=null&&value<0)throw new BusinessException("摘要值不能为负数");
  records.lockChild(childId);
  long actor=com.familygrowth.system.security.SecurityUtils.currentUserIdOrNull()==null?0L:com.familygrowth.system.security.SecurityUtils.currentUserIdOrNull();
  records.ensureRow(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(),childId,date,actor);
  var existing=records.lockExisting(childId,date);
  var update=new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ChildDailyRecord>().eq(ChildDailyRecord::getId,existing.getId());
  boolean changed=false;
  if(exercise!=null||existing.getExerciseSourceType()==SummarySource.ACTIVITY){update.set(ChildDailyRecord::getExerciseMinutes,exercise).set(ChildDailyRecord::getExerciseSourceType,SummarySource.ACTIVITY);existing.setExerciseMinutes(exercise);existing.setExerciseSourceType(SummarySource.ACTIVITY);changed=true;}
  if(outdoor!=null||existing.getOutdoorSourceType()==SummarySource.ACTIVITY){update.set(ChildDailyRecord::getOutdoorMinutes,outdoor).set(ChildDailyRecord::getOutdoorSourceType,SummarySource.ACTIVITY);existing.setOutdoorMinutes(outdoor);existing.setOutdoorSourceType(SummarySource.ACTIVITY);changed=true;}
  if(screen!=null||existing.getScreenSourceType()==SummarySource.ACTIVITY){update.set(ChildDailyRecord::getScreenMinutes,screen).set(ChildDailyRecord::getScreenSourceType,SummarySource.ACTIVITY);existing.setScreenMinutes(screen);existing.setScreenSourceType(SummarySource.ACTIVITY);changed=true;}
  if(changed){update.set(ChildDailyRecord::getUpdatedBy,actor).set(ChildDailyRecord::getUpdatedAt,java.time.LocalDateTime.now());records.update(null,update);evaluation.evaluate(existing);}
 }

 public record HealthValues(Boolean hasSymptom,Boolean hasFever,java.math.BigDecimal temperature,
                            StoolStatus stoolStatus,Integer stoolCount,DailyLevel appetite,DailyLevel energy,DailyLevel mood) {}
 /** Health owns only observed dimensions; deleting the last professional observation clears its owned value. */
 @Transactional public void updateHealthSummary(long childId,LocalDate date,HealthValues value) {
  if(date==null||date.isAfter(time.today(childId)))throw new BusinessException("健康摘要日期无效");
  records.lockChild(childId);
  Long user=com.familygrowth.system.security.SecurityUtils.currentUserIdOrNull();long actor=user==null?0:user;
  records.ensureRow(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(),childId,date,actor);
  var existing=records.lockExisting(childId,date);
  var update=new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ChildDailyRecord>().eq(ChildDailyRecord::getId,existing.getId());
  boolean changed=false;
  if(value.hasSymptom()!=null||existing.getSymptomSourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getHasSymptom,value.hasSymptom()).set(ChildDailyRecord::getSymptomSourceType,SummarySource.HEALTH);existing.setHasSymptom(value.hasSymptom());existing.setSymptomSourceType(SummarySource.HEALTH);changed=true;}
  if(value.hasFever()!=null||existing.getFeverSourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getHasFever,value.hasFever()).set(ChildDailyRecord::getFeverSourceType,SummarySource.HEALTH);existing.setHasFever(value.hasFever());existing.setFeverSourceType(SummarySource.HEALTH);changed=true;}
  if(value.temperature()!=null||existing.getTemperatureSourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getTemperatureCelsius,value.temperature()).set(ChildDailyRecord::getTemperatureSourceType,SummarySource.HEALTH);existing.setTemperatureCelsius(value.temperature());existing.setTemperatureSourceType(SummarySource.HEALTH);changed=true;}
  if(value.appetite()!=null||existing.getAppetiteSourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getAppetiteLevel,value.appetite()).set(ChildDailyRecord::getAppetiteSourceType,SummarySource.HEALTH);existing.setAppetiteLevel(value.appetite());existing.setAppetiteSourceType(SummarySource.HEALTH);changed=true;}
  if(value.energy()!=null||existing.getEnergySourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getEnergyLevel,value.energy()).set(ChildDailyRecord::getEnergySourceType,SummarySource.HEALTH);existing.setEnergyLevel(value.energy());existing.setEnergySourceType(SummarySource.HEALTH);changed=true;}
  if(value.mood()!=null||existing.getMoodSourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getMoodLevel,value.mood()).set(ChildDailyRecord::getMoodSourceType,SummarySource.HEALTH);existing.setMoodLevel(value.mood());existing.setMoodSourceType(SummarySource.HEALTH);changed=true;}
  if(value.stoolStatus()!=null||value.stoolCount()!=null||existing.getStoolSourceType()==SummarySource.HEALTH){update.set(ChildDailyRecord::getStoolStatus,value.stoolStatus()).set(ChildDailyRecord::getStoolCount,value.stoolCount()).set(ChildDailyRecord::getStoolSourceType,SummarySource.HEALTH);existing.setStoolStatus(value.stoolStatus());existing.setStoolCount(value.stoolCount());existing.setStoolSourceType(SummarySource.HEALTH);changed=true;}
  if(changed){update.set(ChildDailyRecord::getUpdatedBy,actor).set(ChildDailyRecord::getUpdatedAt,java.time.LocalDateTime.now());records.update(null,update);evaluation.evaluate(existing);}
 }
 private void updateCalculated(long childId,LocalDate date,java.util.function.Consumer<ChildDailyRecord> updater){
  if(date.isAfter(time.today(childId)))throw new BusinessException("不能写入未来摘要");
  records.lockChild(childId);
  Long actor=com.familygrowth.system.security.SecurityUtils.currentUserIdOrNull();
  records.ensureRow(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId(),childId,date,actor==null?0L:actor);
  // Callers such as Nutrition already have a REPEATABLE READ transaction and
  // may have established its snapshot before waiting for the child lock.
  var existing=records.lockExisting(childId,date);
  var delta=new ChildDailyRecord();delta.setId(existing.getId());updater.accept(delta);
  records.updateById(delta);updater.accept(existing);evaluation.evaluate(existing);
 }
 private ChildDailyRecord find(long childId,LocalDate date){return records.selectOne(new LambdaQueryWrapper<ChildDailyRecord>().eq(ChildDailyRecord::getChildId,childId).eq(ChildDailyRecord::getRecordDate,date).last("LIMIT 1"));}
 private long samples(List<ChildDailyRecord> rows,Function<ChildDailyRecord,Integer> fn){return rows.stream().map(fn).filter(Objects::nonNull).count();}
 private Integer legacyNight(ChildDailyRecord row){return "TOTAL".equals(row.getSleepMinutesBasis())?null:row.getSleepMinutes();}
 private Double avg(List<ChildDailyRecord> rows,Function<ChildDailyRecord,Integer> fn){var result=rows.stream().map(fn).filter(Objects::nonNull).mapToInt(Integer::intValue).average();return result.isPresent()?result.getAsDouble():null;}
 private MealStatus meal(MealStatus s){return s==null?MealStatus.NOT_RECORDED:s;}
 private boolean done(MealStatus s){return s!=null&&s!=MealStatus.NOT_RECORDED&&s!=MealStatus.SKIPPED;}
}
