package com.familygrowth.growth.dto;
import com.familygrowth.growth.enums.MeasurementSource;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
public record GrowthRecordRequest(
 @NotNull LocalDate measurementDate,
 @NotNull @DecimalMin("20") @DecimalMax("250") BigDecimal heightCm,
 @NotNull @DecimalMin("0.5") @DecimalMax("300") BigDecimal weightKg,
 @DecimalMin("10") @DecimalMax("100") BigDecimal headCircumferenceCm,
 @DecimalMin("10") @DecimalMax("200") BigDecimal waistCircumferenceCm,
 @DecimalMin("0") @DecimalMax("80") BigDecimal bodyFatPercent,
 @NotNull MeasurementSource measurementSource,
 @Size(max=1000) String measurementNote) {}
