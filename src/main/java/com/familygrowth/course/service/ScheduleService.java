package com.familygrowth.course.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.course.dto.ScheduleRequest;
import com.familygrowth.course.entity.*;
import com.familygrowth.course.mapper.*;
import com.familygrowth.course.vo.ScheduleView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.time.*;
import com.familygrowth.course.enums.CourseType;
import java.util.*;
import com.familygrowth.member.enums.ChildAction;import com.familygrowth.member.service.ChildPermissionService;import com.familygrowth.system.audit.service.AuditService;
@Service @RequiredArgsConstructor
public class ScheduleService {
    private final MainlandHolidays holidays;
    private final CourseScheduleMapper mapper; private final CourseService courseService; private final CourseMapper courseMapper; private final ChildPermissionService permissions; private final AuditService audit;
    @Transactional public ScheduleView create(long courseId, ScheduleRequest r) { Course c=courseService.get(courseId); permissions.require(c.getChildId(),ChildAction.MANAGE_COURSE); validate(r,null,c.getChildId()); CourseSchedule s=new CourseSchedule(); s.setCourseId(courseId); s.setChildId(c.getChildId()); copy(r,s); mapper.insert(s); audit.record("CREATE","COURSE_SCHEDULE",s.getId(),s.getChildId(),"courseId="+courseId); return ScheduleView.of(s,c); }
    @Transactional public ScheduleView update(long id, ScheduleRequest r) { CourseSchedule s=get(id); permissions.require(s.getChildId(),ChildAction.MANAGE_COURSE); validate(r,id,s.getChildId()); copy(r,s); mapper.updateById(s); audit.record("UPDATE","COURSE_SCHEDULE",id,s.getChildId(),"courseId="+s.getCourseId()); return ScheduleView.of(s,courseService.get(s.getCourseId())); }
    public CourseSchedule get(long id) { CourseSchedule s=mapper.selectById(id); if(s==null) throw new ResourceNotFoundException("课程安排",id); return s; }
    @Transactional public void delete(long id) { CourseSchedule s=get(id); permissions.require(s.getChildId(),ChildAction.MANAGE_COURSE); mapper.deleteById(id); audit.record("DELETE","COURSE_SCHEDULE",id,s.getChildId(),null); }
    public List<ScheduleView> list(long childId, LocalDate date, Integer dayOfWeek) {
        permissions.require(childId,ChildAction.VIEW_COURSE);
        LocalDate effectiveDate=date;
        Integer effectiveDay=dayOfWeek;
        if(date!=null) effectiveDay=date.getDayOfWeek().getValue();
        var q=new LambdaQueryWrapper<CourseSchedule>().eq(CourseSchedule::getChildId,childId)
                .eq(effectiveDay!=null,CourseSchedule::getDayOfWeek,effectiveDay)
                .le(effectiveDate!=null,CourseSchedule::getValidFrom,effectiveDate)
                .and(effectiveDate!=null,w->w.isNull(CourseSchedule::getValidTo).or().ge(CourseSchedule::getValidTo,effectiveDate))
                .eq(CourseSchedule::getStatus,"ACTIVE").orderByAsc(CourseSchedule::getDayOfWeek).orderByAsc(CourseSchedule::getStartTime);
        var entries = views(mapper.selectList(q));
        if (!holidays.contains(date)) return entries;
        return entries.stream().filter(entry -> entry.courseType() != CourseType.SCHOOL).toList();
    }
    public boolean cancelledForHoliday(CourseSchedule schedule, LocalDate date) {
        return holidays.contains(date) && courseService.get(schedule.getCourseId()).getCourseType() == CourseType.SCHOOL;
    }
    public List<ScheduleView> today(long childId) { return list(childId,LocalDate.now(),null); }
    public List<ScheduleView> week(long childId, LocalDate weekOf) {
        LocalDate monday=(weekOf==null?LocalDate.now():weekOf).with(DayOfWeek.MONDAY); List<ScheduleView> result=new ArrayList<>();
        for(int i=0;i<7;i++) result.addAll(list(childId,monday.plusDays(i),null)); return result;
    }
    private List<ScheduleView> views(List<CourseSchedule> schedules) {
        if(schedules.isEmpty()) return List.of(); Map<Long,Course> courses=new HashMap<>();
        courseMapper.selectBatchIds(schedules.stream().map(CourseSchedule::getCourseId).distinct().toList()).forEach(c->courses.put(c.getId(),c));
        return schedules.stream().map(s->ScheduleView.of(s,courses.get(s.getCourseId()))).toList();
    }
    private void validate(ScheduleRequest r, Long excludeId, Long childId) {
        if(!r.startTime().isBefore(r.endTime())) throw new BusinessException("课程开始时间必须早于结束时间");
        if(r.validTo()!=null && r.validTo().isBefore(r.validFrom())) throw new BusinessException("有效结束日期不能早于开始日期");
        if(Boolean.TRUE.equals(r.isLastClassOfDay())) {
            var q=new LambdaQueryWrapper<CourseSchedule>().eq(CourseSchedule::getChildId,childId).eq(CourseSchedule::getDayOfWeek,r.dayOfWeek())
                    .eq(CourseSchedule::getIsLastClassOfDay,true).ne(excludeId!=null,CourseSchedule::getId,excludeId)
                    .le(r.validTo()!=null,CourseSchedule::getValidFrom,r.validTo())
                    .and(w->w.isNull(CourseSchedule::getValidTo).or().ge(CourseSchedule::getValidTo,r.validFrom()));
            if(mapper.selectCount(q)>0) throw new DataConflictException("同一儿童、星期和重叠有效期内只能有一节最后课程");
        }
    }
    private void copy(ScheduleRequest r, CourseSchedule s) { s.setDayOfWeek(r.dayOfWeek());s.setStartTime(r.startTime());s.setEndTime(r.endTime());s.setValidFrom(r.validFrom());s.setValidTo(r.validTo());s.setIsLastClassOfDay(r.isLastClassOfDay());s.setPickupRequired(r.pickupRequired());s.setSortOrder(r.sortOrder()==null?0:r.sortOrder());s.setStatus(StringUtils.hasText(r.status())?r.status():"ACTIVE"); }
}
