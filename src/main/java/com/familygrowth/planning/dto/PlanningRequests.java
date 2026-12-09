package com.familygrowth.planning.dto;
import com.familygrowth.nutrition.enums.MealType;import com.familygrowth.nutrition.enums.*;import com.familygrowth.planning.enums.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.math.*;import java.time.*;import java.util.*;
public final class PlanningRequests{private PlanningRequests(){}
 public record Allergen(@NotBlank@Size(max=64)String allergenCode,@NotBlank@Size(max=500)String nameCn,@Size(max=500)String nameEn,@Size(max=64)String category,@Size(max=2000)String description,@Min(0)Integer sortOrder,String status){}
 public record Allergy(@NotNull Long allergenId,@NotNull AllergyStatus allergyStatus,@NotNull SeverityLevel severityLevel,@NotNull DiagnosisSource diagnosisSource,LocalDate diagnosedAt,@NotNull AvoidanceLevel avoidanceLevel,@Size(max=2000)String medicalNote){}
 public record Reaction(@NotNull LocalDateTime eventAt,Long foodId,Long mealId,Long allergenId,@Size(max=500)String suspectedFoodText,@NotBlank@Size(max=1000)String symptomSummary,@NotNull SeverityLevel severityLevel,@Size(max=1000)String treatmentNote,boolean medicalVisitRequired,@Size(max=1000)String remark){}
 public record Preference(Long foodId,FoodCategory foodCategory,@NotNull PreferenceType preferenceType,@Min(1)@Max(5)Integer preferenceLevel,@Size(max=1000)String remark){}
 public record Mapping(@NotNull Long allergenId,@NotNull AllergenRelationType relationType,@NotBlank String dataSource,@NotNull DataQuality dataQuality,@Size(max=1000)String remark){}
 public record Ingredient(@NotNull Long foodId,@NotNull@DecimalMin(value="0",inclusive=false)BigDecimal amount,@NotNull InputUnit unit,Long servingId,boolean optional,@Min(0)Integer sortOrder,@Size(max=1000)String remark,@Pattern(regexp="PRIMARY|SECONDARY|SEASONING|COOKING_OIL|GARNISH|OTHER|UNKNOWN") String ingredientRole){}
 public record Recipe(@NotBlank String recipeCode,@NotBlank String nameCn,String nameEn,@NotNull RecipeType recipeType,Boolean breakfast,Boolean mainMeal,Boolean school,Boolean home,String description,@NotBlank String instructions,@Min(0)Integer prepMinutes,@Min(0)Integer cookMinutes,@NotNull RecipeDifficulty difficulty,@NotNull@DecimalMin(value="0",inclusive=false)BigDecimal servingCount,String sourceType,String sourceReference,boolean verified,@NotNull RecipeVisibility visibility,@NotNull@Size(min=1,max=100)List<@Valid Ingredient> ingredients,Boolean ingredientsComplete,@Pattern(regexp="ACTIVE|INACTIVE") String status){}
 public record Plan(@NotNull PlanType planType,@NotNull LocalDate startDate,@NotNull LocalDate endDate,String remark){}
 public record Generate(@NotNull LocalDate startDate, @Min(1) @Max(14) Integer days, LocalDate endDate,
                        Set<MealType> mealTypes, Boolean dryRun, Boolean overwriteExistingGeneratedMeals,
                        @Pattern(regexp="RECIPE_BASED") String generationMode, Boolean preserveLockedMeals,
                        Boolean preserveManualMeals, Boolean avoidSameDayRecipeRepeat, Boolean avoidPrimaryIngredientRepeat,
                        Boolean considerWeeklyVariety, Boolean considerExistingMeals, Boolean considerPlannedNutrition,
                        Boolean considerActualIntake) {
     public Generate(LocalDate start,Integer days,LocalDate end,Set<MealType> meals,Boolean dry,Boolean overwrite) {
         this(start,days,end,meals,dry,overwrite,null,true,true,true,true,true,true,true,false);
     }
     public Generate(LocalDate date,int days) { this(date,days,null,null,false,false); }
 }
 public record PlanItem(Long foodId,Long recipeId,@NotNull@DecimalMin(value="0",inclusive=false)BigDecimal plannedServingAmount,@DecimalMin(value="0",inclusive=false)BigDecimal plannedGrams,@DecimalMin(value="0",inclusive=false)BigDecimal plannedMl,@Size(max=1000)String remark){}
}
