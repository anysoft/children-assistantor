package com.familygrowth.preventive.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.familygrowth.preventive.dto.VaccineDtos.RecordSource;

public final class VisionDtos {
    private VisionDtos() {}
    public enum ExamType { SCHOOL_SCREENING,HOSPITAL,CLINIC,PHYSICAL_EXAM,OTHER }
    public enum AcuityScale { DECIMAL, LOGMAR, FIVE_POINT }
    public enum Eye { RIGHT, LEFT }
    public enum Cycloplegic { YES, NO, UNKNOWN }
    public record Refraction(@NotNull Eye eye, @Digits(integer=3,fraction=3) BigDecimal sphereDiopter,
            @Digits(integer=3,fraction=3) BigDecimal cylinderDiopter,
            @Min(0) @Max(180) Integer axisDegree, @NotBlank @Size(max=100) String measurementMethod,
            @NotNull Cycloplegic cycloplegic, @Size(max=2000) String remark) {}
    public record ExamRequest(@NotNull LocalDate examDate, @NotNull ExamType examType,
            @NotNull AcuityScale acuityScale, @Size(max=200) String institutionName,
            @Size(max=100) String doctorName,
            @Digits(integer=3,fraction=3) BigDecimal uncorrectedVisualAcuityRight,
            @Digits(integer=3,fraction=3) BigDecimal uncorrectedVisualAcuityLeft,
            @Digits(integer=3,fraction=3) BigDecimal correctedVisualAcuityRight,
            @Digits(integer=3,fraction=3) BigDecimal correctedVisualAcuityLeft,
            @Positive Long medicalVisitId, @NotNull RecordSource recordSource,
            LocalDate nextFollowupDate, @Size(max=2000) String remark,
            @NotNull @Size(max=2) List<@Valid Refraction> refractions) {}
    public record Exam(long id,long childId,LocalDate examDate,String timezone,String examType,String acuityScale,
            String institutionName,String doctorName,BigDecimal uncorrectedVisualAcuityRight,
            BigDecimal uncorrectedVisualAcuityLeft,BigDecimal correctedVisualAcuityRight,
            BigDecimal correctedVisualAcuityLeft,Long medicalVisitId,String recordSource,
            LocalDate nextFollowupDate,String remark) {}
    public record RefractionRow(long id,long visionExamId,long childId,String eye,BigDecimal sphereDiopter,
            BigDecimal cylinderDiopter,Integer axisDegree,BigDecimal sphericalEquivalent,
            String measurementMethod,String cycloplegic,String remark) {}
    public record Detail(Exam exam,List<RefractionRow> refractions) {}
}
