package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity_type_definition")
public class ActivityTypeDefinition extends BaseEntity {
    private String activityCode;
    private String nameCn;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String nameEn;
    private String category;
    private ActivityIntensity defaultIntensity;
    private Boolean isExerciseDefault;
    private Boolean isOutdoorDefault;
    private Boolean isMvpaDefault;
    private Boolean isBoneStrengtheningDefault;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String description;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String icon;
    private Integer sortOrder;
}
