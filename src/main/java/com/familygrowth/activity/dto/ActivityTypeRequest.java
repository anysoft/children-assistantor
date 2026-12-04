package com.familygrowth.activity.dto;

import com.familygrowth.activity.enums.*;
import jakarta.validation.constraints.*;

public record ActivityTypeRequest(@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{1,63}") String activityCode,
        @NotBlank @Size(max=100) String nameCn,@Size(max=100) String nameEn,@NotNull ActivityCategory category,
        @NotNull ActivityIntensity defaultIntensity,@NotNull Boolean isExerciseDefault,@NotNull Boolean isOutdoorDefault,
        @NotNull Boolean isBoneStrengtheningDefault,@Size(max=1000) String description,
        @Pattern(regexp="[A-Za-z0-9_-]{0,100}") String icon,@Min(0) @Max(100000) Integer sortOrder,
        @NotNull @Pattern(regexp="ACTIVE|DISABLED") String status) {}
