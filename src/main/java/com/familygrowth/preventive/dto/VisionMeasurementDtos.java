package com.familygrowth.preventive.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.familygrowth.preventive.dto.VaccineDtos.RecordSource;

public final class VisionMeasurementDtos {
    private VisionMeasurementDtos() {}
    public record AxialRequest(@Positive Long visionExamId,@NotNull LocalDate measuredAt,
            @Positive @Digits(integer=3,fraction=3) BigDecimal rightEyeMm,
            @Positive @Digits(integer=3,fraction=3) BigDecimal leftEyeMm,
            @Size(max=200) String deviceName,@Size(max=200) String institutionName,
            @NotNull RecordSource recordSource,@Size(max=2000) String remark) {}
    public record Axial(long id,long childId,Long visionExamId,LocalDate measuredAt,String timezone,
            BigDecimal rightEyeMm,BigDecimal leftEyeMm,String deviceName,String institutionName,String recordSource,String remark) {}
    public record PrescriptionRequest(@Positive Long visionExamId,@NotNull LocalDate prescribedAt,
            @Digits(integer=3,fraction=3) BigDecimal rightSphere,@Digits(integer=3,fraction=3) BigDecimal rightCylinder,
            @Min(0) @Max(180) Integer rightAxis,@Digits(integer=3,fraction=3) BigDecimal leftSphere,
            @Digits(integer=3,fraction=3) BigDecimal leftCylinder,@Min(0) @Max(180) Integer leftAxis,
            @Positive @Digits(integer=3,fraction=3) BigDecimal pdMm,LocalDate validFrom,LocalDate validTo,
            @Size(max=200) String institutionName,@NotNull RecordSource recordSource,@Size(max=2000) String remark) {}
    public record Prescription(long id,long childId,Long visionExamId,LocalDate prescribedAt,String timezone,
            BigDecimal rightSphere,BigDecimal rightCylinder,Integer rightAxis,BigDecimal leftSphere,
            BigDecimal leftCylinder,Integer leftAxis,BigDecimal pdMm,LocalDate validFrom,LocalDate validTo,
            String institutionName,String recordSource,String remark) {}
}
