package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_plan_meal") public class ChildMealPlanMeal extends BaseEntity {
 private Long mealPlanDayId;
 private MealType mealType;
 private LocalTime plannedTime;
 private Integer sortOrder;
 private String remark;
 private String sourceType;
 private Boolean locked;
 private LocalDateTime lockedAt;
 private Long lockedBy;
 private Long actualMealId;
}
