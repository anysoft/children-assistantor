package com.familygrowth.sleep.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.sleep.enums.*;
import lombok.*;
import java.time.*;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper=true) @TableName("child_sleep_awakening")
public class SleepAwakening extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long sleepSessionId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long childId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime awakenedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime backToSleepAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer durationMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private SleepDataQuality dataQuality;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String reason;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String remark;
}

