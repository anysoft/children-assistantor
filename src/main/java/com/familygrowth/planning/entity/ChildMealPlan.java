package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_plan") public class ChildMealPlan extends BaseEntity {
 private Long childId;
 private PlanType planType;
 private LocalDate startDate;
 private LocalDate endDate;
 private PlanStatus planStatus;
 private GenerationType generationType;
 private String nutritionStandardCode;
 private LocalDate basedOnStartDate;
 private LocalDate basedOnEndDate;
 private Integer version;
 private String generationExplanation;
 private String validationWarnings;
 private String remark;
}
