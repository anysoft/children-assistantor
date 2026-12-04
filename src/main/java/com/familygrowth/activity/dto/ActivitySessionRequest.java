package com.familygrowth.activity.dto;

import com.familygrowth.activity.enums.ActivityIntensity;
import jakarta.validation.constraints.*;
import java.time.*;

public record ActivitySessionRequest(@NotNull Long activityTypeId, LocalDate activityDate,
        LocalDateTime startedAt, LocalDateTime endedAt, Integer durationMinutes,
        ActivityIntensity intensityLevel, Boolean isOutdoor,
        @Size(max=255) String locationText, @Size(max=2000) String remark) {}
