package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child_screen_session")
public class ScreenSession extends BaseEntity {
    private Long childId;
    private LocalDate screenDate;
    private String timezone;
    private ScreenDeviceType deviceType;
    private ScreenUsageType usageType;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime startedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime endedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime startUtc;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime endUtc;
    private Integer durationMinutes;
    private Boolean isEducational;
    private Boolean isBackgroundScreen;
    private Boolean reportedZero;
    private String sourceType;
    private String externalSourceId;
    private String dataQuality;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String remark;
}
