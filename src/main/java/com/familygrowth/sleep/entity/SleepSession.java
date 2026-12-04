package com.familygrowth.sleep.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.sleep.enums.*;
import lombok.*;
import java.time.*;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper=true) @TableName("child_sleep_session")
public class SleepSession extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long childId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String timezone;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String externalSourceId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String remark;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private SleepType sleepType;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDate sleepDate;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime bedTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime sleepAttemptAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime sleepOnsetAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime wakeUpAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime outOfBedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime onsetUtc;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime wakeUtc;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer calculatedSleepMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer timeInBedMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer sleepLatencyMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer awakeMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer awakeningCount;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private BigDecimal sleepEfficiencyPercent;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private SleepQuality sleepQuality;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private FallAsleepDifficulty fallAsleepDifficulty;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private WakeMood wakeMood;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Observation nightmare;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Observation snoring;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private SleepDataSource dataSource;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private SleepDataQuality dataQuality;
}

