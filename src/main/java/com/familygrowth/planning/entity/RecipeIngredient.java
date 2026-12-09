package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("recipe_ingredient") public class RecipeIngredient extends BaseEntity {
 private String ingredientRole;
 private Long recipeId;
 private Long foodId;
 private BigDecimal amount;
 private InputUnit unit;
 private Long servingId;
 private BigDecimal gramsEquivalent;
 private BigDecimal mlEquivalent;
 private Boolean isOptional;
 private Integer sortOrder;
 private String remark;
}
