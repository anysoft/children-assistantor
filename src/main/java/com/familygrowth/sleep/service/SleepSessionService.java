package com.familygrowth.sleep.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.sleep.dto.*;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.enums.*;
import com.familygrowth.sleep.mapper.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class SleepSessionService {
 private final SleepSessionMapper sessions;
 private final SleepAwakeningMapper awakenings;
 private final ChildDailyRecordMapper locks;
 private final ChildMapper children;
 private final ChildPermissionService permissions;
 private final ChildTimeService time;
 private final SleepCalculationService calculator;
 private final SleepOverlapValidator overlap;
 private final SleepDailySummaryService summaries;
 private final TimelineService timeline;
 private final AuditService audit;
 private final SleepAlertService sleepAlerts;

 public record Detail(SleepSession session,List<SleepAwakening> awakenings) {}
 public record DayView(LocalDate childLocalDate,String timezone,LocalDate date,SleepDaily summary,List<Detail> sessions) {}
 public Detail get(long id){var s=existing(id);permissions.require(s.getChildId(),ChildAction.VIEW_SLEEP);return detail(s);}
 public DayView day(long childId,LocalDate date){
  permissions.require(childId,ChildAction.VIEW_SLEEP);if(date==null)date=time.today(childId);
  var rows=sessions.selectList(new LambdaQueryWrapper<SleepSession>().eq(SleepSession::getChildId,childId).eq(SleepSession::getSleepDate,date).orderByAsc(SleepSession::getSleepOnsetAt));
  var summary=summaries.find(childId,date);
  if(summary!=null&&"EMPTY".equals(summary.getCalculationStatus()))summary=null;
  return new DayView(time.today(childId),time.zone(childId).getId(),date,summary,rows.stream().map(this::detail).toList());
 }
 public PageResponse<SleepSession> list(long childId,LocalDate from,LocalDate to,SleepType type,long page,long size){
  permissions.require(childId,ChildAction.VIEW_SLEEP);return query(childId,from,to,type,page,size);
 }
 public PageResponse<SleepSession> adminList(long childId,LocalDate from,LocalDate to,SleepType type,long page,long size){
  var result=query(childId,from,to,type,page,size);audit.record("ADMIN_READ","SLEEP_SESSION",null,childId,"Sleep search");return result;
 }
 private PageResponse<SleepSession> query(long childId,LocalDate from,LocalDate to,SleepType type,long page,long size){
  if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询范围或分页无效");
  return PageResponse.of(sessions.selectPage(Page.of(page,size),new LambdaQueryWrapper<SleepSession>().eq(SleepSession::getChildId,childId)
   .ge(from!=null,SleepSession::getSleepDate,from).le(to!=null,SleepSession::getSleepDate,to).eq(type!=null,SleepSession::getSleepType,type)
   .orderByDesc(SleepSession::getSleepOnsetAt).orderByDesc(SleepSession::getId)));
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail create(long childId,SleepSessionRequest request){
  permissions.require(childId,ChildAction.MANAGE_SLEEP);locks.lockChild(childId);
  var s=new SleepSession();s.setChildId(childId);s.setTimezone(time.zone(childId).getId());s.setStatus("ACTIVE");
  s.setDataSource(SleepDataSource.PARENT_REPORTED);s.setDataQuality(SleepDataQuality.USER_REPORTED);
  apply(s,request);calculate(s,List.of());overlap.validate(s);sessions.insert(s);changed(s,null,"CREATE_SLEEP");return detail(s);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail update(long id,SleepSessionRequest request){
  var s=locked(id);var oldDate=s.getSleepDate();apply(s,request);var awake=awakenings(s.getId());
  calculate(s,awake);overlap.validate(s);sessions.updateById(s);awake.forEach(awakenings::updateById);changed(s,oldDate,"UPDATE_SLEEP");return detail(s);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void delete(long id){
  var s=locked(id);awakenings.delete(new LambdaQueryWrapper<SleepAwakening>().eq(SleepAwakening::getSleepSessionId,id));sessions.deleteById(id);
  summaries.recalculateDay(s.getChildId(),s.getSleepDate());timeline.removeSource(s.getChildId(),"SLEEP_SESSION",id);
  audit.record("DELETE_SLEEP","SLEEP_SESSION",id,s.getChildId(),"date="+s.getSleepDate());
  sleepAlerts.evaluate(s.getChildId(),s.getSleepDate());
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail addAwakening(long sessionId,SleepAwakeningRequest request){
  var s=locked(sessionId);var a=new SleepAwakening();a.setChildId(s.getChildId());a.setSleepSessionId(sessionId);a.setStatus("ACTIVE");apply(a,request);
  var all=awakenings(sessionId);all.add(a);calculate(s,all);awakenings.insert(a);sessions.updateById(s);changed(s,null,"CREATE_SLEEP_AWAKENING");return detail(s);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail updateAwakening(long id,SleepAwakeningRequest request){
  var a=awakening(id);var s=locked(a.getSleepSessionId());a=awakening(id);apply(a,request);
  var all=awakenings(s.getId());var replacement=a;all.replaceAll(row->row.getId().equals(id)?replacement:row);
  calculate(s,all);awakenings.updateById(a);sessions.updateById(s);changed(s,null,"UPDATE_SLEEP_AWAKENING");return detail(s);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail deleteAwakening(long id){
  var a=awakening(id);var s=locked(a.getSleepSessionId());a=awakening(id);
  var all=awakenings(s.getId());all.removeIf(row->row.getId().equals(id));calculate(s,all);
  awakenings.deleteById(id);sessions.updateById(s);changed(s,null,"DELETE_SLEEP_AWAKENING");return detail(s);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail recalculate(long id){var s=locked(id);var rows=awakenings(id);calculate(s,rows);sessions.updateById(s);rows.forEach(awakenings::updateById);changed(s,null,"RECALCULATE_SLEEP");return detail(s);}
 private void calculate(SleepSession s,List<SleepAwakening> rows){
  calculator.recalculateSession(s,rows);
  if(s.getWakeUtc().toInstant(ZoneOffset.UTC).isAfter(time.zonedNow(s.getChildId()).toInstant())
   ||s.getOutOfBedAt()!=null&&calculator.instant(s.getOutOfBedAt(),ZoneId.of(s.getTimezone())).isAfter(time.zonedNow(s.getChildId()).toInstant()))
   throw new BusinessException("不能记录尚未结束的睡眠");
  var child=children.selectById(s.getChildId());if(child==null)throw new ResourceNotFoundException("儿童",s.getChildId());
  if(child.getBirthday()!=null&&s.getSleepDate().isBefore(child.getBirthday()))throw new BusinessException("睡眠日期不能早于出生日期");
 }
 private void changed(SleepSession s,LocalDate oldDate,String action){
  if(oldDate!=null&&!oldDate.equals(s.getSleepDate()))summaries.recalculateDay(s.getChildId(),oldDate);
  summaries.recalculateDay(s.getChildId(),s.getSleepDate());
  String label=s.getSleepType()==SleepType.NIGHT_SLEEP?"夜间睡眠":s.getSleepType()==SleepType.NAP?"午睡":"其他睡眠";
  int minutes=s.getCalculatedSleepMinutes();
  timeline.publishAt(s.getChildId(),TimelineEventType.SLEEP,label,label+" "+minutes/60+"小时"+minutes%60+"分钟","SLEEP_SESSION",s.getId(),
   AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"sleep-session:"+s.getId(),SecurityUtils.currentUserIdOrNull(),s.getSleepOnsetAt());
  audit.record(action,"SLEEP_SESSION",s.getId(),s.getChildId(),"date="+s.getSleepDate());
  if(oldDate!=null&&!oldDate.equals(s.getSleepDate()))sleepAlerts.evaluate(s.getChildId(),oldDate);
  sleepAlerts.evaluate(s.getChildId(),s.getSleepDate());
 }
 private SleepSession existing(long id){var s=sessions.selectById(id);if(s==null)throw new ResourceNotFoundException("睡眠记录",id);return s;}
 private SleepSession locked(long id){
  var initial=existing(id);permissions.require(initial.getChildId(),ChildAction.MANAGE_SLEEP);locks.lockChild(initial.getChildId());
  var s=sessions.selectOne(new LambdaQueryWrapper<SleepSession>().eq(SleepSession::getId,id).last("FOR UPDATE"));
  if(s==null)throw new ResourceNotFoundException("睡眠记录",id);return s;
 }
 private SleepAwakening awakening(long id){var a=awakenings.selectById(id);if(a==null)throw new ResourceNotFoundException("夜醒记录",id);return a;}
 private List<SleepAwakening> awakenings(long id){return new ArrayList<>(awakenings.selectList(new LambdaQueryWrapper<SleepAwakening>().eq(SleepAwakening::getSleepSessionId,id).orderByAsc(SleepAwakening::getAwakenedAt).orderByAsc(SleepAwakening::getId)));}
 private Detail detail(SleepSession s){return new Detail(s,awakenings(s.getId()));}
 private void apply(SleepSession s,SleepSessionRequest r){
  s.setSleepType(r.sleepType());s.setSleepOnsetAt(r.sleepOnsetAt());s.setWakeUpAt(r.wakeUpAt());s.setBedTime(r.bedTime());s.setSleepAttemptAt(r.sleepAttemptAt());s.setOutOfBedAt(r.outOfBedAt());
  s.setSleepQuality(r.sleepQuality()==null?SleepQuality.NOT_RECORDED:r.sleepQuality());s.setFallAsleepDifficulty(r.fallAsleepDifficulty()==null?FallAsleepDifficulty.NOT_RECORDED:r.fallAsleepDifficulty());
  s.setWakeMood(r.wakeMood()==null?WakeMood.NOT_RECORDED:r.wakeMood());s.setNightmare(r.nightmare()==null?Observation.NOT_RECORDED:r.nightmare());s.setSnoring(r.snoring()==null?Observation.NOT_RECORDED:r.snoring());s.setRemark(r.remark());
 }
 private void apply(SleepAwakening a,SleepAwakeningRequest r){a.setAwakenedAt(r.awakenedAt());a.setBackToSleepAt(r.backToSleepAt());a.setDurationMinutes(r.durationMinutes());a.setReason(r.reason());a.setRemark(r.remark());}
}
