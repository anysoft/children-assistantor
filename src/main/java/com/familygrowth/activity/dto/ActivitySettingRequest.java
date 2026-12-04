package com.familygrowth.activity.dto;

import jakarta.validation.constraints.*;
import java.time.LocalTime;

public record ActivitySettingRequest(@NotNull Boolean screenReminderEnabled,@NotNull Boolean outdoorReminderEnabled,
        @NotNull Boolean trendAlertEnabled,@NotNull @Min(1) @Max(100) Integer screenWarningPercent,
        @NotNull LocalTime outdoorRemindTime) {}
