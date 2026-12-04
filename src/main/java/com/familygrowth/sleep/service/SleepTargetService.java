package com.familygrowth.sleep.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.sleep.dto.SleepTargetRequest;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.mapper.SleepTargetMapper;
import com.familygrowth.sleep.reference.SleepReferenceProvider;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class SleepTargetService {
 private final SleepTargetMapper targets;private final ChildDailyRecordMapper locks;private final ChildPermissionService permissions;
 private final ChildMapper children;private final ChildTimeService time;private final AuditService audit;private final List<SleepReferenceProvider> providers;
 private final SleepTaskIntegrationService sleepTasks;
 public List<SleepTarget> list(long child){permissions.require(child,ChildAction.VIEW_SLEEP);return targets.selectList(new LambdaQueryWrapper<SleepTarget>().eq(SleepTarget::getChildId,child).orderByDesc(SleepTarget::getValidFrom));}
 public SleepTarget effective(long child,LocalDate date){
  return targets.selectOne(new LambdaQueryWrapper<SleepTarget>().eq(SleepTarget::getChildId,child).eq(SleepTarget::getStatus,"ACTIVE").le(SleepTarget::getValidFrom,date)
   .and(w->w.isNull(SleepTarget::getValidTo).or().ge(SleepTarget::getValidTo,date)).orderByDesc(SleepTarget::getValidFrom).last("LIMIT 1"));
 }
 public SleepReferenceProvider.Reference reference(long child,LocalDate date,String code){
  permissions.require(child,ChildAction.VIEW_SLEEP);return referenceInternal(child,date==null?time.today(child):date,code);
 }
 public SleepReferenceProvider.Reference referenceInternal(long child,LocalDate date,String code){
  var c=children.selectById(child);if(c==null)throw new ResourceNotFoundException("儿童",child);
  return provider(code).reference(c.getBirthday(),date);
 }
 public List<SleepReferenceStandard> standards(){return providers.stream().flatMap(p->p.standards().stream()).toList();}
 private SleepReferenceProvider provider(String code){return providers.stream().filter(p->p.code().equals(code==null?"AASM":code)).findFirst().orElseThrow(()->new BusinessException("未装载该睡眠标准，未自动回退其他标准"));}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public SleepTarget create(long child,SleepTargetRequest r){
  permissions.require(child,ChildAction.MANAGE_SLEEP);locks.lockChild(child);var t=new SleepTarget();t.setChildId(child);t.setStatus("ACTIVE");apply(t,r);validate(t);targets.insert(t);audit(t,"CREATE_SLEEP_TARGET");return t;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public SleepTarget update(long id,SleepTargetRequest r){var t=locked(id);apply(t,r);validate(t);targets.updateById(t);audit(t,"UPDATE_SLEEP_TARGET");return t;}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void delete(long id){var t=locked(id);targets.deleteById(id);audit(t,"DELETE_SLEEP_TARGET");}
 private SleepTarget locked(long id){
  var t=targets.selectById(id);if(t==null)throw new ResourceNotFoundException("睡眠目标",id);
  permissions.require(t.getChildId(),ChildAction.MANAGE_SLEEP);locks.lockChild(t.getChildId());
  t=targets.selectOne(new LambdaQueryWrapper<SleepTarget>().eq(SleepTarget::getId,id).last("FOR UPDATE"));
  if(t==null)throw new ResourceNotFoundException("睡眠目标",id);return t;
 }
 private void validate(SleepTarget t){
  if(t.getValidFrom()==null||t.getValidTo()!=null&&t.getValidTo().isBefore(t.getValidFrom()))throw new BusinessException("目标有效日期无效");
  if(t.getTargetSleepMinutes()==null&&t.getTargetBedTime()==null&&t.getTargetSleepOnsetTime()==null&&t.getTargetWakeTime()==null)throw new BusinessException("至少设置一项家庭睡眠目标");
  if(Boolean.TRUE.equals(t.getReminderEnabled())&&t.getTargetBedTime()==null)throw new BusinessException("睡前提醒需要目标上床时间");
  var q=new LambdaQueryWrapper<SleepTarget>().eq(SleepTarget::getChildId,t.getChildId()).eq(SleepTarget::getStatus,"ACTIVE").ne(t.getId()!=null,SleepTarget::getId,t.getId())
   .le(t.getValidTo()!=null,SleepTarget::getValidFrom,t.getValidTo()).and(w->w.isNull(SleepTarget::getValidTo).or().ge(SleepTarget::getValidTo,t.getValidFrom())).last("LIMIT 1 FOR UPDATE");
  if(!targets.selectList(q).isEmpty())throw new BusinessException("家庭目标有效日期不能重叠，请先调整已有目标的结束日期");
 }
 private void apply(SleepTarget t,SleepTargetRequest r){
  t.setTargetSleepMinutes(r.targetSleepMinutes());t.setTargetBedTime(r.targetBedTime());t.setTargetSleepOnsetTime(r.targetSleepOnsetTime());t.setTargetWakeTime(r.targetWakeTime());
  t.setValidFrom(r.validFrom());t.setValidTo(r.validTo());t.setRemark(r.remark());t.setReminderEnabled(r.reminderEnabled());t.setRemindBeforeMinutes(r.remindBeforeMinutes()==null?20:r.remindBeforeMinutes());t.setSourceType("PARENT_DEFINED");
 }
 private void audit(SleepTarget t,String action){audit.record(action,"SLEEP_TARGET",t.getId(),t.getChildId(),"家庭目标 "+t.getValidFrom());sleepTasks.refresh(t.getChildId(),time.today(t.getChildId()));}
}
