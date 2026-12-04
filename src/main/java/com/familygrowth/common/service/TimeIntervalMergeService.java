package com.familygrowth.common.service;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Unions half-open UTC intervals. Inputs and their ordering are never mutated. */
@Service
public class TimeIntervalMergeService {
    public record Interval(Instant start, Instant end) {
        public Interval {
            Objects.requireNonNull(start, "start");
            Objects.requireNonNull(end, "end");
            if (!end.isAfter(start)) throw new IllegalArgumentException("Interval end must follow start");
        }
    }

    public List<Interval> merge(Collection<Interval> intervals) {
        var sorted = new ArrayList<>(Objects.requireNonNull(intervals, "intervals"));
        sorted.sort(Comparator.comparing(Interval::start).thenComparing(Interval::end));
        var result = new ArrayList<Interval>();
        for (var next : sorted) {
            if (result.isEmpty() || next.start().isAfter(result.getLast().end())) {
                result.add(next);
            } else {
                var previous = result.removeLast();
                result.add(new Interval(previous.start(), previous.end().isAfter(next.end()) ? previous.end() : next.end()));
            }
        }
        return List.copyOf(result);
    }

    public long totalSeconds(Collection<Interval> intervals) {
        long seconds = 0;
        for (var interval : merge(intervals)) {
            seconds = Math.addExact(seconds, Duration.between(interval.start(), interval.end()).getSeconds());
        }
        return seconds;
    }

    /** Round once after union, not once per submitted fragment. */
    public int totalMinutes(Collection<Interval> intervals) {
        return Math.toIntExact(totalSeconds(intervals) / 60);
    }
}
