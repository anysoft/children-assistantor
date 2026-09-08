package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("nutrition_dri_reference")
public class NutritionDriReference extends BaseEntity {
    private Long standardId;
    private String gender;
    private Integer ageMinMonths;
    private Integer ageMaxMonths;
    private Long nutrientId;
    private ReferenceType referenceType;
    private BigDecimal referenceValue;
    private String unit;
    private String notes;
    private String sourceUrl;
}

