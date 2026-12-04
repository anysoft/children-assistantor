package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity_duration_reference")
public class ActivityDurationReference extends BaseEntity {
    private Long standardId;
    private Integer minAgeMonths;
    private Integer maxAgeMonthsExclusive;
    private Integer recommendedActivityMinutes;
    private Integer recommendedMvpaMinutes;
    private Integer recommendedOutdoorMinutes;
    private Integer recommendedScreenMaxMinutes;
    private String activityBasis;
    private String mvpaBasis;
    private String screenBasis;
    private String note;
}

