package com.familygrowth.sleep.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.sleep.enums.*;
import lombok.*;
import java.time.*;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper=true) @TableName("child_sleep_daily")
public class SleepDaily extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long childId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDate summaryDate;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer nightSleepMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer napMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer otherSleepMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer totalSleepMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer nightSessionCount;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer napSessionCount;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer otherSessionCount;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer awakeningCount;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer awakeMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer snoringCount;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalTime bedTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalTime sleepOnsetTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalTime wakeUpTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private BigDecimal sleepLatencyMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private BigDecimal sleepEfficiencyPercent;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String calculationStatus;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String calculationVersion;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime calculatedAt;
}

