package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.activity.dto.*;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.*;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivitySessionService {
    private final ActivitySessionMapper activities;
    private final ScreenSessionMapper screens;
    private final ActivityTypeDefinitionMapper types;
    private final ChildMapper children;
    private final ChildDailyRecordMapper locks;
    private final ChildPermissionService permissions;
    private final ActivitySessionTimeService sessionTime;
    private final ChildTimeService childTime;
    private final ActivityIntensityEvaluator intensity;
    private final ActivityDailySummaryService summaries;
    private final ActivityTargetService targets;
    private final AuditService audit;
    private final com.familygrowth.course.mapper.CourseScheduleMapper schedules;
    private final com.familygrowth.course.mapper.CourseMapper courses;
    private final ActivitySettingService settings;
    private final ActivityAlertService alerts;

    public record DayView(LocalDate childLocalDate, String timezone, LocalDate date, ActivityDaily summary,
            List<ActivitySession> activities, List<ScreenSession> screenSessions, List<ActivityTarget> targets,
            com.familygrowth.activity.reference.ActivityReferenceProvider.Reference reference) {}

    public List<ActivityTypeDefinition> types(long childId) {
        permissions.require(childId,ChildAction.VIEW_ACTIVITY);
        return types.selectList(new LambdaQueryWrapper<ActivityTypeDefinition>().eq(ActivityTypeDefinition::getStatus,"ACTIVE")
                .orderByAsc(ActivityTypeDefinition::getSortOrder).orderByAsc(ActivityTypeDefinition::getId));
    }

    public DayView day(long childId, LocalDate date) {
        permissions.require(childId,ChildAction.VIEW_ACTIVITY);
        LocalDate at = date == null ? childTime.today(childId) : date;
        var summary = summaries.find(childId,at);
        if (summary != null && "EMPTY".equals(summary.getCalculationStatus())) summary = null;
        return new DayView(childTime.today(childId),childTime.zone(childId).getId(),at,summary,summaries.activities(childId,at),summaries.screens(childId,at),
                targets.list(childId).stream().filter(t -> !at.isBefore(t.getValidFrom()) && (t.getValidTo()==null||!at.isAfter(t.getValidTo()))).toList(),
                targets.reference(childId,at,"WHO"));
    }

    public ActivitySession getActivity(long id) {
        var row = activity(id); permissions.require(row.getChildId(),ChildAction.VIEW_ACTIVITY); return row;
    }
    public ScreenSession getScreen(long id) {
        var row = screen(id); permissions.require(row.getChildId(),ChildAction.VIEW_ACTIVITY); return row;
    }

    public record ActivityFilter(LocalDate from, LocalDate to, Long activityType, ActivityIntensity intensity, Boolean outdoor, Boolean mvpa) {}
    public PageResponse<ActivitySession> activities(long childId, ActivityFilter filter, long page, long size) {
        permissions.require(childId,ChildAction.VIEW_ACTIVITY); return activityQuery(childId,filter,page,size);
    }
    public PageResponse<ActivitySession> adminActivities(long childId, ActivityFilter filter, long page, long size) {
        var result = activityQuery(childId,filter,page,size);
        audit.record("ADMIN_READ","ACTIVITY_SESSION",null,childId,"Activity search"); return result;
    }
    private PageResponse<ActivitySession> activityQuery(long childId, ActivityFilter f, long page, long size) {
        validatePage(f.from(),f.to(),page,size);
        return PageResponse.of(activities.selectPage(Page.of(page,size),new LambdaQueryWrapper<ActivitySession>()
                .eq(ActivitySession::getChildId,childId).eq(ActivitySession::getStatus,"ACTIVE")
                .ge(f.from()!=null,ActivitySession::getActivityDate,f.from()).le(f.to()!=null,ActivitySession::getActivityDate,f.to())
                .eq(f.activityType()!=null,ActivitySession::getActivityTypeId,f.activityType()).eq(f.intensity()!=null,ActivitySession::getIntensityLevel,f.intensity())
                .eq(f.outdoor()!=null,ActivitySession::getIsOutdoor,f.outdoor()).eq(f.mvpa()!=null,ActivitySession::getIsMvpa,f.mvpa())
                .orderByDesc(ActivitySession::getActivityDate).orderByDesc(ActivitySession::getId)));
    }
    public PageResponse<ScreenSession> screens(long childId, LocalDate from, LocalDate to, long page, long size) {
        permissions.require(childId,ChildAction.VIEW_ACTIVITY); return screenQuery(childId,from,to,page,size);
    }
    public PageResponse<ScreenSession> adminScreens(long childId, LocalDate from, LocalDate to, long page, long size) {
        var result = screenQuery(childId,from,to,page,size);
        audit.record("ADMIN_READ","SCREEN_SESSION",null,childId,"Screen search"); return result;
    }
    private PageResponse<ScreenSession> screenQuery(long childId, LocalDate from, LocalDate to, long page, long size) {
        validatePage(from,to,page,size);
        return PageResponse.of(screens.selectPage(Page.of(page,size),new LambdaQueryWrapper<ScreenSession>().eq(ScreenSession::getChildId,childId)
                .eq(ScreenSession::getStatus,"ACTIVE").ge(from!=null,ScreenSession::getScreenDate,from).le(to!=null,ScreenSession::getScreenDate,to)
                .orderByDesc(ScreenSession::getScreenDate).orderByDesc(ScreenSession::getId)));
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ActivitySession createActivity(long childId, ActivitySessionRequest request) {
        lock(childId);
        var row = new ActivitySession(); row.setChildId(childId); row.setStatus("ACTIVE"); row.setSourceType(ActivitySourceType.PARENT_REPORTED.name());
        apply(row,request); validateOverlap(row); activities.insert(row); changed(childId,null,row.getActivityDate(),"CREATE_ACTIVITY","ACTIVITY_SESSION",row.getId());
        return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ActivitySession recordCourse(long childId,long scheduleId,CourseActivityRequest request) {
        lock(childId);
        permissions.require(childId,ChildAction.VIEW_COURSE);
        if(!Boolean.TRUE.equals(request.actualParticipationConfirmed())||request.activity()==null)throw new BusinessException("请确认实际参与活动后再记录");
        var schedule=schedules.selectById(scheduleId);
        if(schedule==null||!schedule.getChildId().equals(childId))throw new ResourceNotFoundException("课程安排",scheduleId);
        var course=courses.selectById(schedule.getCourseId());
        if(course==null||!course.getChildId().equals(childId)||!"ACTIVE".equals(course.getStatus())||!"ACTIVE".equals(schedule.getStatus()))throw new BusinessException("课程或安排已停用");
        var row=new ActivitySession();row.setChildId(childId);row.setStatus("ACTIVE");row.setSourceType(ActivitySourceType.COURSE.name());row.setSourceId(scheduleId);
        apply(row,request.activity());
        var date=row.getActivityDate();
        if(date.getDayOfWeek().getValue()!=schedule.getDayOfWeek()||date.isBefore(schedule.getValidFrom())||schedule.getValidTo()!=null&&date.isAfter(schedule.getValidTo()))
            throw new BusinessException("活动日期不在所选课程安排内；临时活动请直接记录");
        if(activities.selectCount(new LambdaQueryWrapper<ActivitySession>().eq(ActivitySession::getChildId,childId)
                .eq(ActivitySession::getSourceType,"COURSE").eq(ActivitySession::getSourceId,scheduleId).eq(ActivitySession::getActivityDate,date))>0)
            throw new BusinessException("该次课程已有活动记录，请编辑已有记录");
        validateOverlap(row);activities.insert(row);changed(childId,null,date,"RECORD_COURSE_ACTIVITY","ACTIVITY_SESSION",row.getId());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ActivitySession updateActivity(long id, ActivitySessionRequest request) {
        var row = activity(id); lock(row.getChildId()); row = activity(id);
        var old = row.getActivityDate(); apply(row,request); validateCourseEdit(row); validateOverlap(row); activities.updateById(row);
        changed(row.getChildId(),old,row.getActivityDate(),"UPDATE_ACTIVITY","ACTIVITY_SESSION",id); return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void deleteActivity(long id) {
        var row = activity(id); lock(row.getChildId()); row = activity(id); activities.deleteById(id);
        changed(row.getChildId(),null,row.getActivityDate(),"DELETE_ACTIVITY","ACTIVITY_SESSION",id);
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ScreenSession createScreen(long childId, ScreenSessionRequest request) {
        lock(childId);
        var row = new ScreenSession(); row.setChildId(childId); row.setStatus("ACTIVE"); row.setSourceType(ActivitySourceType.PARENT_REPORTED.name());
        apply(row,request); validateOverlap(row); screens.insert(row); changed(childId,null,row.getScreenDate(),"CREATE_SCREEN","SCREEN_SESSION",row.getId());
        return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ScreenSession updateScreen(long id, ScreenSessionRequest request) {
        var row = screen(id); lock(row.getChildId()); row = screen(id);
        var old = row.getScreenDate(); apply(row,request); validateOverlap(row); screens.updateById(row);
        changed(row.getChildId(),old,row.getScreenDate(),"UPDATE_SCREEN","SCREEN_SESSION",id); return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void deleteScreen(long id) {
        var row = screen(id); lock(row.getChildId()); row = screen(id); screens.deleteById(id);
        changed(row.getChildId(),null,row.getScreenDate(),"DELETE_SCREEN","SCREEN_SESSION",id);
    }

    private void lock(long childId) {
        permissions.require(childId,ChildAction.MANAGE_ACTIVITY); locks.lockChild(childId); permissions.require(childId,ChildAction.MANAGE_ACTIVITY);
    }
    private LocalDate birthday(long childId) {
        var child = children.selectById(childId); if (child==null) throw new ResourceNotFoundException("儿童",childId); return child.getBirthday();
    }
    private ActivitySessionTimeService.SessionTime timing(long childId,String zone,LocalDate date,LocalDateTime start,LocalDateTime end,Integer minutes) {
        return start!=null||end!=null ? sessionTime.precise(childId,birthday(childId),zone,start,end)
                : sessionTime.quick(childId,birthday(childId),zone,date,minutes);
    }
    private void apply(ActivitySession row, ActivitySessionRequest r) {
        if (r.activityTypeId()==null) throw new BusinessException("请选择活动类型");
        boolean changedType = !r.activityTypeId().equals(row.getActivityTypeId());
        var type = types.selectById(r.activityTypeId());
        if (type==null || changedType && !"ACTIVE".equals(type.getStatus())) throw new BusinessException("活动类型不存在或已停用");
        var time = timing(row.getChildId(),row.getTimezone(),r.activityDate(),r.startedAt(),r.endedAt(),r.durationMinutes());
        var classification = intensity.evaluate(r.intensityLevel(),changedType ? type.getDefaultIntensity() : row.getIntensityLevel());
        row.setActivityTypeId(type.getId());
        if (changedType) { row.setActivityTypeName(type.getNameCn()); row.setIsExercise(Boolean.TRUE.equals(type.getIsExerciseDefault())); row.setIsBoneStrengthening(Boolean.TRUE.equals(type.getIsBoneStrengtheningDefault())); }
        row.setIntensityLevel(classification.intensity()); row.setIsMvpa(classification.mvpa());
        row.setIsOutdoor(r.isOutdoor()!=null?r.isOutdoor():changedType?Boolean.TRUE.equals(type.getIsOutdoorDefault()):row.getIsOutdoor());
        row.setActivityDate(time.date()); row.setTimezone(time.timezone()); row.setStartedAt(time.startedAt()); row.setEndedAt(time.endedAt());
        row.setStartUtc(time.interval()==null?null:LocalDateTime.ofInstant(time.interval().start(),ZoneOffset.UTC));
        row.setEndUtc(time.interval()==null?null:LocalDateTime.ofInstant(time.interval().end(),ZoneOffset.UTC));
        row.setDurationMinutes(time.durationMinutes()); row.setDataQuality(time.estimated()?ActivityDataQuality.ESTIMATED.name():ActivityDataQuality.USER_REPORTED.name());
        row.setLocationText(r.locationText()); row.setRemark(r.remark());
    }
    private void apply(ScreenSession row, ScreenSessionRequest r) {
        if (r.deviceType()==null||r.usageType()==null) throw new BusinessException("请选择屏幕设备与用途");
        boolean zero=Boolean.TRUE.equals(r.reportedZero());
        if(zero&&(r.startedAt()!=null||r.endedAt()!=null||!Integer.valueOf(0).equals(r.durationMinutes())||Boolean.TRUE.equals(r.isBackgroundScreen())
                ||r.deviceType()!=ScreenDeviceType.OTHER||r.usageType()!=ScreenUsageType.OTHER))throw new BusinessException("零屏幕观察需要明确报告当天未主动使用屏幕，不填写设备时段");
        var time = timing(row.getChildId(),row.getTimezone(),r.screenDate(),r.startedAt(),r.endedAt(),zero?1:r.durationMinutes());
        row.setDeviceType(r.deviceType()); row.setUsageType(r.usageType());
        row.setIsEducational(r.usageType()==ScreenUsageType.LEARNING||r.usageType()==ScreenUsageType.HOMEWORK||Boolean.TRUE.equals(r.isEducational()));
        row.setIsBackgroundScreen(Boolean.TRUE.equals(r.isBackgroundScreen()));
        row.setScreenDate(time.date()); row.setTimezone(time.timezone()); row.setStartedAt(time.startedAt()); row.setEndedAt(time.endedAt());
        row.setStartUtc(time.interval()==null?null:LocalDateTime.ofInstant(time.interval().start(),ZoneOffset.UTC));
        row.setEndUtc(time.interval()==null?null:LocalDateTime.ofInstant(time.interval().end(),ZoneOffset.UTC));
        row.setDurationMinutes(zero?0:time.durationMinutes());row.setReportedZero(zero);
        row.setDataQuality(zero?ActivityDataQuality.REPORTED_ZERO.name():time.estimated()?ActivityDataQuality.ESTIMATED.name():ActivityDataQuality.USER_REPORTED.name()); row.setRemark(r.remark());
        if(zero&&screens.selectCount(new LambdaQueryWrapper<ScreenSession>().eq(ScreenSession::getChildId,row.getChildId())
                .eq(ScreenSession::getScreenDate,row.getScreenDate()).eq(ScreenSession::getIsBackgroundScreen,false)
                .gt(ScreenSession::getDurationMinutes,0).ne(row.getId()!=null,ScreenSession::getId,row.getId()))>0)
            throw new BusinessException("当日已有主动屏幕记录，请先核对记录，不能同时报告零使用");
    }
    private void validateOverlap(ActivitySession row) {
        if(row.getStartUtc()==null)return;
        long count=activities.selectCount(new LambdaQueryWrapper<ActivitySession>().eq(ActivitySession::getChildId,row.getChildId())
                .eq(ActivitySession::getActivityTypeId,row.getActivityTypeId()).eq(ActivitySession::getStatus,"ACTIVE")
                .ne(row.getId()!=null,ActivitySession::getId,row.getId()).lt(ActivitySession::getStartUtc,row.getEndUtc()).gt(ActivitySession::getEndUtc,row.getStartUtc()));
        if(count>0)throw new BusinessException("同类活动的精确时段已存在重叠记录");
    }
    private void validateCourseEdit(ActivitySession row) {
        if(!"COURSE".equals(row.getSourceType()))return;
        var schedule=schedules.selectById(row.getSourceId());
        if(schedule==null||!schedule.getChildId().equals(row.getChildId()))throw new BusinessException("原课程安排不存在，不能修改来源关联");
        var date=row.getActivityDate();
        if(date.getDayOfWeek().getValue()!=schedule.getDayOfWeek()||date.isBefore(schedule.getValidFrom())||schedule.getValidTo()!=null&&date.isAfter(schedule.getValidTo()))
            throw new BusinessException("修改后的日期不在原课程安排内");
        if(activities.selectCount(new LambdaQueryWrapper<ActivitySession>().eq(ActivitySession::getChildId,row.getChildId())
                .eq(ActivitySession::getSourceType,"COURSE").eq(ActivitySession::getSourceId,row.getSourceId()).eq(ActivitySession::getActivityDate,date)
                .ne(ActivitySession::getId,row.getId()))>0)throw new BusinessException("该次课程已有活动记录");
    }
    private void validateOverlap(ScreenSession row) {
        if(row.getStartUtc()==null)return;
        long count=screens.selectCount(new LambdaQueryWrapper<ScreenSession>().eq(ScreenSession::getChildId,row.getChildId())
                .eq(ScreenSession::getDeviceType,row.getDeviceType()).eq(ScreenSession::getUsageType,row.getUsageType())
                .eq(ScreenSession::getIsBackgroundScreen,row.getIsBackgroundScreen()).eq(ScreenSession::getStatus,"ACTIVE")
                .ne(row.getId()!=null,ScreenSession::getId,row.getId()).lt(ScreenSession::getStartUtc,row.getEndUtc()).gt(ScreenSession::getEndUtc,row.getStartUtc()));
        if(count>0)throw new BusinessException("同设备同用途的精确时段已存在重叠记录");
    }
    private void changed(long childId, LocalDate old, LocalDate date, String action, String source, long id) {
        if(old!=null&&!old.equals(date))summaries.recalculate(childId,old);
        summaries.recalculate(childId,date); audit.record(action,source,id,childId,"date="+date);
        settings.ensure(childId);alerts.evaluate(childId);
    }
    private ActivitySession activity(long id) { var row=activities.selectById(id);if(row==null)throw new ResourceNotFoundException("活动记录",id);return row; }
    private ScreenSession screen(long id) { var row=screens.selectById(id);if(row==null)throw new ResourceNotFoundException("屏幕记录",id);return row; }
    private void validatePage(LocalDate from,LocalDate to,long page,long size) {
        if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询范围或分页无效");
    }
}
