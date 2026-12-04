package com.familygrowth.sleep.dto;
import jakarta.validation.constraints.*;
import java.time.*;
public record SleepTargetRequest(@Min(1) @Max(1440) Integer targetSleepMinutes,LocalTime targetBedTime,
 LocalTime targetSleepOnsetTime,LocalTime targetWakeTime,@NotNull LocalDate validFrom,LocalDate validTo,
 @Size(max=1000) String remark,boolean reminderEnabled,@Min(1) @Max(120) Integer remindBeforeMinutes) {}

