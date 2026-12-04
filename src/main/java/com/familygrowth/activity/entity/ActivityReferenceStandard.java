package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity_reference_standard")
public class ActivityReferenceStandard extends BaseEntity {
    private String standardCode;
    private String standardVersion;
    private String name;
    private String source;
    private LocalDate retrievedAt;
    private String note;
}

