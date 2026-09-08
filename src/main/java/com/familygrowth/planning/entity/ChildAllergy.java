package com.familygrowth.planning.entity;
import com.baomidou.mybatisplus.annotation.*;import com.familygrowth.common.entity.BaseEntity;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import com.familygrowth.nutrition.enums.MealType;import lombok.*;import java.math.BigDecimal;import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_allergy") public class ChildAllergy extends BaseEntity {
 private Long childId;
 private Long allergenId;
 private AllergyStatus allergyStatus;
 private SeverityLevel severityLevel;
 private DiagnosisSource diagnosisSource;
 private LocalDate diagnosedAt;
 private AvoidanceLevel avoidanceLevel;
 private String medicalNote;
}
