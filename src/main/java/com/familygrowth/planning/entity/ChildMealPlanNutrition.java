package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_plan_nutrition") public class ChildMealPlanNutrition extends BaseEntity {
 private Long mealPlanDayId;
 private Long nutrientId;
 private BigDecimal plannedAmount;
 private BigDecimal targetAmount;
 private BigDecimal completionPercent;
 private BigDecimal coveragePercent;
 private ReferenceType referenceType;
}
