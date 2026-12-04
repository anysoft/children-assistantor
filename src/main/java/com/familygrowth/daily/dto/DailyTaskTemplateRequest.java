package com.familygrowth.daily.dto;

import com.familygrowth.daily.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public record DailyTaskTemplateRequest(
        @NotNull DailyTaskType taskType, @NotBlank @Size(max=128) String title, @Size(max=500) String description,
        @DecimalMin("0") BigDecimal targetValue, @Size(max=32) String targetUnit,
        @NotBlank @Pattern(regexp="[1-7](,[1-7])*") String daysOfWeek, @NotNull LocalDate startDate, LocalDate endDate,
        Boolean enabled, @Min(0) Integer sortOrder, Boolean reminderEnabled, LocalTime reminderTime,
        TaskComparisonType comparisonType) {
    public DailyTaskTemplateRequest(DailyTaskType taskType,String title,String description,BigDecimal targetValue,String targetUnit,
            String daysOfWeek,LocalDate startDate,LocalDate endDate,Boolean enabled,Integer sortOrder,Boolean reminderEnabled,LocalTime reminderTime) {
        this(taskType,title,description,targetValue,targetUnit,daysOfWeek,startDate,endDate,enabled,sortOrder,reminderEnabled,reminderTime,null);
    }
}
