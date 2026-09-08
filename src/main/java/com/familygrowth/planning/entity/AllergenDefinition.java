package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("allergen_definition") public class AllergenDefinition extends BaseEntity {
 private String allergenCode;
 private String nameCn;
 private String nameEn;
 private String category;
 private String description;
 private Integer sortOrder;
}
