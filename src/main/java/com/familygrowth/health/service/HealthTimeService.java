package com.familygrowth.health.service;

import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.daily.service.ChildTimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;

/** Local input keeps its zone snapshot; ambiguous/nonexistent wall times are never guessed. */
@Service
@RequiredArgsConstructor
public class HealthTimeService {
    private final ChildTimeService childTime;
    private final ChildMapper children;
    private final Clock clock;

    public record Point(LocalDate date, String timezone, LocalDateTime local, LocalDateTime utc) {}

    public Point point(long childId, LocalDateTime input, String savedTimezone) {
        ZoneId zone = savedTimezone == null ? childTime.zone(childId) : ZoneId.of(savedTimezone);
        LocalDateTime local = input == null ? LocalDateTime.ofInstant(clock.instant(), zone) : input;
        var offsets = zone.getRules().getValidOffsets(local);
        if (offsets.size() != 1) throw new BusinessException("该本地时间不存在或有夏令时歧义，请选择明确时间");
        Instant instant = local.toInstant(offsets.getFirst());
        if (instant.isAfter(clock.instant())) throw new BusinessException("不能记录未来健康事件");
        validDate(childId, local.toLocalDate(), zone);
        return new Point(local.toLocalDate(), zone.getId(), local, LocalDateTime.ofInstant(instant, ZoneOffset.UTC));
    }

    public LocalDate date(long childId, LocalDate date, String savedTimezone) {
        ZoneId zone = savedTimezone == null ? childTime.zone(childId) : ZoneId.of(savedTimezone);
        LocalDate actual = date == null ? LocalDate.now(clock.withZone(zone)) : date;
        validDate(childId, actual, zone);
        return actual;
    }

    private void validDate(long childId, LocalDate date, ZoneId zone) {
        var child = children.selectById(childId);
        if (child == null) throw new ResourceNotFoundException("儿童", childId);
        if (date.isAfter(LocalDate.now(clock.withZone(zone)))) throw new BusinessException("不能记录未来日期");
        if (child.getBirthday() != null && date.isBefore(child.getBirthday())) throw new BusinessException("健康记录不能早于出生日期");
    }
}
