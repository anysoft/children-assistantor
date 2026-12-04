package com.familygrowth.health;

import com.familygrowth.health.entity.*;
import com.familygrowth.health.enums.*;
import com.familygrowth.health.service.HealthCalculationService;
import com.familygrowth.daily.enums.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class HealthCalculationTest {
    private final HealthCalculationService calculator = new HealthCalculationService();
    private final LocalDate day = LocalDate.of(2026,9,8);

    private SymptomRecord symptom() {
        var s = new SymptomRecord();s.setId(1L);s.setSymptomId(2L);s.setSymptomDate(day);
        s.setIsOngoing(true);s.setSeverityLevel(HealthSeverity.MILD);return s;
    }
    private TemperatureRecord temperature(long id, String value, int hour) {
        var t = new TemperatureRecord();t.setId(id);t.setTemperatureDate(day);t.setMeasuredAt(day.atTime(hour,0));
        t.setMeasuredUtc(day.atTime(hour-8,0));t.setTemperatureCelsius(new BigDecimal(value));t.setMeasurementSite(MeasurementSite.AXILLARY);return t;
    }
    private HealthCalculationService.Result calculate(LocalDate date,List<SymptomRecord> symptoms,List<SymptomObservation> changes,List<TemperatureRecord> readings) {
        return calculator.calculate(date,symptoms,changes,readings,List.of(),List.of(),List.of(),Set.of(99L));
    }

    @Test void noRecordsAreUnknownNotHealthyOrZero() {
        var result=calculate(day,List.of(),List.of(),List.of());
        assertThat(result.hasActiveSymptom()).isNull();assertThat(result.activeSymptomCount()).isNull();
        assertThat(result.hasFeverRecord()).isNull();assertThat(result.temperatureCount()).isNull();
        assertThat(result.maxTemperature()).isNull();assertThat(result.stoolCount()).isNull();
    }
    @Test void ongoingAndResolvedSymptomCoverTheirWholeDateRange() {
        var s=symptom();s.setEndedAt(day.plusDays(2).atTime(12,0));s.setIsOngoing(false);
        for(int offset=0;offset<3;offset++)assertThat(calculate(day.plusDays(offset),List.of(s),List.of(),List.of()).hasActiveSymptom()).isTrue();
        assertThat(calculate(day.minusDays(1),List.of(s),List.of(),List.of()).hasActiveSymptom()).isNull();
        assertThat(calculate(day.plusDays(3),List.of(s),List.of(),List.of()).hasActiveSymptom()).isNull();
    }
    @Test void dateOnlyNonOngoingObservationDoesNotInventLaterPersistence() {
        var s=symptom();s.setIsOngoing(false);
        assertThat(calculate(day,List.of(s),List.of(),List.of()).hasActiveSymptom()).isTrue();
        assertThat(calculate(day.plusDays(1),List.of(s),List.of(),List.of()).hasActiveSymptom()).isNull();
    }
    @Test void symptomSeverityIsHistoricalNotOverwrittenByFutureObservation() {
        var s=symptom();var worsening=new SymptomObservation();worsening.setId(10L);worsening.setSymptomRecordId(1L);
        worsening.setObservedAt(day.plusDays(1).atTime(9,0));worsening.setObservedUtc(day.plusDays(1).atTime(1,0));
        worsening.setSeverityLevel(HealthSeverity.MODERATE);worsening.setSymptomStatus(SymptomStatus.WORSENING);
        var improving=new SymptomObservation();improving.setId(11L);improving.setSymptomRecordId(1L);
        improving.setObservedAt(day.plusDays(2).atTime(9,0));improving.setObservedUtc(day.plusDays(2).atTime(1,0));improving.setSeverityLevel(HealthSeverity.MILD);
        assertThat(calculate(day,List.of(s),List.of(worsening,improving),List.of()).maxSeverity()).isEqualTo(HealthSeverity.MILD);
        assertThat(calculate(day.plusDays(1),List.of(s),List.of(worsening,improving),List.of()).maxSeverity()).isEqualTo(HealthSeverity.MODERATE);
        assertThat(calculate(day.plusDays(2),List.of(s),List.of(worsening,improving),List.of()).maxSeverity()).isEqualTo(HealthSeverity.MILD);
    }
    @Test void latestAndMaximumDifferAndDeletionRecomputesMaximum() {
        var a=temperature(1,"37.8",9);var b=temperature(2,"38.2",10);var c=temperature(3,"37.6",11);var d=temperature(4,"38.7",12);
        var result=calculate(day,List.of(),List.of(),List.of(a,b,c));
        assertThat(result.latestTemperature()).isEqualByComparingTo("37.6");assertThat(result.maxTemperature()).isEqualByComparingTo("38.2");
        assertThat(calculate(day,List.of(),List.of(),List.of(a,b,c,d)).maxTemperature()).isEqualByComparingTo("38.7");
        assertThat(calculate(day,List.of(),List.of(),List.of(a,b,c)).maxTemperature()).isEqualByComparingTo("38.2");
        assertThat(result.hasFeverRecord()).isNull(); // no unsourced clinical cutoff
    }
    @Test void onlyExplicitFeverSymptomEstablishesFeverRecordWithoutClinicalReference() {
        var s=symptom();s.setSymptomId(99L);
        assertThat(calculate(day,List.of(s),List.of(),List.of()).hasFeverRecord()).isTrue();
        s.setSymptomId(2L);assertThat(calculate(day,List.of(s),List.of(),List.of(temperature(1,"38.5",10))).hasFeverRecord()).isNull();
    }
    @Test void latestKnownFieldsAreIndependentAndBowelMissingCountsStayUnknown() {
        var a=new HealthObservation();a.setId(1L);a.setObservationDate(day);a.setObservedUtc(day.atTime(1,0));a.setAppetiteLevel(DailyLevel.LOW);
        var b=new HealthObservation();b.setId(2L);b.setObservationDate(day);b.setObservedUtc(day.atTime(2,0));b.setEnergyLevel(DailyLevel.NORMAL);
        var stool=new BowelRecord();stool.setId(3L);stool.setBowelDate(day);stool.setOccurredUtc(day.atTime(3,0));stool.setStoolType(BowelType.LOOSE);
        var result=calculator.calculate(day,List.of(),List.of(),List.of(),List.of(a,b),List.of(stool),List.of(),Set.of());
        assertThat(result.appetite()).isEqualTo(DailyLevel.LOW);assertThat(result.energy()).isEqualTo(DailyLevel.NORMAL);
        assertThat(result.stoolStatus()).isEqualTo(StoolStatus.LOOSE);assertThat(result.stoolCount()).isNull();
    }
}
