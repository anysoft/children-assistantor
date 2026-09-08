package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_plan_setting") public class ChildMealPlanSetting extends BaseEntity {
 private Long childId;
 private Boolean enabled;
 private Integer defaultPlanDays;
 private String targetStrategy;
 private AvoidanceLevel allergenPolicy;
 private Integer maxRecipeRepeatPerWeek;
 private Integer maxFoodRepeatPerDay;
 private Boolean preferRecentDeficitCompensation;
 private Boolean preferFavoriteFood;
 private Boolean avoidDislikedFood;
 private Integer maxPrepMinutes;
 private Integer maxCookMinutes;
}
