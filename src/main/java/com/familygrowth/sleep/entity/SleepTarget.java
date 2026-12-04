package com.familygrowth.sleep.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.sleep.enums.*;
import lombok.*;
import java.time.*;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper=true) @TableName("child_sleep_target")
public class SleepTarget extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long childId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer targetSleepMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer remindBeforeMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalTime targetBedTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalTime targetSleepOnsetTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalTime targetWakeTime;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDate validFrom;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDate validTo;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String sourceType;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String remark;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Boolean reminderEnabled;
}

