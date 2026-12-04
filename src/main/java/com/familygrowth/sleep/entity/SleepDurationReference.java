package com.familygrowth.sleep.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.sleep.enums.*;
import lombok.*;
import java.time.*;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper=true) @TableName("sleep_duration_reference")
public class SleepDurationReference extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long standardId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer minAgeMonths;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer maxAgeMonthsExclusive;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer minRecommendedMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer maxRecommendedMinutes;
}

