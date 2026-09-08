package com.familygrowth.course.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.children.service.ChildService;
import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.course.dto.CourseRequest;
import com.familygrowth.course.entity.Course;
import com.familygrowth.course.mapper.CourseMapper;
import com.familygrowth.course.mapper.CourseScheduleMapper;
import com.familygrowth.course.entity.CourseSchedule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.util.List;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
@Service @RequiredArgsConstructor
public class CourseService {
    private final CourseMapper mapper; private final CourseScheduleMapper scheduleMapper; private final ChildService childService; private final ChildPermissionService permissions; private final AuditService audit;
    @Transactional public Course create(long childId, CourseRequest r) { permissions.require(childId,ChildAction.MANAGE_COURSE); childService.get(childId); Course c=new Course(); c.setChildId(childId); copy(r,c); mapper.insert(c); audit.record("CREATE","COURSE",c.getId(),childId,"name="+c.getCourseName()); return c; }
    @Transactional public Course update(long id, CourseRequest r) { Course c=get(id); permissions.require(c.getChildId(),ChildAction.MANAGE_COURSE); copy(r,c); mapper.updateById(c); audit.record("UPDATE","COURSE",id,c.getChildId(),"name="+c.getCourseName()); return c; }
    public Course get(long id) { Course c=mapper.selectById(id); if(c==null) throw new ResourceNotFoundException("课程",id); return c; }
    public List<Course> list(long childId) { permissions.require(childId,ChildAction.VIEW_COURSE); childService.get(childId); return mapper.selectList(new LambdaQueryWrapper<Course>().eq(Course::getChildId,childId).orderByAsc(Course::getCourseName)); }
    @Transactional public void delete(long id) { Course c=get(id); permissions.require(c.getChildId(),ChildAction.MANAGE_COURSE); scheduleMapper.delete(new LambdaQueryWrapper<CourseSchedule>().eq(CourseSchedule::getCourseId,id)); mapper.deleteById(id); audit.record("DELETE","COURSE",id,c.getChildId(),"name="+c.getCourseName()); }
    private void copy(CourseRequest r, Course c) { c.setCourseName(r.courseName().trim()); c.setCourseType(r.courseType()); c.setTeacherName(r.teacherName()); c.setLocation(r.location()); c.setRemark(r.remark()); c.setStatus(StringUtils.hasText(r.status())?r.status():"ACTIVE"); }
}
