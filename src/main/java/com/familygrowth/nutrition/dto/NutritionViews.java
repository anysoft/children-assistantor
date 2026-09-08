package com.familygrowth.nutrition.dto;

import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class NutritionViews {
    private NutritionViews() { }
    public record NutrientView(Long nutrientId,String code,String name,String unit,BigDecimal actual,BigDecimal foodAmount,BigDecimal milkAmount,
            BigDecimal supplementAmount,BigDecimal target,BigDecimal completion,BigDecimal coverage,ReferenceType referenceType,
            BigDecimal upperLimit,boolean customTarget,String sourceUrl,boolean validDay) { }
    public record Day(LocalDate date,boolean recordingComplete,int foodItemCount,int supplementCount,BigDecimal milkMl,
            List<NutrientView> nutrients,Map<FoodCategory,Long> foodDiversity) { }
    public record WeekNutrient(String code,String name,String unit,BigDecimal averageActual,BigDecimal averageTarget,BigDecimal averageCompletion,
            int validDays,BigDecimal coverage,long belowTargetDays,long aboveUlDays) { }
    public record Week(LocalDate from,LocalDate to,List<Day> days,List<WeekNutrient> nutrients,Map<FoodCategory,Long> foodDiversityDays) { }
    public record ItemView(ChildMealItem item,List<ChildMealItemNutrient> nutrients) { }
    public record MealView(ChildMealRecord meal,List<ItemView> items,BigDecimal totalEnergy,BigDecimal totalWeight,BigDecimal energyDensity,boolean estimated) { }
    public record IntakeView(ChildSupplementIntake intake,List<ChildSupplementIntakeNutrient> nutrients) { }
}
