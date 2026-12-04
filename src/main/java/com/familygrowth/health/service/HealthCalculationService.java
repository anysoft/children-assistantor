package com.familygrowth.health.service;

import com.familygrowth.health.entity.*;
import com.familygrowth.health.enums.*;
import com.familygrowth.daily.enums.DailyLevel;
import com.familygrowth.daily.enums.StoolStatus;
import org.springframework.stereotype.Service;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

/** Observation summaries, not diagnosis. Callers supply records for exactly one child. */
@Service
public class HealthCalculationService {
    public record Result(Boolean hasActiveSymptom, Integer activeSymptomCount, HealthSeverity maxSeverity,
                         BigDecimal latestTemperature, LocalDateTime latestTemperatureAt, MeasurementSite latestTemperatureSite,
                         BigDecimal maxTemperature, Integer temperatureCount, Boolean hasFeverRecord,
                         DailyLevel appetite, DailyLevel energy, DailyLevel mood,
                         StoolStatus stoolStatus, Integer stoolCount, Integer openEpisodeCount) {}

    public Result calculate(LocalDate day, List<SymptomRecord> symptoms, List<SymptomObservation> changes,
                            List<TemperatureRecord> temperatures, List<HealthObservation> observations,
                            List<BowelRecord> bowels, List<HealthEpisode> episodes, Set<Long> feverDefinitionIds) {
        var active = symptoms.stream().filter(s -> overlaps(day, s.getSymptomDate(), s.getEndedAt(), s.getIsOngoing())).toList();
        HealthSeverity max = null;
        for (var symptom : active) {
            // A later observation must not rewrite an earlier day's severity.
            var latest = changes.stream().filter(o -> Objects.equals(o.getSymptomRecordId(), symptom.getId()))
                    .filter(o -> !o.getObservedAt().toLocalDate().isAfter(day))
                    .max(Comparator.comparing(SymptomObservation::getObservedUtc).thenComparing(SymptomObservation::getId));
            var severity = latest.map(SymptomObservation::getSeverityLevel).orElse(symptom.getInitialSeverityLevel()==null?symptom.getSeverityLevel():symptom.getInitialSeverityLevel());
            if (severity != null && severity != HealthSeverity.NOT_RECORDED && (max == null || severity.ordinal() > max.ordinal())) max = severity;
        }
        var readings = temperatures.stream().filter(t -> day.equals(t.getTemperatureDate())).toList();
        var latest = readings.stream().max(Comparator.comparing(TemperatureRecord::getMeasuredUtc).thenComparing(TemperatureRecord::getId)).orElse(null);
        var maximum = readings.stream().map(TemperatureRecord::getTemperatureCelsius).max(BigDecimal::compareTo).orElse(null);
        var states = observations.stream().filter(o -> day.equals(o.getObservationDate()))
                .sorted(Comparator.comparing(HealthObservation::getObservedUtc).thenComparing(HealthObservation::getId).reversed()).toList();
        var stools = bowels.stream().filter(b -> day.equals(b.getBowelDate())).toList();
        StoolStatus stool = stools.stream().filter(b -> b.getStoolType() != BowelType.UNKNOWN)
                .max(Comparator.comparing(BowelRecord::getOccurredUtc).thenComparing(BowelRecord::getId)).map(b -> stool(b.getStoolType())).orElse(null);
        // A missing count on any included bowel record means the daily count is not known.
        Integer count = stools.isEmpty() || stools.stream().anyMatch(b -> b.getCountValue() == null) ? null : stools.stream().mapToInt(BowelRecord::getCountValue).sum();
        int open = (int) episodes.stream().filter(e -> !e.getStartedAt().toLocalDate().isAfter(day))
                .filter(e -> e.getEndedAt() == null || !e.getEndedAt().toLocalDate().isBefore(day)).count();
        return new Result(active.isEmpty() ? null : true, active.isEmpty() ? null : active.size(), max,
                latest == null ? null : latest.getTemperatureCelsius(), latest == null ? null : latest.getMeasuredAt(),
                latest == null ? null : latest.getMeasurementSite(), maximum, readings.isEmpty() ? null : readings.size(),
                active.stream().anyMatch(s -> feverDefinitionIds.contains(s.getSymptomId())) ? true : null,
                level(states, HealthObservation::getAppetiteLevel), level(states, HealthObservation::getEnergyLevel),
                level(states, HealthObservation::getMoodLevel), stool, count, episodes.isEmpty() ? null : open);
    }

    /** A resolved symptom contributes on its ending date, including date-only starts. */
    public boolean overlaps(LocalDate day, LocalDate start, LocalDateTime end, Boolean ongoing) {
        if (day.isBefore(start)) return false;
        if (end != null) return !day.isAfter(end.toLocalDate());
        return Boolean.TRUE.equals(ongoing) || day.equals(start);
    }

    private DailyLevel level(List<HealthObservation> rows, java.util.function.Function<HealthObservation,DailyLevel> value) {
        return rows.stream().map(value).filter(Objects::nonNull).filter(l -> l != DailyLevel.NOT_RECORDED).findFirst().orElse(null);
    }

    private StoolStatus stool(BowelType type) {
        return switch (type) {
            case NORMAL, SOFT -> StoolStatus.NORMAL;
            case HARD, CONSTIPATED -> StoolStatus.CONSTIPATION;
            case LOOSE -> StoolStatus.LOOSE;
            case WATERY -> StoolStatus.DIARRHEA;
            case OTHER -> StoolStatus.OTHER;
            case UNKNOWN -> StoolStatus.NOT_RECORDED;
        };
    }
}
