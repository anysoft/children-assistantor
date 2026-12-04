package com.familygrowth.preventive.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class VaccineDtos {
    private VaccineDtos() {}
    public enum VaccineType { LIVE_ATTENUATED, INACTIVATED, SUBUNIT, CONJUGATE, TOXOID, MRNA, VECTOR, COMBINATION, OTHER }
    public enum RecordSource { PARENT_REPORTED, DOCTOR, HOSPITAL, SCHOOL, COMMUNITY, IMPORTED }
    public record DefinitionRequest(@NotBlank @Size(max=100) String vaccineCode,
            @NotBlank @Size(max=200) String nameCn, @Size(max=200) String nameEn,
            @Size(max=200) String diseaseNameCn, @NotNull VaccineType vaccineType,
            @Size(max=200) String manufacturer, @Size(max=2000) String description) {}
    public record Definition(long id, String vaccineCode, String nameCn, String nameEn,
            String diseaseNameCn, String vaccineType, String manufacturer, String description, String status) {}
    public record EntryRequest(@Positive long vaccineId, @Min(1) int doseNumber,
            @PositiveOrZero Integer recommendedAgeMinDays, @PositiveOrZero Integer recommendedAgeMaxDays,
            @PositiveOrZero Integer recommendedIntervalDays, boolean isRequired, @Size(max=2000) String notes,
            @PositiveOrZero int sortOrder) {}
    public record ImportRequest(@NotBlank @Size(max=100) String standardCode,
            @NotBlank @Size(max=200) String standardName, @NotBlank @Size(max=16) String countryCode,
            @Size(max=100) String regionCode, @NotBlank @Size(max=100) String version,
            @NotBlank @Size(max=300) String sourceName, @NotBlank @Size(max=2000) String sourceUrl,
            @NotNull LocalDate effectiveFrom, LocalDate effectiveTo,
            @AssertTrue boolean sourceVerified, @NotEmpty @Size(max=500) List<@Valid EntryRequest> entries) {}
    public record StandardRow(long id, String standardCode, String standardName, String countryCode,
            String regionCode, String version, String sourceName, String sourceUrl,
            LocalDate effectiveFrom, LocalDate effectiveTo, String status) {}
    public record EntryRow(long id, long scheduleStandardId, long vaccineId, int doseNumber,
            Integer recommendedAgeMinDays, Integer recommendedAgeMaxDays, Integer recommendedIntervalDays,
            boolean isRequired, String notes, int sortOrder) {}
    public record SettingRequest(@Positive long scheduleStandardId, boolean reminderEnabled,
            @Min(0) @Max(365) int remindDaysBefore) {}
    public record Setting(long childId, long scheduleStandardId, boolean reminderEnabled, int remindDaysBefore) {}
    public record VaccinationRequest(@Positive long vaccineId, @Positive Long scheduleEntryId,
            @Positive Integer doseNumber, @NotNull LocalDate vaccinatedAt,
            @Size(max=200) String institutionName, @Size(max=100) String doctorName,
            @Size(max=200) String manufacturer, @Size(max=200) String productName,
            @Size(max=100) String batchNumber, LocalDate expiryDate, @Size(max=100) String injectionSite,
            @Size(max=100) String administrationRoute, @NotNull RecordSource recordSource,
            @Size(max=2000) String remark) {}
    public record VaccinationRow(long id, long childId, long vaccineId, Long scheduleEntryId,
            Integer doseNumber, LocalDate vaccinatedAt, String timezone, String institutionName,
            String doctorName, String manufacturer, String productName, String batchNumber,
            LocalDate expiryDate, String injectionSite, String administrationRoute, String recordSource,
            String remark) {}
}
