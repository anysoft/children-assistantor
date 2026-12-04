package com.familygrowth.development.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
public final class DevelopmentReferenceDtos {
 private DevelopmentReferenceDtos(){}
 public record PracticeTaskRequest(@NotBlank @Size(max=200) String title,@Size(max=2000) String description,@NotNull LocalDate taskDate,@NotNull java.util.UUID requestId){}
 public record DomainRequest(@NotBlank @Size(max=100) String domainCode,@NotBlank @Size(max=200) String nameCn,@Size(max=200) String nameEn,@Min(0) @Max(216) Integer applicableAgeMinMonths,@Min(0) @Max(216) Integer applicableAgeMaxMonths,@Size(max=2000) String description,@Min(0) int sortOrder){}
 public record SubjectRequest(@NotBlank @Size(max=100) String subjectCode,@NotBlank @Size(max=200) String nameCn,@Size(max=2000) String description){}
 public record MilestoneEntry(@NotBlank @Size(max=100) String milestoneCode,@NotNull @Positive Long domainId,@NotBlank @Size(max=300) String nameCn,@Size(max=300) String nameEn,@Size(max=2000) String description,@Min(0) @Max(216) int applicableAgeMinMonths,@Min(0) @Max(216) int applicableAgeMaxMonths,@Min(0) int sortOrder){}
 public record StandardImport(@NotBlank @Size(max=100) String standardCode,@NotBlank @Size(max=200) String standardName,@NotBlank @Size(max=200) String organization,@NotBlank @Size(max=100) String version,@NotBlank @Size(max=300) String sourceName,@NotBlank @Size(max=2000) String sourceUrl,@Size(max=2000) String licenseNote,LocalDate effectiveDate,@AssertTrue boolean sourceVerified,@NotEmpty @Size(max=500) List<@Valid MilestoneEntry> milestones){}
 public record SettingRequest(@Positive Long referenceStandardId,boolean remindersEnabled,boolean milestoneTimelineDefault,@Min(1) @Max(30) int minimumObservationDays,@Min(2) @Max(100) int repeatedPatternCount){}
}
