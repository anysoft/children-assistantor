package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_plan_item") public class ChildMealPlanItem extends BaseEntity {
 private Long mealPlanMealId;
 private Long recipeId;
 private Long foodId;
 private BigDecimal plannedServingAmount;
 private BigDecimal plannedGrams;
 private BigDecimal plannedMl;
 private PlanItemSource itemSource;
 private Boolean locked;
 private Integer sortOrder;
 private String remark;
 private String foodName;
 private String recipeName;
 private String sourceVersion;
}
