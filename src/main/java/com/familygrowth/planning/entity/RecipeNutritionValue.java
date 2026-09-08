package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("recipe_nutrition_value") public class RecipeNutritionValue extends BaseEntity {
 private Long recipeId;
 private Long nutrientId;
 private BigDecimal amountPerServing;
 private BigDecimal coveragePercent;
 private String calculationVersion;
 private LocalDateTime calculatedAt;
}
