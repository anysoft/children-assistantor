package com.familygrowth.activity.service;

import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.common.service.TimeIntervalMergeService.Interval;
import com.familygrowth.daily.service.ChildTimeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.*;

/** Shared activity/screen time validation. Editing must pass the saved timezone snapshot. */
@Service
public class ActivitySessionTimeService {
    private final ChildTimeService childTime;
    private final Clock clock;
    private final int maximumMinutes;

    public ActivitySessionTimeService(ChildTimeService childTime, Clock clock,
            @Value("${children-assistantor.activity.max-session-minutes:1440}") int maximumMinutes) {
        if (maximumMinutes < 1 || maximumMinutes > 1440)
            throw new IllegalArgumentException("Activity maximum must be between 1 and 1440 minutes");
        this.childTime = childTime;
        this.clock = clock;
        this.maximumMinutes = maximumMinutes;
    }

    public record SessionTime(LocalDate date, String timezone, LocalDateTime startedAt,
                              LocalDateTime endedAt, int durationMinutes, Interval interval, boolean estimated) {}

    public SessionTime precise(long childId, LocalDate birthday, String savedTimezone,
                               LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) throw new BusinessException("精确记录必须同时提供开始和结束时间");
        ZoneId zone = zone(childId, savedTimezone);
        Instant first = instant(start, zone), last = instant(end, zone);
        long seconds = Duration.between(first, last).getSeconds();
        if (seconds < 60 || seconds > maximumMinutes * 60L)
            throw new BusinessException("记录时长必须至少一分钟，且不超过配置上限");
        if (last.isAfter(clock.instant())) throw new BusinessException("不能记录尚未发生的活动或屏幕使用");
        checkBirthday(start.toLocalDate(), birthday);
        return new SessionTime(start.toLocalDate(), zone.getId(), start, end,
                Math.toIntExact(seconds / 60), new Interval(first, last), false);
    }

    public SessionTime quick(long childId, LocalDate birthday, String savedTimezone,
                             LocalDate date, Integer durationMinutes) {
        ZoneId zone = zone(childId, savedTimezone);
        LocalDate today = LocalDate.now(clock.withZone(zone));
        LocalDate effectiveDate = date == null ? today : date;
        if (effectiveDate.isAfter(today)) throw new BusinessException("不能记录未来日期的活动或屏幕使用");
        checkBirthday(effectiveDate, birthday);
        if (durationMinutes == null || durationMinutes < 1 || durationMinutes > maximumMinutes)
            throw new BusinessException("估算时长必须为正整数，且不超过配置上限");
        return new SessionTime(effectiveDate, zone.getId(), null, null, durationMinutes, null, true);
    }

    private ZoneId zone(long childId, String savedTimezone) {
        if (savedTimezone == null) return childTime.zone(childId);
        try { return ZoneId.of(savedTimezone); }
        catch (DateTimeException e) { throw new BusinessException("记录时区无效"); }
    }

    private Instant instant(LocalDateTime time, ZoneId zone) {
        var offsets = zone.getRules().getValidOffsets(time);
        if (offsets.size() != 1) throw new BusinessException("时间处于夏令时跳跃或重复区间，请确认记录时间");
        return time.toInstant(offsets.getFirst());
    }

    private void checkBirthday(LocalDate date, LocalDate birthday) {
        if (birthday != null && date.isBefore(birthday)) throw new BusinessException("记录日期不能早于出生日期");
    }
}
