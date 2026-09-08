package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_item")
public class ChildMealItem extends BaseEntity {
    private Long mealId;
    private Long childId;
    private Long foodId;
    private BigDecimal inputAmount;
    private InputUnit inputUnit;
    private Long servingId;
    private Long preparationRuleId;
    private BigDecimal calculatedGrams;
    private BigDecimal calculatedMl;
    private QuantityQuality quantityQuality;
    private String foodName;
    private FoodType foodType;
    private FoodCategory foodCategory;
    private String versionLabel;
    private String dataSource;
    private String remark;
}

