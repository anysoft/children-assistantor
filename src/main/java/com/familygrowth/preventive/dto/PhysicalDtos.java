package com.familygrowth.preventive.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import com.familygrowth.growth.dto.GrowthRecordRequest;
import com.familygrowth.growth.entity.GrowthRecord;
import com.familygrowth.preventive.dto.VaccineDtos.RecordSource;
public final class PhysicalDtos {
 private PhysicalDtos() {}
 public enum ExamType { CHILD_HEALTH_CHECK,SCHOOL_PHYSICAL,HOSPITAL_PHYSICAL,COMMUNITY_SCREENING,OTHER }
 public enum ValueType { NUMERIC,TEXT,BOOLEAN }
 public enum ResultFlag { NOT_RECORDED,NORMAL,ABNORMAL,OTHER }
 public record Request(@NotNull LocalDate examDate,@NotNull ExamType examType,
  @Size(max=200) String institutionName,@Size(max=100) String doctorName,@Positive Long medicalVisitId,
  @Size(max=2000) String overallResult,@Size(max=2000) String recommendation,LocalDate nextExamDate,
  @Positive Long growthRecordId,@Valid GrowthRecordRequest growth,
  @Positive Long visionExamId,@Valid VisionDtos.ExamRequest vision,@NotNull RecordSource recordSource) {}
 public record Exam(long id,long childId,LocalDate examDate,String timezone,String examType,String institutionName,
  String doctorName,Long medicalVisitId,String overallResult,String recommendation,LocalDate nextExamDate,
  Long growthRecordId,Long visionExamId,String recordSource) {}
 public record DefinitionRequest(@NotBlank @Size(max=100) String metricCode,@NotBlank @Size(max=200) String nameCn,
  @Size(max=200) String nameEn,@NotBlank @Size(max=100) String category,@NotNull ValueType valueType,
  @Size(max=50) String defaultUnit,@Size(max=2000) String description,@Min(0) int sortOrder) {}
 public record Definition(long id,String metricCode,String nameCn,String nameEn,String category,String valueType,
  String defaultUnit,String description,int sortOrder) {}
 public record MetricRequest(@Positive long metricDefinitionId,@Digits(integer=10,fraction=4) BigDecimal numericValue,
  @Size(max=2000) String textValue,Boolean booleanValue,@Size(max=50) String unit,
  @Size(max=1000) String referenceRangeText,@NotNull ResultFlag resultFlag,@Size(max=2000) String remark) {}
 public record Metric(long id,long physicalExamId,long metricDefinitionId,BigDecimal numericValue,String textValue,
  Boolean booleanValue,String unit,String referenceRangeText,String resultFlag,String remark) {}
 public record Detail(Exam exam,GrowthRecord growth,VisionDtos.Detail vision,List<Metric> metrics) {}
}
