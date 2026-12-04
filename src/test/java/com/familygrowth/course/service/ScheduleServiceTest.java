package com.familygrowth.course.service;
import com.familygrowth.common.exception.*;import com.familygrowth.course.dto.ScheduleRequest;import com.familygrowth.course.entity.Course;import com.familygrowth.course.mapper.*;import com.familygrowth.member.service.ChildPermissionService;import com.familygrowth.system.audit.service.AuditService;import org.junit.jupiter.api.*;import org.mockito.*;import java.time.*;import static org.assertj.core.api.Assertions.*;import static org.mockito.ArgumentMatchers.*;import static org.mockito.Mockito.*;
class ScheduleServiceTest {@Mock MainlandHolidays holidays;@Mock CourseScheduleMapper schedules;@Mock CourseService courses;@Mock CourseMapper courseMapper;@Mock ChildPermissionService permissions;@Mock AuditService audit;@InjectMocks ScheduleService service;private Course course;@BeforeEach void init(){MockitoAnnotations.openMocks(this);course=new Course();course.setId(2L);course.setChildId(1L);course.setCourseName("英语");when(courses.get(2L)).thenReturn(course);}
 private ScheduleRequest request(LocalTime start,LocalTime end,boolean last){return new ScheduleRequest(1,start,end,LocalDate.of(2026,9,1),LocalDate.of(2026,12,31),last,true,1,"ACTIVE");}
 @Test void createsSchedule(){when(schedules.selectCount(any())).thenReturn(0L);var view=service.create(2,request(LocalTime.of(16,20),LocalTime.of(17,0),true));assertThat(view.lastClassOfDay()).isTrue();verify(schedules).insert(any(com.familygrowth.course.entity.CourseSchedule.class));}
 @Test void rejectsStartAfterEnd(){assertThatThrownBy(()->service.create(2,request(LocalTime.of(17,0),LocalTime.of(16,20),false))).isInstanceOf(BusinessException.class);}
 @Test void rejectsOverlappingLastClass(){when(schedules.selectCount(any())).thenReturn(1L);assertThatThrownBy(()->service.create(2,request(LocalTime.of(16,20),LocalTime.of(17,0),true))).isInstanceOf(DataConflictException.class);}
 @Test void holidaySkipsOnlySchoolCourses() {
     var date = LocalDate.of(2026, 10, 1);
     var slot = new com.familygrowth.course.entity.CourseSchedule();
     slot.setCourseId(2L);
     slot.setDayOfWeek(4);
     when(holidays.contains(date)).thenReturn(true);
     when(schedules.selectList(any())).thenReturn(java.util.List.of(slot));
     when(courseMapper.selectBatchIds(any())).thenReturn(java.util.List.of(course));
     course.setCourseType(com.familygrowth.course.enums.CourseType.SCHOOL);
     assertThat(service.list(1, date, null)).isEmpty();
     assertThat(service.cancelledForHoliday(slot, date)).isTrue();
     assertThat(service.list(1, null, 4)).hasSize(1);
     course.setCourseType(com.familygrowth.course.enums.CourseType.INTEREST);
     assertThat(service.list(1, date, null)).hasSize(1);
     assertThat(service.cancelledForHoliday(slot, date)).isFalse();
 }
 @Test void weekQueriesSevenDates(){when(schedules.selectList(any())).thenReturn(java.util.List.of());assertThat(service.week(1,LocalDate.of(2026,9,7))).isEmpty();verify(schedules,times(7)).selectList(any());}
}
