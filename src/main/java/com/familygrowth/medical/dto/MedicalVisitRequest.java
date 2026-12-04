package com.familygrowth.medical.dto;
import com.familygrowth.medical.enums.*;
import jakarta.validation.constraints.*;
import java.time.*;
public record MedicalVisitRequest(Long healthEpisodeId,@NotNull LocalDate visitDate,
 LocalDateTime visitStartedAt,LocalDateTime visitEndedAt,@NotNull VisitType visitType,
 @NotBlank @Size(max=200) String hospitalName,@Size(max=100) String hospitalCode,
 @NotBlank @Size(max=200) String departmentName,@Size(max=100) String departmentCode,
 @Size(max=100) String doctorName,@NotBlank @Size(max=2000) String visitReason,
 @Size(max=4000) String chiefComplaint,@Size(max=4000) String visitSummary,
 @Size(max=100) String medicalRecordNumber,@NotNull VisitStatus visitStatus) {}

