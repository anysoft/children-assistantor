package com.familygrowth.course.dto;
import com.familygrowth.course.enums.CourseType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
@Schema(description="课程请求")
public record CourseRequest(@NotBlank @Size(max=128) String courseName, @NotNull CourseType courseType,
        @Size(max=128) String teacherName, @Size(max=255) String location, @Size(max=1000) String remark,
        @Pattern(regexp="ACTIVE|INACTIVE") String status) {}
