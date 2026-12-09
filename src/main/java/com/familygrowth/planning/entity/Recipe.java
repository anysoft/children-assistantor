package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("recipe") public class Recipe extends BaseEntity {
 private Boolean ingredientsComplete;
 private Boolean breakfast;
 private Boolean mainMeal;
 private Boolean school;
 private Boolean home;
 private String recipeCode;
 private String nameCn;
 private String nameEn;
 private RecipeType recipeType;
 private String description;
 private String instructions;
 private Integer prepMinutes;
 private Integer cookMinutes;
 private RecipeDifficulty difficulty;
 private BigDecimal servingCount;
 private String sourceType;
 private String sourceReference;
 private Long ownerUserId;
 private RecipeVisibility visibility;
 private Boolean verified;
}
