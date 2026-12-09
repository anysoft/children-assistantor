package com.familygrowth.planning.service;

import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.enums.MealType;
import com.familygrowth.nutrition.service.FoodCatalogService;
import com.familygrowth.planning.entity.*;
import com.familygrowth.planning.enums.*;
import com.familygrowth.planning.mapper.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.familygrowth.notification.domain.NotificationRequest;
import com.familygrowth.notification.service.NotificationService;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SchoolMenuImportService {
    public record Item(Long recipeId, @Size(max=500) String recipeName, Long foodId,
                       @Size(max=500) String foodName, @Positive BigDecimal servingQuantity, String servingUnit) {}
    public record Meal(@NotNull MealType mealType,@NotEmpty @Size(max=40) List<@NotNull @Valid Item> items) {}
    public record Day(@NotNull LocalDate date,@NotEmpty @Size(max=5) List<@NotNull @Valid Meal> meals) {}
    public record Request(@NotNull LocalDate startDate,@NotNull LocalDate endDate,Boolean dryRun,
                          @NotEmpty @Size(max=14) List<@NotNull @Valid Day> days) {}
    public record Candidate(Long recipeId,String name) {}
    public record Result(Long mealPlanId,int importedDays,int importedMeals,int matchedRecipeCount,int matchedFoodCount,
                         List<String> unmatchedItems,List<String> ambiguousItems,List<String> allergyConflicts,
                         List<String> unknownAllergenItems,Map<String,List<Candidate>> candidateMatches,String nutritionCoverage,List<String> skippedMeals,List<String> warnings) {}

    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final MealPlanService plans;
    private final RecipeService recipes;
    private final FoodCatalogService foods;
    private final AllergenSafetyService safety;
    private final ChildMealPlanItemMapper items;
    private final ChildMealPlanMealMapper meals;
    private final PlanningMaintenanceMapper maintenance;
    private final JdbcTemplate db;
    private final NotificationService notifications;

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Result run(long child,Request request) {
        permissions.require(child, ChildAction.MANAGE_MEAL_PLAN);
        locks.lockChild(child);
        var start=request.startDate();
        var end=request.endDate();
        if (end.isBefore(start) || end.isAfter(start.plusDays(13))) throw new BusinessException("导入范围为 1 至 14 天");
        var overlap=plans.list(child).stream().filter(p -> p.getPlanStatus()!=PlanStatus.CANCELLED &&
                !p.getEndDate().isBefore(start) && !p.getStartDate().isAfter(end)).toList();
        if (overlap.size()>1) throw new BusinessException("导入范围与多个计划重叠");
        ChildMealPlan plan=overlap.isEmpty()?null:overlap.getFirst();
        if(plan!=null)plans.checkExtension(plan,start,end);
        boolean preview=Boolean.TRUE.equals(request.dryRun());
        if(plan==null && !preview) plan=plans.createRange(child,new com.familygrowth.planning.dto.PlanningRequests.Plan(
                PlanType.WEEKLY,start,end,null)).plan();
        if(plan!=null && !preview)plans.extend(plan,start,end);
        var existing=new HashMap<LocalDate,MealPlanService.DayView>();
        if(plan!=null) for(var d:plans.get(plan.getId()).days()) existing.put(d.day().getPlanDate(),d);
        var visible=recipes.list();
        var candidates=new LinkedHashMap<String,List<Candidate>>();
        var unmatched=new ArrayList<String>(); var ambiguous=new ArrayList<String>();
        var conflicts=new ArrayList<String>(); var unknown=new ArrayList<String>(); var skipped=new ArrayList<String>();
        var seen=new HashSet<String>(); var touched=new HashSet<LocalDate>(); var warnings=new LinkedHashSet<String>();
        int count=0,recipeCount=0,foodCount=0;
        for(var day:request.days()) for(var incoming:day.meals()) {
            String slot=day.date()+" "+incoming.mealType();
            if(day.date().isBefore(start)||day.date().isAfter(end)||!seen.add(slot))
                throw new BusinessException("超出范围或重复餐次："+slot);
            var d=existing.get(day.date());
            var prior=d==null?null:d.meals().stream().filter(m->m.meal().getMealType()==incoming.mealType()).findFirst().orElse(null);
            if(prior!=null && (!"SCHOOL_MENU".equals(prior.meal().getSourceType()) || prior.meal().getActualMealId()!=null)) {
                skipped.add(slot); continue;
            }
            var entries=new ArrayList<ChildMealPlanItem>();
            for(var input:incoming.items()) {
                var entry=new ChildMealPlanItem();
                boolean food=input.foodId()!=null || input.foodName()!=null;
                if(food && (input.recipeId()!=null || input.recipeName()!=null)) throw new BusinessException("每项只能引用一种菜谱或食品");
                Long id=food?input.foodId():input.recipeId();
                String name=food?input.foodName():input.recipeName();
                if(id==null && (name==null||name.isBlank())) throw new BusinessException("请填写菜单项名称或 ID");
                if(!food) {
                    var matches=visible.stream().filter(r->id!=null?r.getId().equals(id):r.getNameCn().equals(name)).toList();
                    if(matches.isEmpty() && id==null) {
                        var aliases=db.queryForList("SELECT recipe_id FROM recipe_alias WHERE alias_name=?",Long.class,name);
                        matches=visible.stream().filter(r->aliases.contains(r.getId())).toList();
                    }
                    if(id!=null && matches.isEmpty()) throw new BusinessException("菜谱不可用");
                    if(matches.size()==1) {
                        var r=matches.getFirst();entry.setRecipeId(r.getId());entry.setRecipeName(name==null?r.getNameCn():name);recipeCount++;
                    } else {
                        entry.setRecipeName(name);
                        String label=slot+" "+name;
                        (matches.isEmpty()?unmatched:ambiguous).add(label);
                        var hints=matches.isEmpty()?visible.stream().filter(r->r.getNameCn().contains(name)||name.contains(r.getNameCn())).toList():matches;
                        candidates.put(label,hints.stream().limit(10).map(r->new Candidate(r.getId(),r.getNameCn())).toList());
                    }
                } else {
                    var matches=foods.search(child,name,null,null,1,100,false).records().stream()
                            .filter(f->name!=null && name.equals(f.getNameCn())).toList();
                    var f=id!=null?foods.food(id).food():matches.size()==1?matches.getFirst():null;
                    if(f!=null && (f.getOwnerChildId()!=null && f.getOwnerChildId()!=child || !"ACTIVE".equals(f.getStatus()))) throw new BusinessException("食品不可用");
                    entry.setFoodName(name==null && f!=null?f.getNameCn():name);
                    if(f!=null){entry.setFoodId(f.getId()); foodCount++;}
                    else (matches.isEmpty()?unmatched:ambiguous).add(slot+" "+name);
                }
                var risk=entry.getRecipeId()!=null?safety.recipe(child,entry.getRecipeId()).safety():
                        entry.getFoodId()!=null?safety.food(child,entry.getFoodId()).safety():AllergenSafety.UNKNOWN;
                String label=slot+" "+(food?entry.getFoodName():entry.getRecipeName());
                if(risk==AllergenSafety.UNKNOWN) unknown.add(label);
                else if(risk!=AllergenSafety.SAFE) conflicts.add(label);
                if(input.servingQuantity()==null) warnings.add("PORTION_UNKNOWN:"+slot);
                else {
                    var unit=input.servingUnit();
                    if(!food && "SERVING".equals(unit)) entry.setPlannedServingAmount(input.servingQuantity());
                    else if(food && ("G".equals(unit)||"ML".equals(unit))) {
                        if("G".equals(unit)) entry.setPlannedGrams(input.servingQuantity()); else entry.setPlannedMl(input.servingQuantity());
                        entry.setPlannedServingAmount(input.servingQuantity());
                    } else throw new BusinessException("菜谱份量使用 SERVING，食品使用 G 或 ML");
                }
                entry.setSortOrder(entries.size());entry.setItemSource(PlanItemSource.SCHOOL_MENU);
                entry.setLocked(true);entry.setStatus("ACTIVE");entry.setRemark(risk.name());entries.add(entry);
            }
            count++;touched.add(day.date());
            if(preview) continue;
            if(d==null){
                var created=plans.createDay(plan,day.date());
                d=new MealPlanService.DayView(created,new ArrayList<>(),List.of());existing.put(day.date(),d);
            }
            var m=prior==null?plans.createMeal(d.day(),incoming.mealType()):prior.meal();
            m.setSourceType("SCHOOL_MENU");meals.updateById(m);
            maintenance.setMealLock(m.getId(),true,com.familygrowth.system.security.SecurityUtils.currentUserIdOrNull());
            if(prior!=null) prior.items().forEach(i->items.deleteById(i.getId()));
            entries.forEach(e->{e.setMealPlanMealId(m.getId());items.insert(e);});
        }
        if(!preview && !touched.isEmpty()){
            for(var date:touched) plans.refreshNutrition(child,existing.get(date).day());
            plans.bump(plan,"IMPORT_SCHOOL_MENU");
        }
        if(!preview && (!unknown.isEmpty() || !conflicts.isEmpty())) {
            String digest=com.familygrowth.notification.service.NotificationStore.hash(String.join("|",conflicts)+";"+String.join("|",unknown));
            notifications.submit(NotificationRequest.builder().eventType("MEAL_PLAN_ALLERGY_CONFLICT").category(Category.NUTRITION)
                    .level(Level.WARNING).childId(child).sourceType("MEAL_PLAN").sourceId(plan.getId())
                    .recipientPolicy(RecipientPolicy.ALL_AUTHORIZED_GUARDIANS).templateCode("BUSINESS_ALERT")
                    .templateVariables(Map.of("title","学校菜单需要核对","content","本次菜单有 "+conflicts.size()+" 项过敏风险，"
                            +unknown.size()+" 项过敏信息未知。请查看学校菜品并与校方核实。"))
                    .dedupKey("school-risk:"+plan.getId()+":"+digest).build());
        }
        return new Result(plan==null?null:plan.getId(),touched.size(),count,recipeCount,foodCount,unmatched,ambiguous,
                conflicts,unknown,candidates,warnings.isEmpty()?"NOT_ASSESSED":"UNKNOWN_PORTIONS",skipped,List.copyOf(warnings));
    }
}
