package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("food_preparation_rule")
public class FoodPreparationRule extends BaseEntity {
    private Long foodId;
    private BigDecimal powderGrams;
    private BigDecimal waterMl;
    private BigDecimal preparedVolumeMl;
    private String ruleDescription;
    private Boolean isDefault;
}

