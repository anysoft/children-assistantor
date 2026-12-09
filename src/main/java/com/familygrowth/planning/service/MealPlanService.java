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
    private final RecipeCompositionService composition;
    private final PlanningSettingsService settingsService;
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

    private final MealService actualMeals;
    private final TimelineService timeline;
    private final AuditService audit;

    public record MealView(ChildMealPlanMeal meal, List<ChildMealPlanItem> items) {}
    public record DayView(ChildMealPlanDay day, List<MealView> meals, List<ChildMealPlanNutrition> nutrition) {}
    public record View(ChildMealPlan plan, List<DayView> days) {}
    public record PlannedDish(Long recipeId,Long foodId,String name,BigDecimal servings,BigDecimal grams,BigDecimal ml) {}
    public record MealPreview(LocalDate date,MealType mealType,List<PlannedDish> items,Map<Long,Double> estimatedNutrients) {}
    public record GenerationResult(boolean success, Long planId, List<String> hardConstraintViolations,
                                   List<String> warnings, List<String> explanations, View plan,List<MealPreview> preview) {}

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

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public View create(long childId, Plan request) {
        permissions.require(childId, ChildAction.MANAGE_MEAL_PLAN);
        validDates(childId, request.startDate(), request.endDate());
        return createRange(childId,request);
    }

    View createRange(long childId,Plan request) {
        locks.lockChild(childId);
        if (!plans.selectList(new LambdaQueryWrapper<ChildMealPlan>().eq(ChildMealPlan::getChildId,childId)
                .ne(ChildMealPlan::getPlanStatus,PlanStatus.CANCELLED).le(ChildMealPlan::getStartDate,request.endDate())
                .ge(ChildMealPlan::getEndDate,request.startDate())).isEmpty()) throw new BusinessException("日期内已有膳食计划");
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

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public GenerationResult generate(long childId, Generate request) {
        permissions.require(childId, ChildAction.MANAGE_MEAL_PLAN);
        LocalDate start = request.startDate();
        LocalDate end = request.endDate() != null ? request.endDate()
                : start.plusDays(Objects.requireNonNullElse(request.days(), 7) - 1L);
        if(request.days()!=null && request.endDate()!=null && !start.plusDays(request.days()-1L).equals(end)) throw new BusinessException("days 与 endDate 不一致");
        if (end.isBefore(start) || end.isAfter(start.plusDays(13))) throw new BusinessException("生成范围为 1 至 14 天");
        validDates(childId, start, end);
        var types = request.mealTypes() == null ? EnumSet.of(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
                : request.mealTypes();
        if (types.isEmpty()) throw new BusinessException("请选择餐次");
        locks.lockChild(childId);
        var overlaps = plans.selectList(new LambdaQueryWrapper<ChildMealPlan>().eq(ChildMealPlan::getChildId,childId)
                .ne(ChildMealPlan::getPlanStatus,PlanStatus.CANCELLED)
                .le(ChildMealPlan::getStartDate,end).ge(ChildMealPlan::getEndDate,start));
        if (overlaps.size()>1) throw new BusinessException("日期范围内存在多个计划，请缩小范围");
        var plan = overlaps.isEmpty() ? null : overlaps.getFirst();
        if(plan!=null) checkExtension(plan,start,end);
        return compose(childId,start,end,types,plan,Boolean.TRUE.equals(request.overwriteExistingGeneratedMeals()),
                Boolean.TRUE.equals(request.dryRun()),request);
    }

    void checkExtension(ChildMealPlan plan, LocalDate start,LocalDate end){
        LocalDate first=start.isBefore(plan.getStartDate())?start:plan.getStartDate();
        LocalDate last=end.isAfter(plan.getEndDate())?end:plan.getEndDate();
        if(last.isAfter(first.plusDays(13)))throw new BusinessException("扩展后计划超过 14 天");
    }

    void extend(ChildMealPlan plan, LocalDate start,LocalDate end){
        checkExtension(plan,start,end);
        LocalDate first=plan.getStartDate(),last=plan.getEndDate();
        for(var d=start;d.isBefore(first);d=d.plusDays(1))createDay(plan,d);
        for(var d=last.plusDays(1);!d.isAfter(end);d=d.plusDays(1))createDay(plan,d);
        if(start.isBefore(first) || end.isAfter(last)){
            if(start.isBefore(first))plan.setStartDate(start);
            if(end.isAfter(last))plan.setEndDate(end);
            plan.setPlanType(PlanType.WEEKLY);
            plans.updateById(plan);
        }
    }

    private void requireEditable(ChildMealPlanMeal meal) {
        if (Boolean.TRUE.equals(meal.getLocked()) || "SCHOOL_MENU".equals(meal.getSourceType()))
            throw new BusinessException("餐次受保护，请通过学校菜单导入更新校方菜单");
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ChildMealPlanMeal lockMeal(long id, boolean value) {
        var meal=lockMealForWrite(id);
        var plan=required(days.selectById(meal.getMealPlanDayId()).getMealPlanId());
        permissions.require(plan.getChildId(),ChildAction.MANAGE_MEAL_PLAN);
        locks.lockChild(plan.getChildId());
        maintenance.setMealLock(id,value,SecurityUtils.currentUserIdOrNull());
        bump(plan,"LOCK_MEAL");
        return meal(id);
    }

    private LocalDate weekOf(LocalDate day){return day.minusDays(day.getDayOfWeek().getValue()-1L);}

    private record Slot(LocalDate date, MealType type) {}

    private GenerationResult compose(long childId, LocalDate start, LocalDate end, Set<MealType> types,
                                     ChildMealPlan plan, boolean overwrite, boolean preview, Generate options) {
        var byDate = new HashMap<LocalDate,ChildMealPlanDay>();
        var existing = new HashMap<Slot,MealView>();
        var weeklyUsage=new HashMap<LocalDate,Map<Long,Integer>>();
        var today = new HashMap<LocalDate,Set<Long>>();
        if (plan!=null) for (var d : view(plan).days()) {
            var date = d.day().getPlanDate();
            byDate.put(date,d.day());
            for (var m : d.meals()) {
                existing.put(new Slot(date,m.meal().getMealType()),m);
                for (var i : m.items()) if (i.getRecipeId()!=null) {
                    weeklyUsage.computeIfAbsent(weekOf(date),k->new HashMap<>()).merge(i.getRecipeId(),1,Integer::sum);
                    today.computeIfAbsent(date,k->new HashSet<>()).add(i.getRecipeId());
                }
            }
        }
        var settings=settingsService.get(childId);
        var pool = composition.candidates(childId).stream()
                .filter(r -> !settings.excludedRecipes().contains(r.getId()))
                .filter(r -> settings.maxCookMinutes()==null || r.getCookMinutes()!=null && r.getCookMinutes()<=settings.maxCookMinutes()).toList();
        var metadata=composition.metadata(pool);
        var ranking=composition.ranking(childId,pool,settings);
        var child=children.selectById(childId);
        var supplements=new LinkedHashMap<Slot,FoodItem>();
        var previews=new ArrayList<MealPreview>();
        var servingSizes=new HashMap<Slot,BigDecimal>();
        var age=(int)ages.calculate(child.getBirthday(),start).totalMonths();
        var foodPool=Boolean.FALSE.equals(settings.allowFoodSupplements())?List.<FoodItem>of():candidates(childId,new ArrayList<>());

        var choices = new LinkedHashMap<Slot,List<Recipe>>();
        var missing = new ArrayList<String>();
        var explanations = new ArrayList<String>();
        var warnings = new LinkedHashSet<String>();
        var templates = new EnumMap<MealType,Map<Integer,Set<RecipeType>>>(MealType.class);
        var templateTypes=EnumSet.copyOf(types);templateTypes.add(MealType.LUNCH);
        for(var type:templateTypes){
            var template=composition.slots(type);
            var custom=settings.templates().get(type);
            if(custom!=null){template.clear();for(var roles:custom)template.put(template.size()+1,roles);}
            templates.put(type,template);
        }
        for (var date=start; !date.isAfter(end); date=date.plusDays(1)) {
            var dayUsage = today.computeIfAbsent(date,k->new HashSet<>());
            var usage=weeklyUsage.computeIfAbsent(weekOf(date),k->new HashMap<>());
            var targets=dri.resolve(child,date);
            var knownIntake=new HashMap<Long,Double>();
            var actualTypes=Boolean.TRUE.equals(options.considerActualIntake())?
                    composition.actualIntake(childId,date,knownIntake):Set.<MealType>of();
            for(var entry:existing.entrySet()) if(!Boolean.FALSE.equals(options.considerPlannedNutrition()) &&
                    !actualTypes.contains(entry.getKey().type()) && entry.getKey().date().equals(date))
                for(var item:entry.getValue().items()) if(item.getRecipeId()!=null && item.getPlannedServingAmount()!=null)
                    ranking.accumulate(item.getRecipeId(),item.getPlannedServingAmount().doubleValue(),knownIntake);
            var requestedTypes=new TreeSet<>(types);
            if(date.getDayOfWeek().getValue()>=6 && settings.weekend()==PlanningSettingsService.Weekend.AUTO_GENERATE_LUNCH && types.contains(MealType.DINNER))
                requestedTypes.add(MealType.LUNCH);
            for (var type : requestedTypes) {
                if(type==MealType.LUNCH && date.getDayOfWeek().getValue()>=6 && settings.weekend()!=PlanningSettingsService.Weekend.AUTO_GENERATE_LUNCH)continue;
                var slot = new Slot(date,type);
                var prior = existing.get(slot);
                if (prior!=null && (!overwrite || prior.meal().getActualMealId()!=null || Boolean.TRUE.equals(prior.meal().getLocked()) ||
                        !"AUTO_GENERATED".equals(prior.meal().getSourceType()) ||
                        prior.items().stream().anyMatch(i -> Boolean.TRUE.equals(i.getLocked()) ||
                                i.getItemSource()!=PlanItemSource.AUTO_GENERATED))) {
                    warnings.add("EXISTING_MEAL_PRESERVED:"+date+":"+type);
                    continue;
                }
                if(type==MealType.DINNER && existing.containsKey(new Slot(date,MealType.LUNCH)) &&
                        existing.get(new Slot(date,MealType.LUNCH)).items().stream().anyMatch(i->i.getPlannedServingAmount()==null))
                    warnings.add("LUNCH_PORTION_UNKNOWN:"+date);
                if (type==MealType.DINNER && !existing.containsKey(new Slot(date,MealType.LUNCH))
                        && !choices.containsKey(new Slot(date,MealType.LUNCH))) warnings.add("LUNCH_CONTEXT_MISSING:"+date);
                var issues=new ArrayList<String>();
                var picks = RecipeCompositionService.select(type,templates.get(type),pool,metadata,
                        r->ranking.cost(r,Boolean.FALSE.equals(options.considerExistingMeals())?Set.of():dayUsage,usage,targets,knownIntake,options),issues);
                var dairy=foodPool.stream().filter(f->f.getFoodCategory()==com.familygrowth.nutrition.enums.FoodCategory.MILK &&
                        f.getDefaultBasisType()==NutritionBasisType.PER_100_ML).findFirst();
                if(type==MealType.BREAKFAST && dairy.isPresent() && !picks.isEmpty() && issues.remove("RECIPE_POOL_INSUFFICIENT:BREAKFAST:[MAIN_DISH]"))
                    supplements.put(slot,dairy.get());
                if(picks.size()+ (supplements.containsKey(slot)?1:0)<2 && issues.isEmpty())
                    foodPool.stream().filter(f->f.getFoodCategory()==com.familygrowth.nutrition.enums.FoodCategory.FRUIT)
                            .findFirst().ifPresent(f->supplements.put(slot,f));
                if(picks.size()+(supplements.containsKey(slot)?1:0)<2) issues.add("RECIPE_POOL_INSUFFICIENT:"+type+":COMPOSITION");
                if(picks.size()+(supplements.containsKey(slot)?1:0)>settings.maxItems())issues.add("TEMPLATE_EXCEEDS_MAX_ITEMS:"+type);
                missing.addAll(issues);
                var servings=ranking.servings(picks,targets,type);
                servingSizes.put(slot,servings);
                var estimates=new HashMap<Long,Double>();
                var dishes=new ArrayList<PlannedDish>();
                for(var r:picks){
                    ranking.accumulate(r.getId(),servings.doubleValue(),estimates);
                    dishes.add(new PlannedDish(r.getId(),null,r.getNameCn(),servings,null,null));
                }
                var extra=supplements.get(slot);
                if(extra!=null){
                    var portion=portions.recommend(extra,age);
                    dishes.add(new PlannedDish(null,extra.getId(),extra.getNameCn(),null,portion.grams(),portion.ml()));
                    var sample=new ChildMealPlanItem();sample.setFoodId(extra.getId());sample.setPlannedGrams(portion.grams());sample.setPlannedMl(portion.ml());
                    for(var nutrient:targets.keySet()){
                        var n=foodNutrient(sample,nutrient);if(n!=null)estimates.merge(nutrient,n.doubleValue(),Double::sum);
                    }
                }
                if(!actualTypes.contains(type) && !Boolean.FALSE.equals(options.considerPlannedNutrition()))
                    estimates.forEach((k,v)->knownIntake.merge(k,v,Double::sum));
                previews.add(new MealPreview(date,type,dishes,estimates));
                if(picks.stream().anyMatch(r->usage.getOrDefault(r.getId(),0)>=settings.weeklyRepeat()))
                    warnings.add("WEEKLY_REPEAT:"+date+":"+type);
                choices.put(slot,picks);
                for (var r : picks) { dayUsage.add(r.getId()); usage.merge(r.getId(),1,Integer::sum); }
                var names=picks.stream().map(Recipe::getNameCn).collect(Collectors.toCollection(ArrayList::new));
                if(supplements.containsKey(slot)) names.add(supplements.get(slot).getNameCn());
                explanations.add(date+" "+type+" · "+templates.get(type).values()+": "+String.join("、",names));
            }
        }
        Long id = plan==null ? null : plan.getId();
        if (!missing.isEmpty() || preview || choices.isEmpty())
            return new GenerationResult(missing.isEmpty(),id,missing.stream().distinct().toList(),List.copyOf(warnings),
                    explanations,plan==null ? null : view(plan),previews);
        if (plan==null) {
            plan = base(childId,start.equals(end)?PlanType.DAILY:PlanType.WEEKLY,start,end,
                    GenerationType.RULE_BASED,PlanStatus.GENERATED);
            plans.insert(plan);
        } else if(start.isBefore(plan.getStartDate()) || end.isAfter(plan.getEndDate())){
            extend(plan,start,end);
            for(var d:view(plan).days())byDate.put(d.day().getPlanDate(),d.day());
        }
        var changedDays = new LinkedHashSet<LocalDate>();
        for (var entry : choices.entrySet()) {
            var slot=entry.getKey();
            var day=byDate.get(slot.date());
            if (day==null) { day=createDay(plan,slot.date()); byDate.put(slot.date(),day); }
            var prior=existing.get(slot);
            var meal=prior==null ? createMeal(day,slot.type()) : prior.meal();
            meal.setSourceType("AUTO_GENERATED");
            meals.updateById(meal);
            if (prior!=null) prior.items().forEach(i -> items.deleteById(i.getId()));
            int index=0;
            for (var r : entry.getValue()) {
                var item=applyItem(new ChildMealPlanItem(),meal,plan,
                        new PlanItem(null,r.getId(),servingSizes.get(slot),null,null,null),PlanItemSource.AUTO_GENERATED);
                item.setSortOrder(index++);
                items.insert(item);
            }
            if(supplements.containsKey(slot)){
                var food=supplements.get(slot);
                var supplement=addFood(meal,food,portions.recommend(food,age),PlanItemSource.AUTO_GENERATED,false);
                supplement.setSortOrder(index);items.updateById(supplement);
            }
            changedDays.add(slot.date());
        }
        for (var date : changedDays) recalculate(byDate.get(date),child);
        plan.setPlanStatus(PlanStatus.GENERATED);
        plan.setGenerationExplanation(String.join("\n",explanations));
        bump(plan,"GENERATE_MEAL_PLAN");
        return new GenerationResult(true,plan.getId(),List.of(),List.copyOf(warnings),explanations,view(plan),previews);
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public GenerationResult regenerate(long id) {
        var plan=required(id);
        permissions.require(plan.getChildId(),ChildAction.MANAGE_MEAL_PLAN);
        locks.lockChild(plan.getChildId());
        return compose(plan.getChildId(),plan.getStartDate(),plan.getEndDate(),
                EnumSet.of(MealType.BREAKFAST,MealType.LUNCH,MealType.DINNER),plan,true,false,new Generate(plan.getStartDate(),1));
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public View confirm(long id) {
        var plan = lockPlan(id);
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

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void delete(long id) {
        var plan = lockPlan(id);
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

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ChildMealPlanItem add(long mealId, PlanItem request) {
        var meal = lockMealForWrite(mealId);
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        requireEditable(meal);
        var item = applyItem(new ChildMealPlanItem(), meal, plan, request, PlanItemSource.MANUAL);
        items.insert(item);
        recalculate(day, children.selectById(plan.getChildId()));
        changed(plan, "ADD_PLAN_ITEM");
        return item;
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ChildMealPlanItem update(long id, PlanItem request) {
        var item = lockItemForWrite(id);
        if (Boolean.TRUE.equals(item.getLocked())) throw new BusinessException("锁定的计划条目不能修改，请先解锁");
        var meal = meal(item.getMealPlanMealId());
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        requireEditable(meal);
        applyItem(item, meal, plan, request, PlanItemSource.REPLACED);
        maintenance.clearPreviousItemReferences(id);
        items.updateById(item);
        recalculate(day, children.selectById(plan.getChildId()));
        changed(plan, "UPDATE_PLAN_ITEM");
        return item;
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteItem(long id) {
        var item = lockItemForWrite(id);
        if (Boolean.TRUE.equals(item.getLocked())) throw new BusinessException("锁定的计划条目不能删除，请先解锁");
        var meal = meal(item.getMealPlanMealId());
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        requireEditable(meal);
        items.deleteById(id);
        recalculate(day, children.selectById(plan.getChildId()));
        changed(plan, "DELETE_PLAN_ITEM");
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ChildMealPlanItem lock(long id, boolean value) {
        var item = lockItemForWrite(id);
        var plan = planFor(item);
        permissions.require(plan.getChildId(), ChildAction.MANAGE_MEAL_PLAN);
        requireEditable(meal(item.getMealPlanMealId()));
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

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public com.familygrowth.nutrition.dto.NutritionViews.MealView recordAsEaten(long mealId) {
        var meal = lockMealForWrite(mealId);
        var day = days.selectById(meal.getMealPlanDayId());
        var plan = required(day.getMealPlanId());
        permissions.require(plan.getChildId(), ChildAction.EXECUTE_MEAL_PLAN);
        if (meal.getActualMealId() != null) return actualMeals.get(meal.getActualMealId());
        var requests = new ArrayList<NutritionRequests.Item>();
        for (var item : items.selectList(new LambdaQueryWrapper<ChildMealPlanItem>()
                .eq(ChildMealPlanItem::getMealPlanMealId, mealId))) {
            if (itemSafety(plan.getChildId(),item)!=AllergenSafety.SAFE || item.getPlannedServingAmount()==null)
                throw new BusinessException("请核实过敏风险和实际食用份量后单独记录");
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
            if(recipe.getVisibility()==RecipeVisibility.PRIVATE && !Objects.equals(recipe.getOwnerUserId(),SecurityUtils.currentUserIdOrNull())) throw new BusinessException("菜谱不可用");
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

    private List<FoodItem> candidates(long childId, List<String> reasons) {
        var preferenceRows = preferences.selectList(new LambdaQueryWrapper<ChildFoodPreference>()
                .eq(ChildFoodPreference::getChildId, childId));
        Set<Long> avoid = preferenceRows.stream().filter(row -> row.getFoodId() != null)
                .filter(row -> Set.of(PreferenceType.AVOID, PreferenceType.PARENT_RESTRICTED).contains(row.getPreferenceType()))
                .map(ChildFoodPreference::getFoodId).collect(Collectors.toSet());
        Set<Long> favorite = preferenceRows.stream().filter(row -> row.getFoodId() != null)
                .filter(row -> Set.of(PreferenceType.FAVORITE, PreferenceType.LIKE).contains(row.getPreferenceType()))
                .map(ChildFoodPreference::getFoodId).collect(Collectors.toSet());
        var eligible = new ArrayList<FoodItem>();
        int total = 0, avoided = 0, unknown = 0, risk = 0;
        for (long page = 1; ; page++) {
            var foods = catalog.search(childId,null, null, null, page, 100, false);
            for (var food : foods.records()) {
                total++;
                if (avoid.contains(food.getId()) || preferenceRows.stream().anyMatch(p -> p.getFoodCategory()==food.getFoodCategory() && Set.of(PreferenceType.AVOID,PreferenceType.PARENT_RESTRICTED).contains(p.getPreferenceType()))) {
                    avoided++;
                    continue;
                }
                switch (safety.food(childId, food.getId()).safety()) {
                    case SAFE -> eligible.add(food);
                    case UNKNOWN -> unknown++;
                    case CONFLICT, MAY_CONTAIN_RISK -> risk++;
                }
            }
            if (page >= foods.pages()) break;
        }
        if (eligible.isEmpty()) {
            if (total == 0) reasons.add("系统食品库中没有已启用的食品。请让管理员在营养管理中添加或启用食品，再生成计划。");
            if (avoided > 0) reasons.add(avoided + " 项食品已设置为回避或家长限制。请补充其他可用食品。");
            if (unknown > 0) reasons.add(unknown + " 项食品缺少与当前儿童相关的过敏原信息。请让管理员根据可靠的成分资料补全食品与过敏原的对应关系。");
            if (risk > 0) reasons.add(risk + " 项食品含有或可能含有需要回避的过敏原。请添加符合现有回避要求的替代食品。");
        }
        eligible.sort(Comparator.<FoodItem>comparingInt(food -> favorite.contains(food.getId()) ? 0 : 1)
                .thenComparing(FoodItem::getFoodCategory).thenComparing(FoodItem::getId));
        return eligible;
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

    ChildMealPlanDay createDay(ChildMealPlan plan, LocalDate date) {
        var day = new ChildMealPlanDay();
        day.setMealPlanId(plan.getId());
        day.setPlanDate(date);
        day.setStatus("ACTIVE");
        days.insert(day);
        return day;
    }

    void refreshNutrition(long child,ChildMealPlanDay day) { recalculate(day,children.selectById(child)); }

    ChildMealPlanMeal createMeal(ChildMealPlanDay day, MealType type) {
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
        if (item.getPlannedMl()==null && item.getPlannedGrams()==null) return null;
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
        if (item.getRecipeId() == null || item.getPlannedServingAmount()==null) return null;
        var row = recipeNutrition.selectOne(new LambdaQueryWrapper<RecipeNutritionValue>()
                .eq(RecipeNutritionValue::getRecipeId, item.getRecipeId())
                .eq(RecipeNutritionValue::getNutrientId, nutrientId));
        return row == null || row.getAmountPerServing()==null ? null : row.getAmountPerServing()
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

    private ChildMealPlan lockPlan(long id) {
        var plan=required(id);
        locks.lockChild(plan.getChildId());
        return required(id);
    }
    private ChildMealPlanMeal lockMealForWrite(long id) {
        lockPlan(days.selectById(meal(id).getMealPlanDayId()).getMealPlanId());
        return meal(id);
    }
    private ChildMealPlanItem lockItemForWrite(long id) {
        lockMealForWrite(item(id).getMealPlanMealId());
        return item(id);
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

    void bump(ChildMealPlan plan, String action) {
        plan.setVersion(plan.getVersion() + 1);
        plans.updateById(plan);
        audit.record(action, "MEAL_PLAN", plan.getId(), plan.getChildId(), "version=" + plan.getVersion());
    }

    private void validDates(long childId, LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start) || end.isAfter(start.plusDays(13))
                || end.isBefore(time.today(childId))) {
            throw new BusinessException("计划结束日期不能早于儿童当地今天，范围不得超过14天");
        }
    }
}
