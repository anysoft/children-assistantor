package com.familygrowth.sleep.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.sleep.enums.*;
import lombok.*;
import java.time.*;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper=true) @TableName("sleep_reference_standard")
public class SleepReferenceStandard extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String standardCode;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String standardVersion;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String name;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String source;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String note;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDate retrievedAt;
}

