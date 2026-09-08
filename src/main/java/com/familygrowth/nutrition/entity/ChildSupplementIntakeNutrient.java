package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_supplement_intake_nutrient")
public class ChildSupplementIntakeNutrient extends BaseEntity {
    private Long intakeId;
    private Long nutrientId;
    private BigDecimal amount;
    private Long sourceSupplementNutrientId;
    private DataQuality dataQuality;
    private String calculationVersion;
}

