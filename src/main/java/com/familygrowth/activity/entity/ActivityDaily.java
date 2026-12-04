package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child_activity_daily")
public class ActivityDaily extends BaseEntity {
    private Long childId;
    private LocalDate summaryDate;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer totalActivityMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer exerciseMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer mvpaMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer vigorousMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer outdoorMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer boneStrengtheningMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer screenMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer educationalScreenMinutes;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Integer backgroundScreenMinutes;
    private Integer activitySessionCount;
    private Integer screenSessionCount;
    private Boolean activityContainsEstimates;
    private Boolean screenContainsEstimates;
    private String calculationStatus;
    private String calculationVersion;
    private LocalDateTime calculatedAt;
}
