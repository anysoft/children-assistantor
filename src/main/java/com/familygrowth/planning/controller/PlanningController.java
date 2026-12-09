package com.familygrowth.planning.controller;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.entity.FoodItem;
import com.familygrowth.planning.dto.PlanningRequests.*;
import com.familygrowth.planning.dto.PlanningRequests.Recipe;
import com.familygrowth.planning.entity.*;
import com.familygrowth.planning.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PlanningController {
    private final RecipeClassificationService classification;
    @PostMapping("/recipes/batch-import")
    @org.springframework.transaction.annotation.Transactional
    public ApiResponse<List<RecipeService.View>> importRecipes(@Valid @RequestBody RecipeBatch batch) {
        var result=new java.util.ArrayList<RecipeService.View>();
        for(var request:batch.recipes()) {
            var matches=recipes.list().stream().filter(r->r.getNameCn().equals(request.nameCn()) ||
                    java.util.Objects.equals(r.getRecipeCode(),request.recipeCode())).toList();
            if(matches.size()>1) throw new com.familygrowth.common.exception.BusinessException("存在多个匹配菜谱："+request.nameCn());
            result.add(matches.isEmpty()?recipes.save(null,request,false):recipes.get(matches.getFirst().getId()));
        }
        return ApiResponse.success(result);
    }
    public record RecipeBatch(@jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max=100)
            List<@jakarta.validation.constraints.NotNull @Valid Recipe> recipes) {}
    @GetMapping("/children/{childId}/recipes/catalog")
    public ApiResponse<List<RecipeClassificationService.CatalogEntry>> catalog(@PathVariable long childId){
        permissions.require(childId,ChildAction.VIEW_MEAL_PLAN);
        return ApiResponse.success(classification.catalog(childId));
    }
    @GetMapping("/recipes/{id}/classification")
    public ApiResponse<RecipeClassificationService.Classification> classification(@PathVariable long id){
        return ApiResponse.success(classification.get(id));
    }
    @PutMapping("/recipes/{id}/classification")
    public ApiResponse<RecipeClassificationService.Classification> classification(@PathVariable long id,
            @Valid @RequestBody RecipeClassificationService.Classification body){return ApiResponse.success(classification.save(id,body));}
    private final PlanningSettingsService settings;
    @GetMapping("/children/{childId}/meal-plans/settings")
    public ApiResponse<PlanningSettingsService.Settings> settings(@PathVariable long childId){return ApiResponse.success(settings.get(childId));}
    @PutMapping("/children/{childId}/meal-plans/settings")
    public ApiResponse<PlanningSettingsService.Settings> settings(@PathVariable long childId,@Valid @RequestBody PlanningSettingsService.Settings body){
        return ApiResponse.success(settings.save(childId,body));
    }
    private final SchoolMenuImportService schoolMenus;
    private final PlanningOperationService operations;
    private final AllergyService allergy;
    private final AllergenSafetyService safety;
    private final RecipeService recipes;
    private final MealPlanService plans;
    private final ChildPermissionService permissions;

    @GetMapping("/allergens") public ApiResponse<List<AllergenDefinition>> allergens() { return ApiResponse.success(allergy.definitions()); }
    @GetMapping("/children/{childId}/allergies") public ApiResponse<List<ChildAllergy>> allergies(@PathVariable long childId) { return ApiResponse.success(allergy.allergies(childId)); }
    @PostMapping("/children/{childId}/allergies") public ApiResponse<ChildAllergy> createAllergy(@PathVariable long childId, @Valid @RequestBody Allergy request) { return ApiResponse.success(allergy.save(childId, null, request)); }
    @PutMapping("/children/{childId}/allergies/{id}") public ApiResponse<ChildAllergy> updateAllergy(@PathVariable long childId, @PathVariable long id, @Valid @RequestBody Allergy request) { return ApiResponse.success(allergy.save(childId, id, request)); }
    @DeleteMapping("/children/{childId}/allergies/{id}") public ApiResponse<Void> deleteAllergy(@PathVariable long childId, @PathVariable long id) { allergy.delete(childId, id); return ApiResponse.success(); }

    @GetMapping("/children/{childId}/allergy-reactions") public ApiResponse<List<ChildAllergyReaction>> reactions(@PathVariable long childId) { return ApiResponse.success(allergy.reactions(childId)); }
    @PostMapping("/children/{childId}/allergy-reactions") public ApiResponse<ChildAllergyReaction> reaction(@PathVariable long childId, @Valid @RequestBody Reaction request) { return ApiResponse.success(allergy.reaction(childId, request)); }
    @GetMapping("/children/{childId}/foods/{foodId}/allergen-safety") public ApiResponse<AllergenSafetyService.Result> foodSafety(@PathVariable long childId, @PathVariable long foodId) { return ApiResponse.success(safety.food(childId, foodId)); }

    @GetMapping("/children/{childId}/food-preferences") public ApiResponse<List<ChildFoodPreference>> preferences(@PathVariable long childId) { return ApiResponse.success(allergy.preferences(childId)); }
    @PostMapping("/children/{childId}/food-preferences") public ApiResponse<ChildFoodPreference> preference(@PathVariable long childId, @Valid @RequestBody Preference request) { return ApiResponse.success(allergy.preference(childId, request)); }

    @GetMapping("/recipes") public ApiResponse<List<com.familygrowth.planning.entity.Recipe>> recipes() { return ApiResponse.success(recipes.list()); }
    @GetMapping("/children/{childId}/recipes") public ApiResponse<List<com.familygrowth.planning.entity.Recipe>> childRecipes(@PathVariable long childId) { permissions.require(childId, ChildAction.VIEW_MEAL_PLAN); return ApiResponse.success(recipes.list()); }
    @GetMapping("/recipes/{id}") public ApiResponse<RecipeService.View> recipe(@PathVariable long id) { return ApiResponse.success(recipes.get(id)); }
    @PostMapping("/recipes") public ApiResponse<RecipeService.View> createRecipe(@Valid @RequestBody com.familygrowth.planning.dto.PlanningRequests.Recipe request) { return ApiResponse.success(recipes.save(null, request, false)); }
    @PutMapping("/recipes/{id}") public ApiResponse<RecipeService.View> updateRecipe(@PathVariable long id, @Valid @RequestBody com.familygrowth.planning.dto.PlanningRequests.Recipe request) { return ApiResponse.success(recipes.save(id, request, false)); }
    @GetMapping("/children/{childId}/recipes/{recipeId}/allergen-safety") public ApiResponse<AllergenSafetyService.Result> recipeSafety(@PathVariable long childId, @PathVariable long recipeId) { return ApiResponse.success(safety.recipe(childId, recipeId)); }

    @PostMapping("/children/{childId}/meal-plans") public ApiResponse<MealPlanService.View> createPlan(@PathVariable long childId, @Valid @RequestBody Plan request) { return ApiResponse.success(plans.create(childId, request)); }
    @GetMapping("/children/{childId}/meal-plans") public ApiResponse<List<ChildMealPlan>> planList(@PathVariable long childId) { return ApiResponse.success(plans.list(childId)); }
    @GetMapping("/children/{childId}/meal-plans/week")
    public ApiResponse<List<MealPlanService.View>> week(@PathVariable long childId,@RequestParam java.time.LocalDate startDate) {
        return ApiResponse.success(plans.list(childId).stream().filter(plan ->
                plan.getPlanStatus()!=com.familygrowth.planning.enums.PlanStatus.CANCELLED &&
                !plan.getStartDate().isAfter(startDate.plusDays(6)) && !plan.getEndDate().isBefore(startDate))
                .map(p->plans.get(p.getId())).toList());
    }
    @PostMapping("/children/{childId}/meal-plans/generate")
    public ApiResponse<MealPlanService.GenerationResult> generate(@PathVariable long childId,@Valid @RequestBody Generate request,
            @RequestHeader(value="Idempotency-Key",required=false) String key) {
        return ApiResponse.success(operations.execute(childId,"generate",key,request,Boolean.TRUE.equals(request.dryRun()),
                MealPlanService.GenerationResult.class,()->plans.generate(childId,request)));
    }

    @PostMapping("/children/{childId}/meal-plans/import-school-menu")
    public ApiResponse<SchoolMenuImportService.Result> importSchool(@PathVariable long childId,
            @Valid @RequestBody SchoolMenuImportService.Request request,@RequestHeader(value="Idempotency-Key",required=false) String key) {
        return ApiResponse.success(operations.execute(childId,"school",key,request,Boolean.TRUE.equals(request.dryRun()),
                SchoolMenuImportService.Result.class,()->schoolMenus.run(childId,request)));
    }

    @PostMapping("/meal-plan-meals/{id}/lock")
    public ApiResponse<ChildMealPlanMeal> lockMeal(@PathVariable long id) {return ApiResponse.success(plans.lockMeal(id,true));}
    @PostMapping("/meal-plan-meals/{id}/unlock")
    public ApiResponse<ChildMealPlanMeal> unlockMeal(@PathVariable long id) {return ApiResponse.success(plans.lockMeal(id,false));}
    @GetMapping("/meal-plans/{id}") public ApiResponse<MealPlanService.View> plan(@PathVariable long id) { return ApiResponse.success(plans.get(id)); }
    @DeleteMapping("/meal-plans/{id}") public ApiResponse<Void> deletePlan(@PathVariable long id) { plans.delete(id); return ApiResponse.success(); }
    @PostMapping("/meal-plans/{id}/confirm") public ApiResponse<MealPlanService.View> confirm(@PathVariable long id) { return ApiResponse.success(plans.confirm(id)); }
    @PostMapping("/meal-plans/{id}/regenerate") public ApiResponse<MealPlanService.GenerationResult> regenerate(@PathVariable long id) { return ApiResponse.success(plans.regenerate(id)); }
    @PostMapping("/meal-plan-meals/{id}/items") public ApiResponse<ChildMealPlanItem> addItem(@PathVariable long id, @Valid @RequestBody PlanItem request) { return ApiResponse.success(plans.add(id, request)); }
    @PutMapping("/meal-plan-items/{id}") public ApiResponse<ChildMealPlanItem> updateItem(@PathVariable long id, @Valid @RequestBody PlanItem request) { return ApiResponse.success(plans.update(id, request)); }
    @DeleteMapping("/meal-plan-items/{id}") public ApiResponse<Void> deleteItem(@PathVariable long id) { plans.deleteItem(id); return ApiResponse.success(); }
    @PostMapping("/meal-plan-items/{id}/lock") public ApiResponse<ChildMealPlanItem> lock(@PathVariable long id) { return ApiResponse.success(plans.lock(id, true)); }
    @PostMapping("/meal-plan-items/{id}/unlock") public ApiResponse<ChildMealPlanItem> unlock(@PathVariable long id) { return ApiResponse.success(plans.lock(id, false)); }
    @GetMapping("/meal-plan-items/{id}/alternatives") public ApiResponse<List<FoodItem>> alternatives(@PathVariable long id) { return ApiResponse.success(plans.alternatives(id)); }
    @PostMapping("/meal-plan-meals/{id}/record-as-eaten") public ApiResponse<com.familygrowth.nutrition.dto.NutritionViews.MealView> eaten(@PathVariable long id) { return ApiResponse.success(plans.recordAsEaten(id)); }
}
