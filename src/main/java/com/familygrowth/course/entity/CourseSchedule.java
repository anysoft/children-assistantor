package com.familygrowth.course.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import lombok.*;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("course_schedule")
public class CourseSchedule extends BaseEntity {
    private Long childId; private Long courseId; private Integer dayOfWeek;
    private LocalTime startTime; private LocalTime endTime; private LocalDate validFrom; private LocalDate validTo;
    private Boolean isLastClassOfDay; private Boolean pickupRequired; private Integer sortOrder;
}
