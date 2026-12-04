package com.familygrowth.health.dto;

import com.familygrowth.health.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SymptomObservationRequest(LocalDateTime observedAt,@NotNull HealthSeverity severityLevel,
        @NotNull SymptomStatus symptomStatus,@DecimalMin("0") @DecimalMax("10000") BigDecimal frequencyValue,@Size(max=2000) String note) {}
