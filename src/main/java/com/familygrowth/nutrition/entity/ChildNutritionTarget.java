package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_nutrition_target")
public class ChildNutritionTarget extends BaseEntity {
    private Long childId;
    private Long nutrientId;
    private ReferenceType targetType;
    private BigDecimal targetValue;
    private LocalDate validFrom;
    private LocalDate validTo;
    private String reason;
}

