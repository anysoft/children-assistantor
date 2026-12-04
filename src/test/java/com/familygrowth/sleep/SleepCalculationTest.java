package com.familygrowth.sleep;

import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.enums.*;
import com.familygrowth.sleep.service.SleepCalculationService;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class SleepCalculationTest {
    private final SleepCalculationService calculator = new SleepCalculationService(1440);
    private SleepSession night(String timezone) {
        var s = new SleepSession();s.setTimezone(timezone);s.setSleepType(SleepType.NIGHT_SLEEP);
        s.setSleepOnsetAt(LocalDateTime.parse("2026-09-08T21:00"));s.setWakeUpAt(LocalDateTime.parse("2026-09-09T06:00"));return s;
    }
    private SleepAwakening estimated(int minutes) { var a=new SleepAwakening();a.setDurationMinutes(minutes);return a; }
    @Test void midnightUsesOnsetDateAndSnapshotZone() {
        for (String zone:List.of("Asia/Shanghai","UTC")) {
            var s=night(zone);calculator.recalculateSession(s,List.of());
            assertThat(s.getCalculatedSleepMinutes()).isEqualTo(540);
            assertThat(s.getSleepDate()).isEqualTo(LocalDate.of(2026,9,8));
            assertThat(s.getOnsetUtc()).isEqualTo(zone.equals("UTC")?s.getSleepOnsetAt():s.getSleepOnsetAt().minusHours(8));
        }
    }
    @Test void estimatedAwakeningIsDeducted() {
        var s=night("Asia/Shanghai");var a=estimated(30);calculator.recalculateSession(s,List.of(a));
        assertThat(s.getCalculatedSleepMinutes()).isEqualTo(510);assertThat(s.getAwakeMinutes()).isEqualTo(30);
        assertThat(a.getDataQuality()).isEqualTo(SleepDataQuality.ESTIMATED);
    }
    @Test void napAndOptionalMeasurements() {
        var s=night("UTC");s.setSleepType(SleepType.NAP);s.setSleepOnsetAt(LocalDateTime.parse("2026-09-08T13:00"));s.setWakeUpAt(s.getSleepOnsetAt().plusMinutes(90));
        calculator.recalculateSession(s,List.of());assertThat(s.getCalculatedSleepMinutes()).isEqualTo(90);
        assertThat(s.getSleepEfficiencyPercent()).isNull();assertThat(s.getSleepLatencyMinutes()).isNull();
    }
    @Test void latencyAndEfficiencyUseIndependentRecordedTimes() {
        var s=night("UTC");s.setSleepOnsetAt(LocalDateTime.parse("2026-09-08T21:30"));s.setWakeUpAt(LocalDateTime.parse("2026-09-09T06:30"));
        s.setBedTime(LocalDateTime.parse("2026-09-08T21:00"));s.setSleepAttemptAt(s.getBedTime());s.setOutOfBedAt(LocalDateTime.parse("2026-09-09T07:00"));
        calculator.recalculateSession(s,List.of());assertThat(s.getSleepLatencyMinutes()).isEqualTo(30);
        assertThat(s.getTimeInBedMinutes()).isEqualTo(600);assertThat(s.getSleepEfficiencyPercent()).isEqualByComparingTo("90.00");
    }
    @Test void exactAwakeningRecomputesUntrustedDurationAndRejectsOverlap() {
        var s=night("UTC");var a=estimated(999);a.setAwakenedAt(LocalDateTime.parse("2026-09-09T02:00"));a.setBackToSleepAt(a.getAwakenedAt().plusMinutes(15));
        calculator.recalculateSession(s,List.of(a));assertThat(a.getDurationMinutes()).isEqualTo(15);assertThat(s.getCalculatedSleepMinutes()).isEqualTo(525);
        assertThatThrownBy(()->calculator.recalculateSession(s,List.of(a,a))).hasMessageContaining("重叠");
        a.setBackToSleepAt(s.getWakeUpAt().plusMinutes(1));assertThatThrownBy(()->calculator.recalculateSession(s,List.of(a))).hasMessageContaining("时段内");
    }
    @Test void rejectsInvalidSequenceAndExcessiveDuration() {
        var s=night("UTC");s.setWakeUpAt(s.getSleepOnsetAt().plusHours(72));
        assertThatThrownBy(()->calculator.recalculateSession(s,List.of())).hasMessageContaining("上限");
        s.setWakeUpAt(s.getSleepOnsetAt().minusHours(1));assertThatThrownBy(()->calculator.recalculateSession(s,List.of())).hasMessageContaining("一分钟");
        var valid=night("UTC");assertThatThrownBy(()->calculator.recalculateSession(valid,List.of(estimated(541)))).hasMessageContaining("总时长");
    }
    @Test void rejectsAmbiguousOrMissingDstLocalTimes() {
        assertThatThrownBy(()->calculator.instant(LocalDateTime.parse("2026-11-01T01:30"),ZoneId.of("America/New_York"))).hasMessageContaining("夏令时");
        assertThatThrownBy(()->calculator.instant(LocalDateTime.parse("2026-03-08T02:30"),ZoneId.of("America/New_York"))).hasMessageContaining("夏令时");
    }
    @Test void optionalTimesCannotCreateMultiDayBedOrLatencySpans(){
        var s=night("UTC");s.setSleepAttemptAt(s.getSleepOnsetAt().minusDays(3));
        assertThatThrownBy(()->calculator.recalculateSession(s,List.of())).hasMessageContaining("上限");
        s.setSleepAttemptAt(null);s.setBedTime(s.getSleepOnsetAt().minusHours(14));s.setOutOfBedAt(s.getWakeUpAt().plusHours(14));
        assertThatThrownBy(()->calculator.recalculateSession(s,List.of())).hasMessageContaining("上限");
    }
}
