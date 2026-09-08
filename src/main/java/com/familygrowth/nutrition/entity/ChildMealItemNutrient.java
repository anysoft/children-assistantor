package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_item_nutrient")
public class ChildMealItemNutrient extends BaseEntity {
    private Long mealItemId;
    private Long nutrientId;
    private BigDecimal amount;
    private Long sourceFoodNutrientId;
    private DataQuality dataQuality;
    private String calculationVersion;
}

