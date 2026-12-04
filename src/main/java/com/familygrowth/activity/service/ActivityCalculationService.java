package com.familygrowth.activity.service;

import com.familygrowth.activity.enums.ActivityIntensity;
import com.familygrowth.common.service.TimeIntervalMergeService;
import com.familygrowth.common.service.TimeIntervalMergeService.Interval;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Independent metric unions: outdoor exercise must never be counted twice as total activity. */
@Service
@RequiredArgsConstructor
public class ActivityCalculationService {
    private final TimeIntervalMergeService intervals;

    /** Exactly one representation: precise interval or explicitly estimated duration. */
    public record Timing(Interval interval, Integer estimatedMinutes) {
        public Timing {
            if ((interval == null) == (estimatedMinutes == null))
                throw new IllegalArgumentException("Specify interval OR estimated minutes");
            if (estimatedMinutes != null && estimatedMinutes < 0)
                throw new IllegalArgumentException("Duration cannot be negative");
        }
    }

    /** Classification comes from validated server-side type snapshots, not client MVPA flags. */
    public record Activity(Timing timing, boolean exercise, boolean outdoor,
                           boolean boneStrengthening, ActivityIntensity intensity) {
        public Activity {
            Objects.requireNonNull(timing, "timing");
            Objects.requireNonNull(intensity, "intensity");
            if(Integer.valueOf(0).equals(timing.estimatedMinutes()))throw new IllegalArgumentException("Activity duration must be positive");
        }
    }

    public record Screen(Timing timing, boolean educational, boolean background) {
        public Screen { Objects.requireNonNull(timing, "timing"); }
    }

    public record Summary(Integer totalActivityMinutes, Integer exerciseMinutes, Integer mvpaMinutes,
                          Integer vigorousMinutes, Integer outdoorMinutes, Integer boneStrengtheningMinutes,
                          Integer screenMinutes, Integer educationalScreenMinutes, Integer backgroundScreenMinutes,
                          int activitySessionCount, int screenSessionCount,
                          boolean activityContainsEstimates, boolean screenContainsEstimates) {}

    public Summary calculate(List<Activity> activities, List<Screen> screens) {
        Objects.requireNonNull(activities, "activities");
        Objects.requireNonNull(screens, "screens");
        return new Summary(
                activityMinutes(activities, a -> true),
                activityMinutes(activities, Activity::exercise),
                activityMinutes(activities, a -> a.intensity().isMvpa()),
                activityMinutes(activities, a -> a.intensity().isVigorous()),
                activityMinutes(activities, Activity::outdoor),
                activityMinutes(activities, Activity::boneStrengthening),
                screenMinutes(screens, s -> !s.background(), true),
                screenMinutes(screens, s -> !s.background() && s.educational(), true),
                screenMinutes(screens, Screen::background, false),
                activities.size(), screens.size(),
                activities.stream().anyMatch(a -> a.timing().estimatedMinutes() != null),
                screens.stream().anyMatch(s -> s.timing().estimatedMinutes() != null && s.timing().estimatedMinutes()>0));
    }

    private Integer activityMinutes(List<Activity> rows, Predicate<Activity> include) {
        return rows.isEmpty() ? null : minutes(rows.stream().filter(include).map(Activity::timing).toList());
    }

    private Integer screenMinutes(List<Screen> rows, Predicate<Screen> include, boolean needsActiveRecord) {
        // Background-only records do not establish that active screen usage was zero.
        boolean recorded = needsActiveRecord ? rows.stream().anyMatch(s -> !s.background()) : !rows.isEmpty();
        return !recorded ? null : minutes(rows.stream().filter(include).map(Screen::timing).toList());
    }

    private int minutes(List<Timing> timings) {
        int result = intervals.totalMinutes(timings.stream().map(Timing::interval).filter(Objects::nonNull).toList());
        // Unknown-time durations cannot be unioned honestly with each other or with exact intervals.
        for (var timing : timings) {
            if (timing.estimatedMinutes() != null) result = Math.addExact(result, timing.estimatedMinutes());
        }
        return result;
    }
}
