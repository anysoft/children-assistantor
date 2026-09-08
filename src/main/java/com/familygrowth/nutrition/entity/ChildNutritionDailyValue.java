package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_nutrition_daily_value")
public class ChildNutritionDailyValue extends BaseEntity {
    private Long nutritionDailyId;
    private Long nutrientId;
    private BigDecimal foodAmount;
    private BigDecimal milkAmount;
    private BigDecimal supplementAmount;
    private BigDecimal totalAmount;
    private BigDecimal coveragePercent;
    private BigDecimal targetAmount;
    private BigDecimal upperLimit;
    private BigDecimal completionPercent;
    private ReferenceType referenceType;
    private Boolean customTarget;
    private Integer knownItemCount;
}

