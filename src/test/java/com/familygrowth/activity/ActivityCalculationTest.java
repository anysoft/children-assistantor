package com.familygrowth.activity;

import com.familygrowth.activity.enums.ActivityIntensity;
import com.familygrowth.activity.service.ActivityCalculationService;
import com.familygrowth.activity.service.ActivityCalculationService.*;
import com.familygrowth.common.service.TimeIntervalMergeService;
import com.familygrowth.common.service.TimeIntervalMergeService.Interval;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class ActivityCalculationTest {
    private final TimeIntervalMergeService merger = new TimeIntervalMergeService();
    private final ActivityCalculationService calculator = new ActivityCalculationService(merger);

    private Timing exact(String start, String end) {
        return new Timing(new Interval(Instant.parse(start), Instant.parse(end)), null);
    }
    private Timing quick(int minutes) { return new Timing(null, minutes); }

    @Test void outdoorBasketballHasIndependentDimensionsWithoutDoubleCounting() {
        var summary = calculator.calculate(List.of(new Activity(quick(60), true, true, true, ActivityIntensity.MODERATE)), List.of());
        assertThat(summary.totalActivityMinutes()).isEqualTo(60);
        assertThat(summary.exerciseMinutes()).isEqualTo(60);
        assertThat(summary.mvpaMinutes()).isEqualTo(60);
        assertThat(summary.outdoorMinutes()).isEqualTo(60);
        assertThat(summary.screenMinutes()).isNull();
    }

    @Test void lightFreePlayIsNotStructuredExerciseOrMvpa() {
        var summary = calculator.calculate(List.of(new Activity(quick(60), false, true, false, ActivityIntensity.LIGHT)), List.of());
        assertThat(summary.outdoorMinutes()).isEqualTo(60);
        assertThat(summary.exerciseMinutes()).isZero();
        assertThat(summary.mvpaMinutes()).isZero();
    }

    @Test void durationsWithoutTimesAreSummedWithExplicitUncertainty() {
        var summary = calculator.calculate(List.of(
                new Activity(quick(60), true, true, true, ActivityIntensity.MODERATE),
                new Activity(quick(30), true, false, false, ActivityIntensity.MODERATE)),
                List.of(new Screen(quick(30), false, false), new Screen(quick(20), false, false)));
        assertThat(summary.exerciseMinutes()).isEqualTo(90);
        assertThat(summary.screenMinutes()).isEqualTo(50);
        assertThat(summary.activityContainsEstimates()).isTrue();
        assertThat(summary.screenContainsEstimates()).isTrue();
    }

    @Test void overlappingScreensUnionAcrossDevicesAndLearningStillCounts() {
        var summary = calculator.calculate(List.of(), List.of(
                new Screen(exact("2026-09-08T10:00:00Z", "2026-09-08T10:30:00Z"), false, false),
                new Screen(exact("2026-09-08T10:20:00Z", "2026-09-08T10:40:00Z"), true, false)));
        assertThat(summary.screenMinutes()).isEqualTo(40);
        assertThat(summary.educationalScreenMinutes()).isEqualTo(20);
        assertThat(summary.screenContainsEstimates()).isFalse();
    }

    @Test void backgroundDoesNotProveZeroActiveScreenTime() {
        var summary = calculator.calculate(List.of(), List.of(new Screen(quick(60), false, true)));
        assertThat(summary.backgroundScreenMinutes()).isEqualTo(60);
        assertThat(summary.screenMinutes()).isNull();
        assertThat(summary.educationalScreenMinutes()).isNull();
    }

    @Test void learningCountsAndBackgroundNeverInflatesActiveTotal() {
        var summary = calculator.calculate(List.of(), List.of(new Screen(quick(40), true, false), new Screen(quick(60), false, true)));
        assertThat(summary.screenMinutes()).isEqualTo(40);
        assertThat(summary.educationalScreenMinutes()).isEqualTo(40);
        assertThat(summary.backgroundScreenMinutes()).isEqualTo(60);
    }

    @Test void emptyDomainsStayUnrecorded() {
        var summary = calculator.calculate(List.of(), List.of());
        assertThat(summary.totalActivityMinutes()).isNull();
        assertThat(summary.screenMinutes()).isNull();
        assertThat(summary.activitySessionCount()).isZero();
    }

    @Test void mergeHandlesNestedDuplicateAdjacentUnsortedIntervalsWithoutMutatingInput() {
        var one = exact("2026-09-08T10:00:00Z", "2026-09-08T10:30:00Z").interval();
        var nested = exact("2026-09-08T10:10:00Z", "2026-09-08T10:20:00Z").interval();
        var adjacent = exact("2026-09-08T10:30:00Z", "2026-09-08T10:40:00Z").interval();
        var input = List.of(adjacent, one, nested, one);
        assertThat(merger.totalMinutes(input)).isEqualTo(40);
        assertThat(merger.merge(input)).hasSize(1);
        assertThat(input.getFirst()).isEqualTo(adjacent);
    }

    @Test void roundsAfterUnionAndRejectsInvalidTiming() {
        assertThat(merger.totalMinutes(List.of(
                exact("2026-09-08T10:00:00Z", "2026-09-08T10:00:40Z").interval(),
                exact("2026-09-08T10:00:40Z", "2026-09-08T10:01:20Z").interval()))).isEqualTo(1);
        assertThatThrownBy(() -> new Timing(null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> quick(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Interval(Instant.EPOCH, Instant.EPOCH)).isInstanceOf(IllegalArgumentException.class);
    }
}
