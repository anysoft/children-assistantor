package com.familygrowth.health.dto;

import com.familygrowth.health.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public record SymptomRequest(@NotNull Long symptomId,Long healthEpisodeId,LocalDate symptomDate,
        LocalDateTime startedAt,HealthSeverity severityLevel,Boolean isOngoing,
        @DecimalMin("0") @DecimalMax("10000") BigDecimal frequencyValue,@Size(max=32) String frequencyUnit,
        @Size(max=2000) String description,@Size(max=2000) String triggerNote) {}
