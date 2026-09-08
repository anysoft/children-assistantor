package com.familygrowth.planning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.daily.enums.TimelineEventType;
import com.familygrowth.daily.enums.TimelineVisibility;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.daily.service.TimelineService;
import com.familygrowth.growth.calculator.ChildAgeCalculator;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.calculator.NutritionCalculator;
import com.familygrowth.nutrition.dto.NutritionRequests;
import com.familygrowth.nutrition.entity.FoodItem;
import com.familygrowth.nutrition.enums.InputUnit;
import com.familygrowth.nutrition.enums.MealType;
import com.familygrowth.nutrition.enums.NutritionBasisType;
import com.familygrowth.nutrition.service.*;
import com.familygrowth.planning.dto.PlanningRequests.Generate;
import com.familygrowth.planning.dto.PlanningRequests.Plan;
import com.familygrowth.planning.dto.PlanningRequests.PlanItem;
import com.familygrowth.planning.entity.*;
import com.familygrowth.planning.enums.*;
import com.familygrowth.planning.mapper.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.familygrowth.nutrition.calculator.NutritionCalculator.percent;

@Service
@RequiredArgsConstructor
public class MealPlanService {
    private final ChildMealPlanMapper plans;
    private final ChildMealPlanDayMapper days;
    private final ChildMealPlanMealMapper meals;
    private final ChildMealPlanItemMapper items;
    private final ChildMealPlanNutritionMapper nutrition;
    private final PlanningMaintenanceMapper maintenance;
    private final ChildFoodPreferenceMapper preferences;
    private final RecipeMapper recipes;
    private final RecipeIngredientMapper recipeIngredients;
    private final RecipeNutritionValueMapper recipeNutrition;
    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final ChildMapper children;
    private final ChildAgeCalculator ages;
    private final ChildTimeService time;
    private final FoodCatalogService catalog;
    private final NutritionCalculator calculator;
    private final NutritionCalculationService actualNutrition;
    private final DriEngine dri;
    private final AllergenSafetyService safety;
    private final PortionRecommendationService portions;
    private final NutritionDeficitAnalyzer deficit;
    private final MealService actualMeals;
    private final TimelineService timeline;
    private final AuditService audit;

    public record MealView(ChildMealPlanMeal meal, List<ChildMealPlanItem> items) {}
    public record DayView(ChildMealPlanDay day, List<MealView> meals, List<ChildMealPlanNutrition> nutrition) {}
    public record View(ChildMealPlan plan, List<DayView> days) {}
    public record GenerationResult(boolean success, Long planId, List<String> hardConstraintViolations,
                                   List<String> warnings, List<String> explanations, View plan) {}

    public List<ChildMealPlan> list(long childId) {
        permissions.require(childId, ChildAction.VIEW_MEAL_PLAN);
        return plans.selectList(new LambdaQueryWrapper<ChildMealPlan>()
                .eq(ChildMealPlan::getChildId, childId).orderByDesc(ChildMealPlan::getStartDate));
    }

    public View get(long id) {
        var plan = required(id);
        permissions.require(plan.getChildId(), ChildAction.VIEW_MEAL_PLAN);
        return view(plan);
    }

    @Transactional
    public View create(long childId, Plan request) {
        permissions.require(childId, ChildAction.MANAGE_MEAL_PLAN);
        validDates(childId, request.startDate(), request.endDate());
        locks.lockChild(childId);
        var plan = base(childId, request.planType(), request.startDate(), request.endDate(),
                GenerationType.MANUAL, PlanStatus.DRAFT);
        plan.setRemark(request.remark());
        plans.insert(plan);
        for (var date = request.startDate(); !date.isAfter(request.endDate()); date = date.plusDays(1)) {
            createDay(plan, date);
        }
        audit.record("CREATE_MEAL_PLAN", "MEAL_PLAN", plan.getId(), childId, null);
        return view(plan);
    }

    @Transactional
    public GenerationResult generate(long childId, Generate request) {
        permissions.require(childId, ChildAction.MANAGE_MEAL_PLAN);
        var end = request.startDate().plusDays(request.days() - 1L);
        validDates(childId, request.startDate(), end);
        locks.lockChild(childId);
        var candidates = candidates(childId);
        if (candidates.isEmpty()) return noCandidates();
        var child = children.selectById(childId);
        int ageMonths = (int) ages.calculate(child.getBirthday(), request.startDate()).totalMonths();
        var plan = base(childId, request.days() == 1 ? PlanType.DAILY : PlanType.WEEKLY,
                request.startDate(), end, GenerationType.RULE_BASED, PlanStatus.GENERATED);
        var recent = actualNutrition.week(childId);
        var low = deficit.analyze(recent).entrySet().stream()
                .filter(entry -> entry.getValue() == NutritionDeficitAnalyzer.State.LOW)
                .map(Map.Entry::getKey).toList();
        plan.setBasedOnStartDate(recent.from());
        plan.setBasedOnEndDate(recent.to());
        plan.setGenerationExplanation(low.isEmpty() ? "FOOD_DIVERSITY" : "RECENT_DEFICIT:" + String.join(",", low));
        plans.insert(plan);
        int cursor = 0;
        for (var date = request.startDate(); !date.isAfter(end); date = date.plusDays(1)) {
            var day = createDay(plan, date);
            for (var mealType : List.of(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)) {
                var meal = createMeal(day, mealType);
                var food = candidates.get(cursor++ % candidates.size());
                addFood(meal, food, portions.recommend(food, ageMonths), PlanItemSource.AUTO_GENERATED, false);
            }
            recalculate(day, child, false);
        }
        audit.record("GENERATE_MEAL_PLAN", "MEAL_PLAN", plan.getId(), childId, plan.getGenerationExplanation());
        return generated(plan);
    }

    /** Re-optimizes only unlocked slots and deliberately preserves every locked row. */
    @Transactional
    public GenerationResult regenerate(long id) {
        var plan = required(id);
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        locks.lockChild(plan.getChildId());
        var candidates = candidates(plan.getChildId());
        if (candidates.isEmpty()) return noCandidates();
        var child = children.selectById(plan.getChildId());
        int ageMonths = (int) ages.calculate(child.getBirthday(), plan.getStartDate()).totalMonths();
        int cursor = 0;
        for (var dayView : view(plan).days()) {
            for (var mealView : dayView.meals()) {
                for (var item : mealView.items()) {
                    if (!Boolean.TRUE.equals(item.getLocked())) items.deleteById(item.getId());
                }
                boolean hasLocked = mealView.items().stream().anyMatch(item -> Boolean.TRUE.equals(item.getLocked()));
                if (!hasLocked) {
                    var food = candidates.get(cursor++ % candidates.size());
                    addFood(mealView.meal(), food, portions.recommend(food, ageMonths),
                            PlanItemSource.AUTO_GENERATED, false);
                }
            }
            recalculate(dayView.day(), child);
        }
        plan.setPlanStatus(PlanStatus.GENERATED);
        plan.setGenerationType(GenerationType.RULE_BASED);
        plan.setGenerationExplanation("REOPTIMIZED_WITH_LOCKED_ITEMS");
        bump(plan, "REGENERATE_MEAL_PLAN");
        return generated(plan);
    }

    @Transactional
    public View confirm(long id) {
        var plan = required(id);
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        for (var item : allItems(plan)) {
            if (itemSafety(plan.getChildId(), item) != AllergenSafety.SAFE) {
                throw new BusinessException("计划包含过敏冲突或信息未知的食品/菜谱，不能确认");
            }
        }
        plan.setPlanStatus(plan.getStartDate().isAfter(time.today(plan.getChildId()))
                ? PlanStatus.CONFIRMED : PlanStatus.ACTIVE);
        plans.updateById(plan);
        audit.record("CONFIRM_MEAL_PLAN", "MEAL_PLAN", id, plan.getChildId(), "version=" + plan.getVersion());
        timeline.upsert(plan.getChildId(), TimelineEventType.MEAL, "已确认膳食计划",
                plan.getStartDate() + " 至 " + plan.getEndDate(), "MEAL_PLAN", id, AlertLevel.INFO,
                TimelineVisibility.GUARDIAN_ONLY, "meal-plan-confirm:" + id, SecurityUtils.currentUserIdOrNull());
        return view(plan);
    }

    @Transactional
    public void delete(long id) {
        var plan = required(id);
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        for (var dayView : view(plan).days()) {
            for (var mealView : dayView.meals()) {
                for (var item : mealView.items()) items.deleteById(item.getId());
                meals.deleteById(mealView.meal().getId());
            }
            for (var snapshot : dayView.nutrition()) nutrition.deleteById(snapshot.getId());
            days.deleteById(dayView.day().getId());
        }
        plans.deleteById(id);
        audit.record("DELETE_MEAL_PLAN", "MEAL_PLAN", id, plan.getChildId(), null);
    }

    @Transactional
    public ChildMealPlanItem add(long mealId, PlanItem request) {
        var meal = meal(mealId);
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        var item = applyItem(new ChildMealPlanItem(), meal, plan, request, PlanItemSource.MANUAL);
        items.insert(item);
        recalculate(day, children.selectById(plan.getChildId()));
        changed(plan, "ADD_PLAN_ITEM");
        return item;
    }

    @Transactional
    public ChildMealPlanItem update(long id, PlanItem request) {
        var item = item(id);
        if (Boolean.TRUE.equals(item.getLocked())) throw new BusinessException("锁定的计划条目不能修改，请先解锁");
        var meal = meal(item.getMealPlanMealId());
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        applyItem(item, meal, plan, request, PlanItemSource.REPLACED);
        items.updateById(item);
        recalculate(day, children.selectById(plan.getChildId()));
        changed(plan, "UPDATE_PLAN_ITEM");
        return item;
    }

    @Transactional
    public void deleteItem(long id) {
        var item = item(id);
        if (Boolean.TRUE.equals(item.getLocked())) throw new BusinessException("锁定的计划条目不能删除，请先解锁");
        var meal = meal(item.getMealPlanMealId());
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        items.deleteById(id);
        recalculate(day, children.selectById(plan.getChildId()));
        changed(plan, "DELETE_PLAN_ITEM");
    }

    @Transactional
    public ChildMealPlanItem lock(long id, boolean value) {
        var item = item(id);
        var plan = planFor(item);
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        item.setLocked(value);
        items.updateById(item);
        bump(plan, value ? "LOCK_PLAN_ITEM" : "UNLOCK_PLAN_ITEM");
        return item;
    }

    public List<FoodItem> alternatives(long id) {
        var item = item(id);
        if (item.getFoodId() == null) return List.of();
        var plan = planFor(item);
        permissions.require(plan.getChildId(), ChildAction.VIEW_MEAL_PLAN);
        var current = catalog.food(item.getFoodId()).food();
        return catalog.search(null, current.getFoodCategory(), null, 1, 20, false).records().stream()
                .filter(food -> !food.getId().equals(current.getId()))
                .filter(food -> safety.safeForAutomatic(plan.getChildId(), food.getId())).toList();
    }

    @Transactional
    public com.familygrowth.nutrition.dto.NutritionViews.MealView recordAsEaten(long mealId) {
        var meal = meal(mealId);
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.EXECUTE_MEAL_PLAN);
        if (meal.getActualMealId() != null) return actualMeals.get(meal.getActualMealId());
        var requests = new ArrayList<NutritionRequests.Item>();
        for (var item : items.selectList(new LambdaQueryWrapper<ChildMealPlanItem>()
                .eq(ChildMealPlanItem::getMealPlanMealId, mealId))) {
            if (item.getFoodId() != null) requests.add(actualFood(item));
            else if (item.getRecipeId() != null) requests.addAll(actualRecipe(item));
        }
        if (requests.isEmpty()) throw new BusinessException("计划餐次没有可记录的食品");
        var actual = actualMeals.create(plan.getChildId(), new NutritionRequests.Meal(day.getPlanDate(),
                meal.getPlannedTime() == null ? LocalTime.NOON : meal.getPlannedTime(), meal.getMealType(),
                "按计划记录", null, requests));
        meal.setActualMealId(actual.meal().getId());
        meals.updateById(meal);
        audit.record("RECORD_PLAN_AS_EATEN", "MEAL_PLAN_MEAL", mealId, plan.getChildId(),
                "actualMeal=" + actual.meal().getId());
        return actual;
    }

    private ChildMealPlanItem applyItem(ChildMealPlanItem item, ChildMealPlanMeal meal, ChildMealPlan plan,
                                        PlanItem request, PlanItemSource source) {
        boolean foodItem = request.foodId() != null;
        boolean recipeItem = request.recipeId() != null;
        if (foodItem == recipeItem) throw new BusinessException("计划条目必须且只能选择食品或菜谱之一");
        item.setMealPlanMealId(meal.getId());
        item.setFoodId(request.foodId());
        item.setRecipeId(request.recipeId());
        item.setPlannedServingAmount(request.plannedServingAmount());
        item.setPlannedGrams(request.plannedGrams());
        item.setPlannedMl(request.plannedMl());
        item.setItemSource(source);
        item.setLocked(false);
        item.setSortOrder(item.getSortOrder() == null ? 0 : item.getSortOrder());
        item.setRemark(request.remark());
        item.setStatus("ACTIVE");
        if (foodItem) {
            if ((request.plannedGrams() == null) == (request.plannedMl() == null)) {
                throw new BusinessException("食品计划条目必须且只能填写克数或毫升数之一");
            }
            var food = catalog.food(request.foodId()).food();
            if (safety.food(plan.getChildId(), food.getId()).safety() != AllergenSafety.SAFE) {
                throw new BusinessException("该食品存在已知过敏冲突或过敏信息未知，不能加入计划");
            }
            item.setFoodName(food.getNameCn());
            item.setRecipeName(null);
            item.setSourceVersion(food.getVersionLabel());
        } else {
            if (request.plannedGrams() != null || request.plannedMl() != null) {
                throw new BusinessException("菜谱计划条目按份数填写，不能同时填写克数或毫升数");
            }
            var recipe = recipes.selectById(request.recipeId());
            if (recipe == null || !"ACTIVE".equals(recipe.getStatus())) {
                throw new ResourceNotFoundException("菜谱", request.recipeId());
            }
            if (safety.recipe(plan.getChildId(), recipe.getId()).safety() != AllergenSafety.SAFE) {
                throw new BusinessException("该菜谱存在已知过敏冲突或过敏信息未知，不能加入计划");
            }
            item.setFoodName(null);
            item.setRecipeName(recipe.getNameCn());
            item.setSourceVersion("recipe:" + recipe.getUpdatedAt());
        }
        return item;
    }

    private NutritionRequests.Item actualFood(ChildMealPlanItem item) {
        var food = catalog.food(item.getFoodId()).food();
        boolean volume = item.getPlannedMl() != null;
        var unit = !volume ? InputUnit.G
                : food.getDefaultBasisType() == NutritionBasisType.PER_PREPARED_100_ML ? InputUnit.PREPARED_ML : InputUnit.ML;
        return new NutritionRequests.Item(item.getFoodId(), volume ? item.getPlannedMl() : item.getPlannedGrams(),
                unit, null, null, "按计划记录，实际食用请核对");
    }

    private List<NutritionRequests.Item> actualRecipe(ChildMealPlanItem item) {
        var recipe = recipes.selectById(item.getRecipeId());
        var servings = item.getPlannedServingAmount();
        return recipeIngredients.selectList(new LambdaQueryWrapper<RecipeIngredient>()
                        .eq(RecipeIngredient::getRecipeId, item.getRecipeId())).stream()
                .map(ingredient -> new NutritionRequests.Item(ingredient.getFoodId(),
                        ingredient.getAmount().multiply(servings, NutritionCalculator.MATH)
                                .divide(recipe.getServingCount(), NutritionCalculator.MATH),
                        ingredient.getUnit(), ingredient.getServingId(), null,
                        "由计划菜谱“" + recipe.getNameCn() + "”展开，实际食用请核对"))
                .toList();
    }

    private List<FoodItem> candidates(long childId) {
        var preferenceRows = preferences.selectList(new LambdaQueryWrapper<ChildFoodPreference>()
                .eq(ChildFoodPreference::getChildId, childId));
        Set<Long> avoid = preferenceRows.stream().filter(row -> row.getFoodId() != null)
                .filter(row -> Set.of(PreferenceType.AVOID, PreferenceType.PARENT_RESTRICTED).contains(row.getPreferenceType()))
                .map(ChildFoodPreference::getFoodId).collect(Collectors.toSet());
        Set<Long> favorite = preferenceRows.stream().filter(row -> row.getFoodId() != null)
                .filter(row -> Set.of(PreferenceType.FAVORITE, PreferenceType.LIKE).contains(row.getPreferenceType()))
                .map(ChildFoodPreference::getFoodId).collect(Collectors.toSet());
        return catalog.search(null, null, null, 1, 100, false).records().stream()
                .filter(food -> !avoid.contains(food.getId()))
                .filter(food -> safety.safeForAutomatic(childId, food.getId()))
                .sorted(Comparator.<FoodItem>comparingInt(food -> favorite.contains(food.getId()) ? 0 : 1)
                        .thenComparing(FoodItem::getFoodCategory).thenComparing(FoodItem::getId))
                .toList();
    }

    private GenerationResult noCandidates() {
        return new GenerationResult(false, null,
                List.of("没有同时满足过敏信息完整、回避设置和启用状态的食品候选"), List.of(), List.of(), null);
    }

    private GenerationResult generated(ChildMealPlan plan) {
        return new GenerationResult(true, plan.getId(), List.of(),
                List.of("计划仅使用过敏映射明确为安全的候选；请由家长确认份量和实际可用食材"),
                List.of(plan.getGenerationExplanation()), view(plan));
    }

    private ChildMealPlan base(long childId, PlanType type, LocalDate start, LocalDate end,
                               GenerationType generation, PlanStatus status) {
        var plan = new ChildMealPlan();
        plan.setChildId(childId);
        plan.setPlanType(type);
        plan.setStartDate(start);
        plan.setEndDate(end);
        plan.setGenerationType(generation);
        plan.setPlanStatus(status);
        plan.setNutritionStandardCode("CHINA_DRI_2023");
        plan.setVersion(1);
        plan.setStatus("ACTIVE");
        return plan;
    }

    private ChildMealPlanDay createDay(ChildMealPlan plan, LocalDate date) {
        var day = new ChildMealPlanDay();
        day.setMealPlanId(plan.getId());
        day.setPlanDate(date);
        day.setStatus("ACTIVE");
        days.insert(day);
        return day;
    }

    private ChildMealPlanMeal createMeal(ChildMealPlanDay day, MealType type) {
        var meal = new ChildMealPlanMeal();
        meal.setMealPlanDayId(day.getId());
        meal.setMealType(type);
        meal.setPlannedTime(type == MealType.BREAKFAST ? LocalTime.of(7, 30)
                : type == MealType.LUNCH ? LocalTime.NOON : LocalTime.of(18, 0));
        meal.setSortOrder(type.ordinal());
        meal.setStatus("ACTIVE");
        meals.insert(meal);
        return meal;
    }

    private ChildMealPlanItem addFood(ChildMealPlanMeal meal, FoodItem food,
                                      PortionRecommendationService.Portion portion,
                                      PlanItemSource source, boolean locked) {
        var item = new ChildMealPlanItem();
        item.setMealPlanMealId(meal.getId());
        item.setFoodId(food.getId());
        item.setPlannedServingAmount(BigDecimal.ONE);
        item.setPlannedGrams(portion.grams());
        item.setPlannedMl(portion.ml());
        item.setItemSource(source);
        item.setLocked(locked);
        item.setSortOrder(0);
        item.setFoodName(food.getNameCn());
        item.setSourceVersion(food.getVersionLabel());
        item.setRemark(portion.rule());
        item.setStatus("ACTIVE");
        items.insert(item);
        return item;
    }

    private void recalculate(ChildMealPlanDay day, com.familygrowth.children.entity.Child child) {
        recalculate(day, child, true);
    }

    private void recalculate(ChildMealPlanDay day, com.familygrowth.children.entity.Child child, boolean clearExisting) {
        if (clearExisting) maintenance.planNutrition(day.getId());
        var planItems = itemsFor(day);
        var references = dri.resolve(child, day.getPlanDate());
        for (var definition : catalog.definitions()) {
            BigDecimal total = null;
            int known = 0;
            for (var item : planItems) {
                BigDecimal value = item.getFoodId() != null
                        ? foodNutrient(item, definition.getId()) : recipeNutrient(item, definition.getId());
                if (value != null) {
                    total = total == null ? value : total.add(value);
                    known++;
                }
            }
            if (total == null) continue;
            var snapshot = new ChildMealPlanNutrition();
            snapshot.setMealPlanDayId(day.getId());
            snapshot.setNutrientId(definition.getId());
            snapshot.setPlannedAmount(total);
            var reference = references.get(definition.getId());
            if (reference != null) {
                snapshot.setTargetAmount(reference.target());
                snapshot.setCompletionPercent(percent(total, reference.target()));
                snapshot.setReferenceType(reference.type());
            }
            snapshot.setCoveragePercent(percent(BigDecimal.valueOf(known), BigDecimal.valueOf(planItems.size())));
            snapshot.setStatus("ACTIVE");
            nutrition.insert(snapshot);
        }
    }

    private BigDecimal foodNutrient(ChildMealPlanItem item, long nutrientId) {
        var detail = catalog.food(item.getFoodId());
        boolean volume = item.getPlannedMl() != null;
        var unit = !volume ? InputUnit.G
                : detail.food().getDefaultBasisType() == NutritionBasisType.PER_PREPARED_100_ML
                ? InputUnit.PREPARED_ML : InputUnit.ML;
        var preparation = detail.preparations().stream().filter(row -> Boolean.TRUE.equals(row.getIsDefault()))
                .findFirst().orElse(null);
        var quantity = calculator.quantity(volume ? item.getPlannedMl() : item.getPlannedGrams(), unit, null, preparation);
        return calculator.food(detail.nutrients(), quantity, detail.food().getDefaultBasisType()).stream()
                .filter(value -> value.nutrientId() == nutrientId).map(NutritionCalculator.Value::amount)
                .findFirst().orElse(null);
    }

    private BigDecimal recipeNutrient(ChildMealPlanItem item, long nutrientId) {
        if (item.getRecipeId() == null) return null;
        var row = recipeNutrition.selectOne(new LambdaQueryWrapper<RecipeNutritionValue>()
                .eq(RecipeNutritionValue::getRecipeId, item.getRecipeId())
                .eq(RecipeNutritionValue::getNutrientId, nutrientId));
        return row == null ? null : row.getAmountPerServing()
                .multiply(item.getPlannedServingAmount(), NutritionCalculator.MATH);
    }

    private AllergenSafety itemSafety(long childId, ChildMealPlanItem item) {
        return item.getFoodId() != null ? safety.food(childId, item.getFoodId()).safety()
                : item.getRecipeId() != null ? safety.recipe(childId, item.getRecipeId()).safety() : AllergenSafety.UNKNOWN;
    }

    private List<ChildMealPlanItem> itemsFor(ChildMealPlanDay day) {
        var planMeals = meals.selectList(new LambdaQueryWrapper<ChildMealPlanMeal>()
                .eq(ChildMealPlanMeal::getMealPlanDayId, day.getId()));
        return planMeals.isEmpty() ? List.of() : items.selectList(new LambdaQueryWrapper<ChildMealPlanItem>()
                .in(ChildMealPlanItem::getMealPlanMealId, planMeals.stream().map(ChildMealPlanMeal::getId).toList()));
    }

    private List<ChildMealPlanItem> allItems(ChildMealPlan plan) {
        return view(plan).days().stream().flatMap(day -> day.meals().stream())
                .flatMap(meal -> meal.items().stream()).toList();
    }

    private View view(ChildMealPlan plan) {
        var planDays = days.selectList(new LambdaQueryWrapper<ChildMealPlanDay>()
                .eq(ChildMealPlanDay::getMealPlanId, plan.getId()).orderByAsc(ChildMealPlanDay::getPlanDate));
        return new View(plan, planDays.stream().map(day -> new DayView(day,
                meals.selectList(new LambdaQueryWrapper<ChildMealPlanMeal>()
                                .eq(ChildMealPlanMeal::getMealPlanDayId, day.getId())
                                .orderByAsc(ChildMealPlanMeal::getSortOrder)).stream()
                        .map(meal -> new MealView(meal, items.selectList(new LambdaQueryWrapper<ChildMealPlanItem>()
                                .eq(ChildMealPlanItem::getMealPlanMealId, meal.getId())))).toList(),
                nutrition.selectList(new LambdaQueryWrapper<ChildMealPlanNutrition>()
                        .eq(ChildMealPlanNutrition::getMealPlanDayId, day.getId())))).toList());
    }

    private ChildMealPlan required(long id) {
        var plan = plans.selectById(id);
        if (plan == null) throw new ResourceNotFoundException("膳食计划", id);
        return plan;
    }

    private ChildMealPlanMeal meal(long id) {
        var meal = meals.selectById(id);
        if (meal == null) throw new ResourceNotFoundException("计划餐次", id);
        return meal;
    }

    private ChildMealPlanItem item(long id) {
        var item = items.selectById(id);
        if (item == null) throw new ResourceNotFoundException("计划条目", id);
        return item;
    }

    private ChildMealPlan planFor(ChildMealPlanItem item) {
        var meal = meal(item.getMealPlanMealId());
        return required(days.selectById(meal.getMealPlanDayId()).getMealPlanId());
    }

    private void changed(ChildMealPlan plan, String action) {
        plan.setPlanStatus(plan.getGenerationType() == GenerationType.MANUAL ? PlanStatus.DRAFT : PlanStatus.GENERATED);
        bump(plan, action);
    }

    private void bump(ChildMealPlan plan, String action) {
        plan.setVersion(plan.getVersion() + 1);
        plans.updateById(plan);
        audit.record(action, "MEAL_PLAN", plan.getId(), plan.getChildId(), "version=" + plan.getVersion());
    }

    private void validDates(long childId, LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start) || end.isAfter(start.plusDays(13))
                || start.isBefore(time.today(childId))) {
            throw new BusinessException("计划日期须从儿童当地今天起且不超过14天");
        }
    }
}
