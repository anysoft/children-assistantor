package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("food_nutrient_value")
public class FoodNutrientValue extends BaseEntity {
    private Long foodId;
    private Long nutrientId;
    private BigDecimal amount;
    private NutritionBasisType basisType;
    private BigDecimal basisAmount;
    private DataQuality dataQuality;
    private String dataSource;
}

