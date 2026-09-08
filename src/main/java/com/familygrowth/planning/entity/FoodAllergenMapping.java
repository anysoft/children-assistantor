package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("food_allergen_mapping") public class FoodAllergenMapping extends BaseEntity {
 private Long foodId;
 private Long allergenId;
 private AllergenRelationType relationType;
 private String dataSource;
 private DataQuality dataQuality;
 private String remark;
}
