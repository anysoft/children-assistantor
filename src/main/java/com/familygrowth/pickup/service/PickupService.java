package com.familygrowth.pickup.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; import com.familygrowth.children.service.ChildService; import com.familygrowth.common.exception.*; import com.familygrowth.course.service.ScheduleService; import com.familygrowth.pickup.dto.PickupPlanRequest; import com.familygrowth.pickup.entity.*; import com.familygrowth.pickup.enums.PickupStatus; import com.familygrowth.pickup.mapper.*; import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import org.springframework.util.StringUtils;
import com.familygrowth.course.entity.CourseSchedule;
import java.util.ArrayList;
import java.util.Comparator;
import java.time.*; import java.util.List;
import com.familygrowth.member.enums.ChildAction;import com.familygrowth.member.service.ChildPermissionService;import com.familygrowth.system.audit.service.AuditService;import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.daily.service.DailyTaskService;import com.familygrowth.daily.service.TimelineService;import com.familygrowth.daily.service.ChildTimeService;
@Service @RequiredArgsConstructor
public class PickupService {
 private final PickupPlanMapper planMapper; private final PickupRecordMapper recordMapper; private final ChildService childService; private final ScheduleService scheduleService;private final ChildPermissionService permissions;private final AuditService audit;private final DailyTaskService dailyTasks;private final TimelineService timeline;private final ChildTimeService childTime;
 @Transactional public PickupPlan create(PickupPlanRequest r){permissions.require(r.childId(),ChildAction.MANAGE_PICKUP);validate(r);PickupPlan p=new PickupPlan();copy(r,p);planMapper.insert(p);audit.record("CREATE","PICKUP_PLAN",p.getId(),p.getChildId(),"location="+p.getPickupLocation());return p;}
 @Transactional public PickupPlan update(long id,PickupPlanRequest r){PickupPlan p=getPlan(id);permissions.require(p.getChildId(),ChildAction.MANAGE_PICKUP);if(!p.getChildId().equals(r.childId()))throw new BusinessException("不能变更接送计划所属儿童");validate(r);copy(r,p);planMapper.updateById(p);audit.record("UPDATE","PICKUP_PLAN",id,p.getChildId(),"location="+p.getPickupLocation());return p;}
 public PickupPlan getPlan(long id){PickupPlan p=planMapper.selectById(id);if(p==null)throw new ResourceNotFoundException("接送计划",id);return p;}
 public PickupRecord getRecord(long id){PickupRecord r=recordMapper.selectById(id);if(r==null)throw new ResourceNotFoundException("接送记录",id);return r;}
 public List<PickupPlan> plans(long childId){permissions.require(childId,ChildAction.VIEW_PICKUP);childService.get(childId);return planMapper.selectList(new LambdaQueryWrapper<PickupPlan>().eq(PickupPlan::getChildId,childId).orderByAsc(PickupPlan::getExpectedPickupTime));}
 public record PickupDay(LocalDate date, List<PickupPlan> plans) {}

 public List<PickupDay> upcoming(long childId) {
     permissions.require(childId, ChildAction.VIEW_PICKUP);
     LocalDate start = childTime.today(childId);
     List<PickupDay> days = start.datesUntil(start.plusDays(7))
             .map(date -> new PickupDay(date, new ArrayList<>())).toList();
     for (PickupPlan plan : activePlans(childId)) {
         CourseSchedule schedule = linkedSchedule(plan);
         for (PickupDay day : days) {
             if (applies(plan, schedule, day.date())) day.plans().add(plan);
         }
     }
     days.forEach(day -> day.plans().sort(Comparator.comparing(PickupPlan::getExpectedPickupTime)
             .thenComparing(PickupPlan::getId)));
     return days.stream().filter(day -> !day.plans().isEmpty()).toList();
 }
 @Transactional public void delete(long id){PickupPlan p=getPlan(id);permissions.require(p.getChildId(),ChildAction.MANAGE_PICKUP);planMapper.deleteById(id);audit.record("DELETE","PICKUP_PLAN",id,p.getChildId(),null);}
 @Transactional public List<PickupRecord> today(long childId){permissions.require(childId,ChildAction.VIEW_PICKUP);childService.get(childId);LocalDate today=childTime.today(childId);for(PickupPlan p:activePlans(childId)){if(appliesToday(p,today))ensureRecord(p,today);}return recordMapper.selectList(new LambdaQueryWrapper<PickupRecord>().eq(PickupRecord::getChildId,childId).eq(PickupRecord::getScheduleDate,today).orderByAsc(PickupRecord::getExpectedPickupTime));}
 @Transactional public int generateTodayRecords(){int created=0;List<PickupPlan> active=planMapper.selectList(new LambdaQueryWrapper<PickupPlan>().eq(PickupPlan::getEnabled,true).eq(PickupPlan::getStatus,"ACTIVE"));for(PickupPlan p:active){LocalDate today=childTime.today(p.getChildId());if(appliesToday(p,today)&&ensureRecord(p,today))created++;}return created;}
 @Transactional public PickupRecord confirm(long id){PickupRecord r=getRecord(id);permissions.require(r.getChildId(),ChildAction.CONFIRM_PICKUP);return confirmAuthorized(r,SecurityUtils.currentUser().id());}
 @Transactional public PickupRecord confirmAs(long userId,long id){PickupRecord r=getRecord(id);permissions.require(userId,r.getChildId(),ChildAction.CONFIRM_PICKUP);return confirmAuthorized(r,userId);}
 @Transactional public PickupRecord updateStatus(long id,PickupStatus target){PickupRecord r=getRecord(id);permissions.require(r.getChildId(),ChildAction.CONFIRM_PICKUP);if(!allowed(r.getPickupStatus(),target))throw new BusinessException("非法接送状态流转: "+r.getPickupStatus()+" -> "+target);r.setPickupStatus(target);LocalDateTime now=childTime.now(r.getChildId());if(target==PickupStatus.PICKED_UP){r.setActualPickupTime(now);r.setConfirmedAt(now);r.setPickupUserId(SecurityUtils.currentUser().id());}recordMapper.updateById(r);audit.record("UPDATE_STATUS","PICKUP_RECORD",id,r.getChildId(),"status="+target);if(target==PickupStatus.PICKED_UP){timeline.pickup(r.getChildId(),r.getId(),r.getPickupUserId(),pickupSummary(r.getChildId(),r.getPickupUserId()));dailyTasks.completePickupTask(r.getChildId(),r.getId(),r.getPickupUserId());}return r;}
 private PickupRecord confirmAuthorized(PickupRecord r,Long pickupUserId){if(r.getPickupStatus()==PickupStatus.CANCELLED)throw new BusinessException("已取消的接送记录不能确认");if(r.getPickupStatus()!=PickupStatus.PICKED_UP){LocalDateTime now=childTime.now(r.getChildId());r.setPickupStatus(PickupStatus.PICKED_UP);r.setActualPickupTime(now);r.setConfirmedAt(now);if(pickupUserId!=null)r.setPickupUserId(pickupUserId);recordMapper.updateById(r);audit.record("CONFIRM","PICKUP_RECORD",r.getId(),r.getChildId(),"status=PICKED_UP");timeline.pickup(r.getChildId(),r.getId(),pickupUserId,pickupSummary(r.getChildId(),r.getPickupUserId()));dailyTasks.completePickupTask(r.getChildId(),r.getId(),r.getPickupUserId());}return r;}
 private String pickupSummary(long childId,Long userId){var m=userId==null?null:permissions.find(userId,childId);String name=m==null||m.getRelationType()==null?"家庭成员":switch(m.getRelationType()){case FATHER->"爸爸";case MOTHER->"妈妈";case GRANDFATHER->"爷爷";case GRANDMOTHER->"奶奶";case MATERNAL_GRANDFATHER->"外公";case MATERNAL_GRANDMOTHER->"外婆";case NANNY->"保姆";case TEACHER->"老师";default->"家庭成员";};return name+"已接到孩子";}
 private boolean allowed(PickupStatus from,PickupStatus to){if(from==to)return true;return switch(from){case PENDING,ASSIGNED,ACCEPTED->java.util.Set.of(PickupStatus.DEPARTED,PickupStatus.ARRIVED,PickupStatus.PICKED_UP,PickupStatus.CANCELLED,PickupStatus.EXCEPTION).contains(to);case DEPARTED->java.util.Set.of(PickupStatus.ARRIVED,PickupStatus.PICKED_UP,PickupStatus.EXCEPTION).contains(to);case ARRIVED->java.util.Set.of(PickupStatus.PICKED_UP,PickupStatus.EXCEPTION).contains(to);case PICKED_UP->to==PickupStatus.ARRIVED_HOME;default->false;};}
 public List<PickupRecord> dueBetween(LocalDateTime from,LocalDateTime to){return recordMapper.selectList(new LambdaQueryWrapper<PickupRecord>().eq(PickupRecord::getPickupStatus,PickupStatus.PENDING).between(PickupRecord::getExpectedPickupTime,from,to));}
 public List<PickupRecord> pendingOverdue(LocalDateTime from,LocalDateTime to){return recordMapper.selectList(new LambdaQueryWrapper<PickupRecord>().eq(PickupRecord::getPickupStatus,PickupStatus.PENDING).between(PickupRecord::getExpectedPickupTime,from.minusHours(24),to));}
 private List<PickupPlan> activePlans(long childId){return planMapper.selectList(new LambdaQueryWrapper<PickupPlan>().eq(PickupPlan::getChildId,childId).eq(PickupPlan::getEnabled,true).eq(PickupPlan::getStatus,"ACTIVE"));}
 private CourseSchedule linkedSchedule(PickupPlan plan) {
     if (plan.getCourseScheduleId() == null) return null;
     try { return scheduleService.get(plan.getCourseScheduleId()); }
     catch (ResourceNotFoundException removedSchedule) { return null; }
 }
 private boolean appliesToday(PickupPlan plan, LocalDate date) {
     return applies(plan, linkedSchedule(plan), date);
 }
 private boolean applies(PickupPlan plan, CourseSchedule schedule, LocalDate date) {
     if (plan.getCourseScheduleId() == null) return true;
     return schedule != null && schedule.getDayOfWeek() == date.getDayOfWeek().getValue()
             && !date.isBefore(schedule.getValidFrom())
             && (schedule.getValidTo() == null || !date.isAfter(schedule.getValidTo()))
             && !scheduleService.cancelledForHoliday(schedule, date);
 }
 private boolean ensureRecord(PickupPlan p,LocalDate date){long count=recordMapper.selectCount(new LambdaQueryWrapper<PickupRecord>().eq(PickupRecord::getPickupPlanId,p.getId()).eq(PickupRecord::getScheduleDate,date));if(count>0)return false;PickupRecord r=new PickupRecord();r.setPickupPlanId(p.getId());r.setChildId(p.getChildId());r.setScheduleDate(date);r.setExpectedPickupTime(LocalDateTime.of(date,p.getExpectedPickupTime()));r.setPickupUserId(p.getPickupUserId());r.setPickupStatus(PickupStatus.PENDING);r.setStatus("ACTIVE");try{recordMapper.insert(r);dailyTasks.syncPickupTask(r.getChildId(),r.getId(),date,r.getExpectedPickupTime().toLocalTime()+" 接孩子");return true;}catch(org.springframework.dao.DuplicateKeyException concurrent){return false;}}
 private void validate(PickupPlanRequest r){childService.get(r.childId());if(r.courseScheduleId()!=null){var s=scheduleService.get(r.courseScheduleId());if(!s.getChildId().equals(r.childId()))throw new BusinessException("课程安排不属于指定儿童");}}
 private void copy(PickupPlanRequest r,PickupPlan p){p.setChildId(r.childId());p.setCourseScheduleId(r.courseScheduleId());p.setPickupType(r.pickupType());p.setPickupLocation(r.pickupLocation());p.setExpectedPickupTime(r.expectedPickupTime());p.setRemindBeforeMinutes(r.remindBeforeMinutes());p.setGracePeriodMinutes(r.gracePeriodMinutes());p.setEnabled(r.enabled());p.setPickupUserId(r.pickupUserId());p.setRemark(r.remark());p.setStatus(StringUtils.hasText(r.status())?r.status():"ACTIVE");}
}
