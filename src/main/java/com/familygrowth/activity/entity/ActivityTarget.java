package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child_activity_target")
public class ActivityTarget extends BaseEntity {
    private Long childId;
    private ActivityTargetType targetType;
    private Integer targetValueMinutes;
    private LocalDate validFrom;
    private LocalDate validTo;
    private String sourceType;
    private String remark;
}

