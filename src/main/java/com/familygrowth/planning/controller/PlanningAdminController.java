package com.familygrowth.planning.controller;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.planning.dto.PlanningRequests;
import com.familygrowth.planning.entity.AllergenDefinition;
import com.familygrowth.planning.entity.FoodAllergenMapping;
import com.familygrowth.planning.service.AllergyService;
import com.familygrowth.planning.service.RecipeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/planning")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('SUPER_ADMIN','SYSTEM_ADMIN')")
public class PlanningAdminController {
    private final AllergyService allergy;
    private final RecipeService recipes;

    @GetMapping("/allergens")
    public ApiResponse<List<AllergenDefinition>> allergens() { return ApiResponse.success(allergy.definitions()); }

    @PostMapping("/allergens")
    public ApiResponse<AllergenDefinition> createAllergen(@Valid @RequestBody PlanningRequests.Allergen request) {
        return ApiResponse.success(allergy.saveDefinition(null, request));
    }

    @PutMapping("/allergens/{id}")
    public ApiResponse<AllergenDefinition> updateAllergen(@PathVariable long id,
                                                          @Valid @RequestBody PlanningRequests.Allergen request) {
        return ApiResponse.success(allergy.saveDefinition(id, request));
    }

    @GetMapping("/foods/{foodId}/allergens")
    public ApiResponse<List<FoodAllergenMapping>> mappings(@PathVariable long foodId) {
        return ApiResponse.success(allergy.mappings(foodId));
    }

    @PutMapping("/foods/{foodId}/allergens")
    public ApiResponse<FoodAllergenMapping> mapping(@PathVariable long foodId,
                                                     @Valid @RequestBody PlanningRequests.Mapping request) {
        return ApiResponse.success(allergy.map(foodId, request));
    }

    @GetMapping("/recipes")
    public ApiResponse<List<com.familygrowth.planning.entity.Recipe>> recipes() {
        return ApiResponse.success(recipes.systemList());
    }

    @PostMapping("/recipes")
    public ApiResponse<RecipeService.View> createRecipe(@Valid @RequestBody PlanningRequests.Recipe request) {
        return ApiResponse.success(recipes.save(null, request, true));
    }

    @PutMapping("/recipes/{id}")
    public ApiResponse<RecipeService.View> updateRecipe(@PathVariable long id,
                                                        @Valid @RequestBody PlanningRequests.Recipe request) {
        return ApiResponse.success(recipes.save(id, request, true));
    }
}
