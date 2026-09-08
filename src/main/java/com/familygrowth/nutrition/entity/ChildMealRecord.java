package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_meal_record")
public class ChildMealRecord extends BaseEntity {
    private Long childId;
    private LocalDate mealDate;
    private LocalTime mealTime;
    private MealType mealType;
    private String title;
    private String remark;
}

