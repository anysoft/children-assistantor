package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child_activity_session")
public class ActivitySession extends BaseEntity {
    private Long childId;
    private Long activityTypeId;
    private LocalDate activityDate;
    private String timezone;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime startedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime endedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime startUtc;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime endUtc;
    private Integer durationMinutes;
    private ActivityIntensity intensityLevel;
    private Boolean isExercise;
    private Boolean isOutdoor;
    private Boolean isMvpa;
    private Boolean isBoneStrengthening;
    private String activityTypeName;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String locationText;
    private String sourceType;
    private Long sourceId;
    private String externalSourceId;
    private String dataQuality;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String remark;
}
