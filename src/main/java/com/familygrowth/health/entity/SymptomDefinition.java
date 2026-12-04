package com.familygrowth.health.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.health.enums.*;
import com.familygrowth.daily.enums.DailyLevel;
import com.familygrowth.daily.enums.StoolStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper=true)
@TableName("symptom_definition")
public class SymptomDefinition extends BaseEntity {
    private String symptomCode;
    private String nameCn;
    private String nameEn;
    private String description;
    private String icon;
    private SymptomCategory category;
    private Boolean supportsSeverity;
    private Boolean supportsFrequency;
    private Boolean supportsDuration;
    private Integer sortOrder;
}
