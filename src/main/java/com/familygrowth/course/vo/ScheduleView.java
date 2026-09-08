package com.familygrowth.course.vo;
import com.familygrowth.course.entity.CourseSchedule;
import com.familygrowth.course.enums.CourseType;
import java.time.*;
public record ScheduleView(Long id, Long childId, Long courseId, String courseName, CourseType courseType,
        int dayOfWeek, LocalTime startTime, LocalTime endTime, LocalDate validFrom, LocalDate validTo,
        boolean lastClassOfDay, boolean pickupRequired, int sortOrder) {
    public static ScheduleView of(CourseSchedule s, com.familygrowth.course.entity.Course c) {
        return new ScheduleView(s.getId(),s.getChildId(),s.getCourseId(),c.getCourseName(),c.getCourseType(),s.getDayOfWeek(),
                s.getStartTime(),s.getEndTime(),s.getValidFrom(),s.getValidTo(),Boolean.TRUE.equals(s.getIsLastClassOfDay()),
                Boolean.TRUE.equals(s.getPickupRequired()),s.getSortOrder()==null?0:s.getSortOrder());
    }
}
