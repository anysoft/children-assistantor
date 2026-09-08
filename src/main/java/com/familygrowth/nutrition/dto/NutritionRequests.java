package com.familygrowth.nutrition.dto;

import com.familygrowth.nutrition.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public final class NutritionRequests {
    private NutritionRequests() { }
    public record Nutrient(@NotNull Long nutrientId, @DecimalMin("0") BigDecimal amount,
            @NotBlank String unit, @NotNull NutritionBasisType basisType, @NotNull @DecimalMin(value="0", inclusive=false) BigDecimal basisAmount,
            @NotNull DataQuality dataQuality, @Size(max=1000) String dataSource) { }
    public record Serving(@NotBlank @Size(max=200) String servingName, @NotBlank @Size(max=64) String servingUnit,
            @DecimalMin(value="0",inclusive=false) BigDecimal gramsEquivalent, @DecimalMin(value="0",inclusive=false) BigDecimal mlEquivalent,
            boolean isDefault, @NotNull DataQuality dataQuality) { }
    public record Preparation(@NotNull @DecimalMin(value="0",inclusive=false) BigDecimal powderGrams,
            @NotNull @DecimalMin(value="0",inclusive=false) BigDecimal waterMl, @NotNull @DecimalMin(value="0",inclusive=false) BigDecimal preparedVolumeMl,
            @NotBlank @Size(max=1000) String ruleDescription, boolean isDefault) { }
    public record Food(@NotBlank @Size(max=64) String foodCode, @NotBlank @Size(max=200) String nameCn, @Size(max=200) String nameEn,
            @NotNull FoodCategory foodCategory, @NotNull FoodType foodType, @Size(max=200) String brandName, @Size(max=64) String barcode,
            @Size(max=1000) String description, @NotNull NutritionBasisType defaultBasisType, @NotNull @DecimalMin(value="0",inclusive=false) BigDecimal defaultBasisAmount,
            @DecimalMin(value="0",inclusive=false) @DecimalMax("100") BigDecimal ediblePortionPercent,
            @NotBlank @Size(max=1000) String dataSource, @NotBlank @Size(max=64) String dataSourceVersion, @NotBlank @Size(max=200) String versionLabel,
            boolean verified, @Pattern(regexp="ACTIVE|INACTIVE") String status,
            @NotNull @Size(max=150) List<@Valid Nutrient> nutrients, @NotNull @Size(max=30) List<@Valid Serving> servings,
            @NotNull @Size(max=10) List<@Valid Preparation> preparations) { }
    public record Item(@NotNull Long foodId, @NotNull @DecimalMin(value="0",inclusive=false) @DecimalMax("5000") BigDecimal inputAmount,
            @NotNull InputUnit inputUnit, Long servingId, Long preparationRuleId, @Size(max=1000) String remark) { }
    public record Meal(@NotNull LocalDate mealDate, @NotNull LocalTime mealTime, @NotNull MealType mealType,
            @NotBlank @Size(max=200) String title, @Size(max=1000) String remark, @Size(max=100) List<@Valid Item> items) { }
    public record SupplementNutrient(@NotNull Long nutrientId, @DecimalMin("0") BigDecimal amount, @NotBlank String unit, @NotNull DataQuality dataQuality) { }
    public record Supplement(@Size(max=200) String brandName, @NotBlank @Size(max=200) String productName, @NotNull SupplementType productType,
            @Size(max=64) String barcode, @NotBlank @Size(max=200) String servingDescription, @NotBlank @Size(max=200) String versionLabel,
            @NotBlank @Size(max=1000) String dataSource, @Pattern(regexp="ACTIVE|INACTIVE") String status, @NotNull @Size(max=100) List<@Valid SupplementNutrient> nutrients) { }
    public record Intake(@NotNull Long supplementProductId, @NotNull LocalDate intakeDate, @NotNull LocalTime intakeTime,
            @NotNull @DecimalMin(value="0",inclusive=false) @DecimalMax("100") BigDecimal servingAmount, @Size(max=1000) String remark) { }
    public record Target(@NotNull Long nutrientId, @NotNull ReferenceType targetType, @NotNull @DecimalMin(value="0",inclusive=false) BigDecimal targetValue,
            @NotNull LocalDate validFrom, LocalDate validTo, @NotBlank @Size(max=1000) String reason) { }
    public record Completeness(boolean recordingComplete) { }
}
