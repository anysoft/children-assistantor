package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_plan_day") public class ChildMealPlanDay extends BaseEntity {
 private Long mealPlanId;
 private LocalDate planDate;
 private BigDecimal targetEnergyKcal;
 private BigDecimal nutritionScore;
}
