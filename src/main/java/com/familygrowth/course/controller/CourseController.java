package com.familygrowth.course.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.course.dto.*; import com.familygrowth.course.entity.Course; import com.familygrowth.course.service.*; import com.familygrowth.course.vo.ScheduleView;
import io.swagger.v3.oas.annotations.*; import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor; import org.springframework.web.bind.annotation.*;
import java.time.LocalDate; import java.util.List;
@Tag(name="Course / Schedule") @RestController @RequiredArgsConstructor
public class CourseController {
 private final CourseService courses; private final ScheduleService schedules;
 @Operation(summary="创建课程") @PostMapping("/api/v1/children/{childId}/courses") public ApiResponse<Course> create(@PathVariable long childId,@Valid @RequestBody CourseRequest r){return ApiResponse.success(courses.create(childId,r));}
 @Operation(summary="合并课程并保留课表引用") @PostMapping("/api/v1/children/{childId}/courses/{sourceId}/merge/{targetId}") public ApiResponse<Course> merge(@PathVariable long childId,@PathVariable long sourceId,@PathVariable long targetId){return ApiResponse.success(courses.merge(childId,sourceId,targetId));}
 @Operation(summary="修改课程") @PutMapping("/api/v1/courses/{id}") public ApiResponse<Course> update(@PathVariable long id,@Valid @RequestBody CourseRequest r){return ApiResponse.success(courses.update(id,r));}
 @Operation(summary="删除课程") @DeleteMapping("/api/v1/courses/{id}") public ApiResponse<Void> delete(@PathVariable long id){courses.delete(id);return ApiResponse.success();}
 @Operation(summary="儿童课程列表") @GetMapping("/api/v1/children/{childId}/courses") public ApiResponse<List<Course>> list(@PathVariable long childId){return ApiResponse.success(courses.list(childId));}
 @Operation(summary="创建课程安排") @PostMapping("/api/v1/courses/{courseId}/schedules") public ApiResponse<ScheduleView> createSchedule(@PathVariable long courseId,@Valid @RequestBody ScheduleRequest r){return ApiResponse.success(schedules.create(courseId,r));}
 @Operation(summary="修改课程安排") @PutMapping("/api/v1/course-schedules/{id}") public ApiResponse<ScheduleView> updateSchedule(@PathVariable long id,@Valid @RequestBody ScheduleRequest r){return ApiResponse.success(schedules.update(id,r));}
 @Operation(summary="删除课程安排") @DeleteMapping("/api/v1/course-schedules/{id}") public ApiResponse<Void> deleteSchedule(@PathVariable long id){schedules.delete(id);return ApiResponse.success();}
 @Operation(summary="查询课程安排") @GetMapping("/api/v1/children/{childId}/course-schedules") public ApiResponse<List<ScheduleView>> schedules(@PathVariable long childId,@RequestParam(required=false) LocalDate date,@RequestParam(required=false) Integer dayOfWeek){return ApiResponse.success(schedules.list(childId,date,dayOfWeek));}
 @Operation(summary="今日课表") @GetMapping("/api/v1/children/{childId}/course-schedules/today") public ApiResponse<List<ScheduleView>> today(@PathVariable long childId){return ApiResponse.success(schedules.today(childId));}
 @Operation(summary="指定周课表") @GetMapping("/api/v1/children/{childId}/course-schedules/week") public ApiResponse<List<ScheduleView>> week(@PathVariable long childId,@RequestParam(required=false) LocalDate weekOf){return ApiResponse.success(schedules.week(childId,weekOf));}
}
