package com.familygrowth.activity;

import com.familygrowth.activity.enums.ActivityIntensity;
import com.familygrowth.activity.service.ActivityIntensityEvaluator;
import com.familygrowth.activity.service.ActivitySessionTimeService;
import com.familygrowth.daily.service.ChildTimeService;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ActivitySessionTimeTest {
    private final ChildTimeService childTime = mock(ChildTimeService.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-09-09T00:00:00Z"), ZoneOffset.UTC);
    private final ActivitySessionTimeService service = new ActivitySessionTimeService(childTime, clock, 1440);
    private final LocalDate birthday = LocalDate.parse("2020-01-01");

    @Test void savedTimezoneDeterminesUtcAndLocalStartDateEvenAcrossMidnight() {
        var result = service.precise(1, birthday, "Asia/Shanghai",
                LocalDateTime.parse("2026-09-08T23:30"), LocalDateTime.parse("2026-09-09T00:30"));
        assertThat(result.date()).isEqualTo(LocalDate.parse("2026-09-08"));
        assertThat(result.durationMinutes()).isEqualTo(60);
        assertThat(result.interval().start()).isEqualTo(Instant.parse("2026-09-08T15:30:00Z"));
        assertThat(result.estimated()).isFalse();
        verifyNoInteractions(childTime);
    }

    @Test void newQuickSessionUsesChildZoneButNeverInventsTime() {
        when(childTime.zone(1)).thenReturn(ZoneId.of("America/Los_Angeles"));
        var result = service.quick(1, birthday, null, null, 30);
        assertThat(result.date()).isEqualTo(LocalDate.parse("2026-09-08"));
        assertThat(result.timezone()).isEqualTo("America/Los_Angeles");
        assertThat(result.interval()).isNull();
        assertThat(result.startedAt()).isNull();
        assertThat(result.endedAt()).isNull();
        assertThat(result.estimated()).isTrue();
    }

    @Test void rejectsFutureAndPreBirthRecords() {
        assertThatThrownBy(() -> service.quick(1, birthday, "UTC", LocalDate.parse("2026-09-10"), 30)).hasMessageContaining("未来");
        assertThatThrownBy(() -> service.quick(1, birthday, "UTC", LocalDate.parse("2019-12-31"), 30)).hasMessageContaining("出生");
        assertThatThrownBy(() -> service.precise(1, birthday, "UTC", LocalDateTime.parse("2026-09-09T00:00"),
                LocalDateTime.parse("2026-09-09T00:30"))).hasMessageContaining("尚未发生");
    }

    @Test void rejectsMissingReversedShortAndOverlongIntervals() {
        var start = LocalDateTime.parse("2026-09-07T12:00");
        assertThatThrownBy(() -> service.precise(1, birthday, "UTC", start, null)).hasMessageContaining("同时");
        for (var end : new LocalDateTime[]{start.minusMinutes(1), start.plusSeconds(59), start.plusMinutes(1441)}) {
            assertThatThrownBy(() -> service.precise(1, birthday, "UTC", start, end)).hasMessageContaining("上限");
        }
        assertThatThrownBy(() -> service.quick(1, birthday, "UTC", null, 0)).hasMessageContaining("正整数");
        assertThatThrownBy(() -> service.quick(1, birthday, "UTC", null, 1441)).hasMessageContaining("上限");
    }

    @Test void rejectsDstGapAndFoldInsteadOfGuessingOffset() {
        var gap = LocalDateTime.parse("2026-03-08T02:15");
        var fold = LocalDateTime.parse("2025-11-02T01:15");
        for (var start : new LocalDateTime[]{gap, fold}) {
            assertThatThrownBy(() -> service.precise(1, birthday, "America/New_York", start, start.plusHours(2)))
                    .hasMessageContaining("夏令时");
        }
    }

    @Test void intensityDerivedFromReportedValueOrTypeDefaultNotOutdoorFlag() {
        var evaluator = new ActivityIntensityEvaluator();
        assertThat(evaluator.evaluate(null, ActivityIntensity.MODERATE).mvpa()).isTrue();
        assertThat(evaluator.evaluate(ActivityIntensity.UNKNOWN, ActivityIntensity.MODERATE).mvpa()).isFalse();
        assertThat(evaluator.evaluate(ActivityIntensity.LIGHT, ActivityIntensity.VIGOROUS).mvpa()).isFalse();
        assertThat(evaluator.evaluate(ActivityIntensity.VERY_VIGOROUS, null).vigorous()).isTrue();
        assertThat(evaluator.evaluate(null, null).intensity()).isEqualTo(ActivityIntensity.UNKNOWN);
    }
}
