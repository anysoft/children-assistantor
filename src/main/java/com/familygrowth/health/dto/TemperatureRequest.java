package com.familygrowth.health.dto;

import com.familygrowth.health.enums.MeasurementSite;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

public record TemperatureRequest(Long healthEpisodeId, LocalDateTime measuredAt,
        @NotNull @DecimalMin("30.0") @DecimalMax("45.0") @Digits(integer=2,fraction=1) BigDecimal temperatureCelsius,
        @NotNull MeasurementSite measurementSite, @Size(max=100) String measurementMethod,
        @Size(max=100) String deviceName, Boolean isEstimated, @Size(max=2000) String remark) {}
