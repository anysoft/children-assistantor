package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_allergy_reaction") public class ChildAllergyReaction extends BaseEntity {
 private Long childId;
 private LocalDateTime eventAt;
 private Long foodId;
 private Long mealId;
 private Long allergenId;
 private String suspectedFoodText;
 private String symptomSummary;
 private SeverityLevel severityLevel;
 private String treatmentNote;
 private Boolean medicalVisitRequired;
 private String remark;
}
