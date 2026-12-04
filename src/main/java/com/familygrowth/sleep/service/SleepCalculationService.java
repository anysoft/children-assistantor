package com.familygrowth.sleep.service;

import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.enums.SleepDataQuality;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.math.*;
import java.time.*;
import java.util.*;

/** Computes from recorded local times and the immutable event timezone, never server time. */
@Service
public class SleepCalculationService {
    private final int maxSessionMinutes;
    public SleepCalculationService(@Value("${children-assistantor.sleep.max-session-minutes:1440}") int maxSessionMinutes) {
        if (maxSessionMinutes <= 0 || maxSessionMinutes >= 4320) throw new IllegalArgumentException("Sleep maximum must be positive and below 72 hours");
        this.maxSessionMinutes = maxSessionMinutes;
    }

    public Instant instant(LocalDateTime time, ZoneId zone) {
        var offsets = zone.getRules().getValidOffsets(time);
        if (offsets.size() != 1) throw new BusinessException("时间处于夏令时跳跃或重复区间，请确认记录时间");
        return time.toInstant(offsets.getFirst());
    }

    public void recalculateSession(SleepSession session, List<SleepAwakening> awakenings) {
        if (session.getSleepType() == null || session.getSleepOnsetAt() == null || session.getWakeUpAt() == null)
            throw new BusinessException("类型、入睡时间和醒来时间不能为空");
        ZoneId zone;
        try { zone = ZoneId.of(session.getTimezone()); }
        catch (RuntimeException e) { throw new BusinessException("睡眠时区无效"); }
        Instant onset = instant(session.getSleepOnsetAt(), zone), wake = instant(session.getWakeUpAt(), zone);
        long seconds = Duration.between(onset, wake).getSeconds();
        if (seconds < 60 || seconds > maxSessionMinutes * 60L) throw new BusinessException("睡眠时段必须至少一分钟，且不超过配置上限");
        Instant bed = optional(session.getBedTime(), zone), attempt = optional(session.getSleepAttemptAt(), zone), out = optional(session.getOutOfBedAt(), zone);
        if ((bed != null && bed.isAfter(onset)) || (attempt != null && attempt.isAfter(onset))
                || (bed != null && attempt != null && bed.isAfter(attempt)) || (out != null && out.isBefore(wake)))
            throw new BusinessException("上床、尝试入睡、入睡、醒来和起床时间顺序无效");
        if (bed != null && Duration.between(bed, wake).toMinutes() > maxSessionMinutes
                || out != null && Duration.between(onset, out).toMinutes() > maxSessionMinutes
                || attempt != null && Duration.between(attempt,onset).toMinutes() > maxSessionMinutes
                || bed != null && out != null && Duration.between(bed,out).toMinutes() > maxSessionMinutes)
            throw new BusinessException("卧床时间超出配置上限");
        var precise = new ArrayList<Instant[]>();
        long awakeSeconds = 0;
        for (var awakening : awakenings) {
            boolean hasStart = awakening.getAwakenedAt() != null, hasEnd = awakening.getBackToSleepAt() != null;
            if (hasStart != hasEnd) throw new BusinessException("精确夜醒需要同时填写醒来和再次入睡时间；仅知道时长时请留空两个时间");
            if (hasStart) {
                Instant start = instant(awakening.getAwakenedAt(), zone), end = instant(awakening.getBackToSleepAt(), zone);
                long duration = Duration.between(start, end).getSeconds();
                if (start.isBefore(onset) || end.isAfter(wake) || duration < 60) throw new BusinessException("夜醒必须位于睡眠时段内且至少一分钟");
                precise.add(new Instant[]{start,end});
                awakening.setDurationMinutes(Math.toIntExact(duration / 60));
                awakening.setDataQuality(SleepDataQuality.USER_REPORTED);
                awakeSeconds += duration;
            } else {
                Integer minutes = awakening.getDurationMinutes();
                if (minutes == null || minutes <= 0 || minutes > maxSessionMinutes) throw new BusinessException("估算夜醒时长必须为有效正整数");
                awakening.setDataQuality(SleepDataQuality.ESTIMATED);
                awakeSeconds += minutes * 60L;
            }
        }
        precise.sort(Comparator.comparing(range -> range[0]));
        for (int i = 1; i < precise.size(); i++)
            if (precise.get(i)[0].isBefore(precise.get(i-1)[1])) throw new BusinessException("夜醒时段不能重叠");
        if (awakeSeconds > seconds) throw new BusinessException("夜醒总时长不能超过睡眠时段");
        session.setSleepDate(session.getSleepOnsetAt().toLocalDate());
        session.setOnsetUtc(LocalDateTime.ofInstant(onset, ZoneOffset.UTC));
        session.setWakeUtc(LocalDateTime.ofInstant(wake, ZoneOffset.UTC));
        session.setCalculatedSleepMinutes(Math.toIntExact((seconds-awakeSeconds)/60));
        session.setAwakeMinutes(Math.toIntExact(awakeSeconds/60));
        session.setAwakeningCount(awakenings.size());
        session.setSleepLatencyMinutes(attempt == null ? null : Math.toIntExact(Duration.between(attempt,onset).toMinutes()));
        session.setTimeInBedMinutes(bed == null || out == null ? null : Math.toIntExact(Duration.between(bed,out).toMinutes()));
        session.setSleepEfficiencyPercent(bed == null || out == null ? null : BigDecimal.valueOf(seconds-awakeSeconds)
                .multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(Duration.between(bed,out).getSeconds()),2,RoundingMode.HALF_UP));
    }

    private Instant optional(LocalDateTime value, ZoneId zone) { return value == null ? null : instant(value,zone); }
}
