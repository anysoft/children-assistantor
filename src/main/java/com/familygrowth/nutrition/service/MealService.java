package com.familygrowth.nutrition.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.calculator.NutritionCalculator;
import com.familygrowth.nutrition.dto.NutritionRequests.*;
import com.familygrowth.nutrition.dto.NutritionViews.*;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.*;
import com.familygrowth.nutrition.mapper.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.*;
import java.time.*;
import java.util.*;
import static com.familygrowth.nutrition.calculator.NutritionCalculator.*;

@Service @RequiredArgsConstructor
public class MealService {
    private final ChildMealRecordMapper meals;private final ChildMealItemMapper items;private final ChildMealItemNutrientMapper snapshots;
    private final ChildDailyRecordMapper locks;private final ChildPermissionService permissions;private final FoodCatalogService catalog;
    private final NutritionCalculator calculator;private final NutritionCalculationService calculation;private final TimelineService timeline;private final AuditService audit;

    public List<MealView> list(long childId,LocalDate date){permissions.require(childId,ChildAction.VIEW_NUTRITION);calculation.validateDate(childId,date);return calculation.mealRows(childId,date).stream().map(this::view).toList();}
    public MealView get(long id){var meal=required(id);permissions.require(meal.getChildId(),ChildAction.VIEW_NUTRITION);return view(meal);}
    @Transactional(isolation=Isolation.READ_COMMITTED) public MealView create(long childId,Meal r){permissions.require(childId,ChildAction.MANAGE_NUTRITION);calculation.validateDate(childId,r.mealDate());locks.lockChild(childId);validate(r);
        var meal=new ChildMealRecord();copy(r,meal);meal.setChildId(childId);meal.setStatus("ACTIVE");meals.insert(meal);addAll(meal,r.items()==null?List.of():r.items());after(meal,"CREATE_MEAL");return view(meal);}
    @Transactional(isolation=Isolation.READ_COMMITTED) public MealView update(long id,Meal r){var meal=required(id);permissions.require(meal.getChildId(),ChildAction.MANAGE_NUTRITION);calculation.validateDate(meal.getChildId(),r.mealDate());locks.lockChild(meal.getChildId());LocalDate old=meal.getMealDate();validate(r);copy(r,meal);meals.updateById(meal);
        if(r.items()!=null){for(var item:activeItems(id))items.deleteById(item.getId());addAll(meal,r.items());}
        after(meal,"UPDATE_MEAL");if(!old.equals(r.mealDate()))calculation.recalculateDay(meal.getChildId(),old);return view(meal);}
    @Transactional(isolation=Isolation.READ_COMMITTED) public void delete(long id){var meal=required(id);permissions.require(meal.getChildId(),ChildAction.MANAGE_NUTRITION);locks.lockChild(meal.getChildId());meals.deleteById(id);items.delete(new LambdaQueryWrapper<ChildMealItem>().eq(ChildMealItem::getMealId,id));timeline.removeSource(meal.getChildId(),"MEAL",id);audit.record("DELETE_MEAL","MEAL",id,meal.getChildId(),null);calculation.recalculateDay(meal.getChildId(),meal.getMealDate());}
    @Transactional(isolation=Isolation.READ_COMMITTED) public ItemView add(long mealId,Item r){var meal=required(mealId);permissions.require(meal.getChildId(),ChildAction.MANAGE_NUTRITION);locks.lockChild(meal.getChildId());var item=snapshot(meal,r,catalog.lockFood(r.foodId()));after(meal,"ADD_MEAL_ITEM");return itemView(item);}
    @Transactional(isolation=Isolation.READ_COMMITTED) public ItemView updateItem(long id,Item r){var old=requiredItem(id);var meal=required(old.getMealId());permissions.require(meal.getChildId(),ChildAction.MANAGE_NUTRITION);locks.lockChild(meal.getChildId());items.deleteById(id);var current=snapshot(meal,r,catalog.lockFood(r.foodId()));after(meal,"UPDATE_MEAL_ITEM");return itemView(current);}
    @Transactional(isolation=Isolation.READ_COMMITTED) public void deleteItem(long id){var item=requiredItem(id);var meal=required(item.getMealId());permissions.require(meal.getChildId(),ChildAction.MANAGE_NUTRITION);locks.lockChild(meal.getChildId());items.deleteById(id);after(meal,"DELETE_MEAL_ITEM");}
    @Transactional(isolation=Isolation.READ_COMMITTED) public MealView quickMilk(long childId,long foodId,BigDecimal ml){var food=catalog.food(foodId).food();if(!NutritionCalculationService.milk(food.getFoodType()))throw new BusinessException("快速奶量只能选择牛奶或配方产品");var unit=food.getFoodType()==FoodType.MILK?InputUnit.ML:InputUnit.PREPARED_ML;var r=new Meal(calculation.today(childId),LocalTime.now(),MealType.OTHER,"快速记录奶量",null,List.of(new Item(foodId,ml,unit,null,null,null)));return create(childId,r);}
    private void addAll(ChildMealRecord meal,List<Item> requests){var details=catalog.lockFoods(requests.stream().map(Item::foodId).toList());for(var r:requests)snapshot(meal,r,details.get(r.foodId()));}
    private ChildMealItem snapshot(ChildMealRecord meal,Item r,FoodCatalogService.FoodDetail detail){var food=detail.food();if(food.getOwnerChildId()!=null&&!food.getOwnerChildId().equals(meal.getChildId()))throw new BusinessException("该食品不属于当前儿童");FoodServing serving=detail.servingFor(r.inputUnit(),r.servingId());
        FoodPreparationRule prep=r.preparationRuleId()==null?detail.preparations().stream().filter(p->Boolean.TRUE.equals(p.getIsDefault())).findFirst().orElse(null):detail.preparations().stream().filter(p->p.getId().equals(r.preparationRuleId())).findFirst().orElseThrow(()->new BusinessException("冲调规则不属于该食品"));
        if(r.inputUnit()==InputUnit.PREPARED_ML&&!NutritionCalculationService.milk(food.getFoodType()))throw new BusinessException("冲调后毫升仅适用于奶粉/配方");
        var q=calculator.quantity(r.inputAmount(),r.inputUnit(),serving,prep);var item=new ChildMealItem();item.setMealId(meal.getId());item.setChildId(meal.getChildId());item.setFoodId(food.getId());item.setInputAmount(r.inputAmount());item.setInputUnit(r.inputUnit());item.setServingId(serving==null?null:serving.getId());item.setPreparationRuleId(prep==null?null:prep.getId());item.setCalculatedGrams(q.grams());item.setCalculatedMl(q.ml());item.setQuantityQuality(q.quality());item.setFoodName(food.getNameCn());item.setFoodType(food.getFoodType());item.setFoodCategory(food.getFoodCategory());item.setVersionLabel(food.getVersionLabel());item.setDataSource(food.getDataSource());item.setRemark(r.remark());item.setStatus("ACTIVE");items.insert(item);
        for(var v:calculator.food(detail.nutrients(),q,food.getDefaultBasisType())){var s=new ChildMealItemNutrient();s.setMealItemId(item.getId());s.setNutrientId(v.nutrientId());s.setAmount(v.amount());s.setSourceFoodNutrientId(v.sourceId());s.setDataQuality(v.quality());s.setCalculationVersion(NutritionCalculator.VERSION);s.setStatus("ACTIVE");snapshots.insert(s);}return item;}
    private void after(ChildMealRecord m,String action){calculation.recalculateDay(m.getChildId(),m.getMealDate());audit.record(action,"MEAL",m.getId(),m.getChildId(),"date="+m.getMealDate());String title=activeItems(m.getId()).stream().anyMatch(i->NutritionCalculationService.milk(i.getFoodType()))?"已记录奶量":"已记录"+m.getTitle();timeline.publishAt(m.getChildId(),title.contains("奶量")?TimelineEventType.MILK:TimelineEventType.MEAL,title,m.getTitle(),"MEAL",m.getId(),AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"meal:"+m.getId(),SecurityUtils.currentUserIdOrNull(),LocalDateTime.of(m.getMealDate(),m.getMealTime()));}
    private MealView view(ChildMealRecord m){var iv=activeItems(m.getId()).stream().map(this::itemView).toList();BigDecimal energy=sum(iv.stream().flatMap(v->v.nutrients().stream()).filter(v->nutrientCode(v.getNutrientId()).equals("ENERGY_KCAL")).map(ChildMealItemNutrient::getAmount).toList());BigDecimal weight=sum(iv.stream().map(v->v.item().getCalculatedGrams()).toList());return new MealView(m,iv,energy,weight,energy==null||weight==null||weight.signum()==0?null:scale(energy,HUNDRED,weight),iv.stream().anyMatch(v->v.item().getQuantityQuality()==QuantityQuality.ESTIMATED));}
    private String nutrientCode(long id){return catalog.definitionMap().get(id).getNutrientCode();}
    private ItemView itemView(ChildMealItem i){return new ItemView(i,snapshots.selectList(new LambdaQueryWrapper<ChildMealItemNutrient>().eq(ChildMealItemNutrient::getMealItemId,i.getId())));}
    private List<ChildMealItem> activeItems(long id){return items.selectList(new LambdaQueryWrapper<ChildMealItem>().eq(ChildMealItem::getMealId,id));}
    private ChildMealRecord required(long id){var x=meals.selectById(id);if(x==null)throw new ResourceNotFoundException("饮食记录",id);return x;}private ChildMealItem requiredItem(long id){var x=items.selectById(id);if(x==null)throw new ResourceNotFoundException("饮食条目",id);return x;}
    private void validate(Meal r){if(r.mealDate()==null||r.mealTime()==null||r.mealType()==null)throw new BusinessException("用餐日期、时间和类型不能为空");}
    private void copy(Meal r,ChildMealRecord m){m.setMealDate(r.mealDate());m.setMealTime(r.mealTime());m.setMealType(r.mealType());m.setTitle(r.title());m.setRemark(r.remark());m.setStatus("ACTIVE");}
}
