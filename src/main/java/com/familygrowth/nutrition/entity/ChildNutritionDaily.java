package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_nutrition_daily")
public class ChildNutritionDaily extends BaseEntity {
    private Long childId;
    private LocalDate summaryDate;
    private BigDecimal energyKcal;
    private String calculationStatus;
    private String calculationVersion;
    private Integer foodItemCount;
    private Integer mealCount;
    private Integer supplementCount;
    private Boolean recordingComplete;
    private Boolean milkManaged;
    private BigDecimal milkMl;
    private LocalDateTime calculatedAt;
}

