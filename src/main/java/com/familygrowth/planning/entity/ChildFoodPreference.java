package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_food_preference") public class ChildFoodPreference extends BaseEntity {
 private Long childId;
 private Long foodId;
 private FoodCategory foodCategory;
 private PreferenceType preferenceType;
 private Integer preferenceLevel;
 private String remark;
}
