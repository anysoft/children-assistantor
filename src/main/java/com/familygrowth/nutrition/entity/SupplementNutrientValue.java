package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("supplement_nutrient_value")
public class SupplementNutrientValue extends BaseEntity {
    private Long supplementProductId;
    private Long nutrientId;
    private BigDecimal amountPerServing;
    private String unit;
    private BigDecimal labelValue;
    private String labelUnit;
    private DataQuality dataQuality;
}

