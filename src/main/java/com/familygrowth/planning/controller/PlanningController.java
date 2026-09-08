package com.familygrowth.planning.controller;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.entity.FoodItem;
import com.familygrowth.planning.dto.PlanningRequests.*;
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
    @PostMapping("/children/{childId}/meal-plans/generate") public ApiResponse<MealPlanService.GenerationResult> generate(@PathVariable long childId, @Valid @RequestBody Generate request) { return ApiResponse.success(plans.generate(childId, request)); }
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
