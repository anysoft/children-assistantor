package com.familygrowth.course.dto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.*;
@Schema(description="每周课程安排")
public record ScheduleRequest(@Min(1) @Max(7) int dayOfWeek, @NotNull LocalTime startTime, @NotNull LocalTime endTime,
        @NotNull LocalDate validFrom, LocalDate validTo, @NotNull Boolean isLastClassOfDay,
        @NotNull Boolean pickupRequired, @Min(0) Integer sortOrder, @Pattern(regexp="ACTIVE|INACTIVE") String status) {}
