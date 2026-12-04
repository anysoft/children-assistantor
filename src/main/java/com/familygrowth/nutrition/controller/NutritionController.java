package com.familygrowth.nutrition.controller;

import com.familygrowth.common.api.*;
import com.familygrowth.daily.entity.ChildDailyTaskTemplate;
import com.familygrowth.nutrition.dto.NutritionRequests.*;
import com.familygrowth.nutrition.dto.NutritionViews.*;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.*;
import com.familygrowth.nutrition.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController @RequestMapping("/api/v1") @RequiredArgsConstructor
public class NutritionController {
    private final NutritionCalculationService calculation;private final MealService meals;private final FoodCatalogService catalog;private final SupplementIntakeService intakes;private final NutritionTargetService targets;
    @GetMapping("/children/{childId}/nutrition/today") public ApiResponse<Day> today(@PathVariable long childId){return ApiResponse.success(calculation.day(childId,calculation.today(childId)));}
    @GetMapping("/children/{childId}/nutrition/{date}") public ApiResponse<Day> day(@PathVariable long childId,@PathVariable LocalDate date){return ApiResponse.success(calculation.day(childId,date));}
    @GetMapping("/children/{childId}/nutrition/week") public ApiResponse<Week> week(@PathVariable long childId){return ApiResponse.success(calculation.week(childId));}
    @PutMapping("/children/{childId}/nutrition/{date}/completeness") public ApiResponse<Day> complete(@PathVariable long childId,@PathVariable LocalDate date,@RequestBody Completeness r){return ApiResponse.success(calculation.completeness(childId,date,r.recordingComplete()));}
    @PostMapping("/children/{childId}/meals") public ApiResponse<MealView> createMeal(@PathVariable long childId,@Valid @RequestBody Meal r){return ApiResponse.success(meals.create(childId,r));}
    @GetMapping("/children/{childId}/meals") public ApiResponse<List<MealView>> meals(@PathVariable long childId,@RequestParam LocalDate date){return ApiResponse.success(meals.list(childId,date));}
    @GetMapping("/meals/{id}") public ApiResponse<MealView> meal(@PathVariable long id){return ApiResponse.success(meals.get(id));}
    @GetMapping("/meals/{id}/nutrition") public ApiResponse<MealView> mealNutrition(@PathVariable long id){return ApiResponse.success(meals.get(id));}
    @PutMapping("/meals/{id}") public ApiResponse<MealView> updateMeal(@PathVariable long id,@Valid @RequestBody Meal r){return ApiResponse.success(meals.update(id,r));}
    @DeleteMapping("/meals/{id}") public ApiResponse<Void> deleteMeal(@PathVariable long id){meals.delete(id);return ApiResponse.success();}
    @PostMapping("/meals/{id}/items") public ApiResponse<ItemView> item(@PathVariable long id,@Valid @RequestBody Item r){return ApiResponse.success(meals.add(id,r));}
    @PutMapping("/meal-items/{id}") public ApiResponse<ItemView> itemUpdate(@PathVariable long id,@Valid @RequestBody Item r){return ApiResponse.success(meals.updateItem(id,r));}
    @DeleteMapping("/meal-items/{id}") public ApiResponse<Void> itemDelete(@PathVariable long id){meals.deleteItem(id);return ApiResponse.success();}
    @PostMapping("/children/{childId}/nutrition/quick-milk") public ApiResponse<MealView> milk(@PathVariable long childId,@RequestParam long foodId,@RequestParam BigDecimal ml){return ApiResponse.success(meals.quickMilk(childId,foodId,ml));}
    public record FamilyFood(@NotBlank @Size(max=200) String name,
                             @NotNull @Positive @Digits(integer=14, fraction=6) BigDecimal gramsPerPiece) {}
    @PostMapping("/children/{childId}/foods")
    public ApiResponse<FoodCatalogService.FoodDetail> createFood(@PathVariable long childId, @Valid @RequestBody FamilyFood request) {
        return ApiResponse.success(catalog.createFamilyFood(childId, request.name(), request.gramsPerPiece()));
    }
    @GetMapping("/children/{childId}/foods/search")
    public ApiResponse<PageResponse<FoodItem>> familyFoods(@PathVariable long childId, @RequestParam(defaultValue="") String q) {
        return ApiResponse.success(catalog.search(childId, q, null, null, 1, 50, false));
    }
    @GetMapping("/foods/search") public ApiResponse<PageResponse<FoodItem>> foods(@RequestParam(required=false)String q,@RequestParam(required=false)FoodCategory category,@RequestParam(required=false)FoodType foodType,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(catalog.search(q,category,foodType,page,size,false));}
    @GetMapping("/foods/{id}") public ApiResponse<FoodCatalogService.FoodDetail> food(@PathVariable long id){return ApiResponse.success(catalog.food(id));}
    @GetMapping("/children/{childId}/foods/recent") public ApiResponse<List<FoodItem>> recent(@PathVariable long childId){return ApiResponse.success(meals.list(childId,calculation.today(childId)).stream().flatMap(m->m.items().stream()).map(i->catalog.food(i.item().getFoodId()).food()).distinct().limit(20).toList());}
    @GetMapping("/supplements/search") public ApiResponse<PageResponse<SupplementProduct>> supplements(@RequestParam(required=false)String q,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(catalog.supplements(q,page,size,false));}
    @PostMapping("/children/{childId}/supplement-intakes") public ApiResponse<IntakeView> intake(@PathVariable long childId,@Valid @RequestBody Intake r){return ApiResponse.success(intakes.create(childId,r));}
    @GetMapping("/children/{childId}/supplement-intakes") public ApiResponse<List<IntakeView>> intakes(@PathVariable long childId,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to){return ApiResponse.success(intakes.list(childId,from,to));}
    @DeleteMapping("/supplement-intakes/{id}") public ApiResponse<Void> intakeDelete(@PathVariable long id){intakes.delete(id);return ApiResponse.success();}
    @PutMapping("/children/{childId}/daily-task-templates/{templateId}/supplement-product/{productId}") public ApiResponse<ChildDailyTaskTemplate> link(@PathVariable long childId,@PathVariable long templateId,@PathVariable long productId){return ApiResponse.success(intakes.linkTask(childId,templateId,productId));}
    @GetMapping("/children/{childId}/nutrition-targets") public ApiResponse<List<ChildNutritionTarget>> targets(@PathVariable long childId){return ApiResponse.success(targets.list(childId));}
    @PostMapping("/children/{childId}/nutrition-targets") public ApiResponse<ChildNutritionTarget> target(@PathVariable long childId,@Valid @RequestBody Target r){return ApiResponse.success(targets.create(childId,r));}
    @PutMapping("/children/{childId}/nutrition-targets/{id}") public ApiResponse<ChildNutritionTarget> target(@PathVariable long childId,@PathVariable long id,@Valid @RequestBody Target r){return ApiResponse.success(targets.update(childId,id,r));}
    @DeleteMapping("/children/{childId}/nutrition-targets/{id}") public ApiResponse<Void> targetDelete(@PathVariable long childId,@PathVariable long id){targets.delete(childId,id);return ApiResponse.success();}
}
