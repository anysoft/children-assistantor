package com.familygrowth.nutrition.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.SourceType;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.children.entity.Child;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.enums.SummarySource;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.calculator.NutritionCalculator;
import com.familygrowth.nutrition.dto.NutritionViews.*;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.*;
import com.familygrowth.nutrition.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import static com.familygrowth.nutrition.calculator.NutritionCalculator.*;

@Service @RequiredArgsConstructor
public class NutritionCalculationService {
    private final ChildMealRecordMapper meals;
    private final ChildMealItemMapper items;
    private final ChildMealItemNutrientMapper itemValues;
    private final ChildSupplementIntakeMapper intakes;
    private final ChildSupplementIntakeNutrientMapper intakeValues;
    private final ChildNutritionDailyMapper days;
    private final ChildNutritionDailyValueMapper values;
    private final NutritionMaintenanceMapper maintenance;
    private final ChildDailyRecordMapper locks;
    private final ChildMapper children;
    private final ChildPermissionService permissions;
    private final ChildTimeService time;
    private final DailySummaryService dailySummary;
    private final FoodCatalogService catalog;
    private final DriEngine dri;
    private final NutritionProperties properties;
    private final NutritionRuleEngine rules;
    private final AlertService alerts;

    public Child validateDate(long childId,LocalDate date) {
        Child c=children.selectById(childId);if(c==null)throw new ResourceNotFoundException("儿童",childId);
        if(date==null||date.isBefore(c.getBirthday())||date.isAfter(time.today(childId)))throw new BusinessException("饮食日期须在出生日至儿童当地今天之间");return c;
    }
    public LocalDate today(long childId) {permissions.require(childId,ChildAction.VIEW_NUTRITION);return time.today(childId);}
    public Day day(long childId,LocalDate date) {permissions.require(childId,ChildAction.VIEW_NUTRITION);validateDate(childId,date);return readDay(childId,date);}
    public Week week(long childId) {permissions.require(childId,ChildAction.VIEW_NUTRITION);return readWeek(childId,time.today(childId));}
    /** Read-only historical summary: reports reuse the domain validity and averaging rules. */
    public Week range(long childId,LocalDate from,LocalDate to) {
        permissions.require(childId,ChildAction.VIEW_NUTRITION);validateDate(childId,from);validateDate(childId,to);
        if(from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>365)throw new BusinessException("营养汇总最多366天");
        var result=new ArrayList<Day>();for(LocalDate date=from;!date.isAfter(to);date=date.plusDays(1))result.add(readDay(childId,date));
        var summary=summarize(result,to);return new Week(from,to,result,summary.nutrients(),summary.foodDiversityDays());
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Day completeness(long childId,LocalDate date,boolean complete) {
        permissions.require(childId,ChildAction.MANAGE_NUTRITION);validateDate(childId,date);locks.lockChild(childId);
        var existing=findDay(childId,date);if(existing==null){existing=newDay(childId,date);days.insert(existing);}
        existing.setRecordingComplete(complete);days.updateById(existing);recalculateDay(childId,date);return readDay(childId,date);
    }
    /** Aggregates immutable intake snapshots, never the current food composition. Called within the child's write transaction. */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void recalculateDay(long childId,LocalDate date) {
        Child child=validateDate(childId,date);locks.lockChild(childId);
        var mealRows=mealRows(childId,date);var foodRows=itemRows(mealRows);
        var supplementRows=intakes.selectList(new LambdaQueryWrapper<ChildSupplementIntake>().eq(ChildSupplementIntake::getChildId,childId).eq(ChildSupplementIntake::getIntakeDate,date));
        var foodValues=foodRows.isEmpty()?List.<ChildMealItemNutrient>of():itemValues.selectList(new LambdaQueryWrapper<ChildMealItemNutrient>().in(ChildMealItemNutrient::getMealItemId,foodRows.stream().map(ChildMealItem::getId).toList()));
        var supplementValues=supplementRows.isEmpty()?List.<ChildSupplementIntakeNutrient>of():intakeValues.selectList(new LambdaQueryWrapper<ChildSupplementIntakeNutrient>().in(ChildSupplementIntakeNutrient::getIntakeId,supplementRows.stream().map(ChildSupplementIntake::getId).toList()));
        Set<Long> milkIds=foodRows.stream().filter(i->milk(i.getFoodType())).map(ChildMealItem::getId).collect(Collectors.toSet());
        var day=findDay(childId,date);if(day==null){day=newDay(childId,date);days.insert(day);}
        day.setFoodItemCount(foodRows.size());day.setMealCount(mealRows.size());day.setSupplementCount(supplementRows.size());
        day.setMilkManaged(Boolean.TRUE.equals(day.getMilkManaged())||!milkIds.isEmpty());
        day.setMilkMl(sum(foodRows.stream().filter(i->milkIds.contains(i.getId())).map(ChildMealItem::getCalculatedMl).toList()));
        if(day.getMilkMl()==null&&Boolean.TRUE.equals(day.getMilkManaged()))day.setMilkMl(BigDecimal.ZERO);
        day.setCalculationVersion(VERSION);day.setCalculationStatus(Boolean.TRUE.equals(day.getRecordingComplete())?"COMPLETE_RECORDING":"PARTIAL_RECORDING");day.setCalculatedAt(LocalDateTime.now());
        var refs=dri.resolve(child,date);maintenance.dailyValues(day.getId());int count=foodRows.size()+supplementRows.size();
        for(var definition:catalog.definitions()) {
            long nutrientId=definition.getId();var fv=foodValues.stream().filter(v->v.getNutrientId()==nutrientId&&v.getAmount()!=null).toList();
            var sv=supplementValues.stream().filter(v->v.getNutrientId()==nutrientId&&v.getAmount()!=null).toList();
            var value=new ChildNutritionDailyValue();value.setNutritionDailyId(day.getId());value.setNutrientId(nutrientId);
            value.setFoodAmount(sum(fv.stream().map(ChildMealItemNutrient::getAmount).toList()));
            value.setMilkAmount(sum(fv.stream().filter(v->milkIds.contains(v.getMealItemId())).map(ChildMealItemNutrient::getAmount).toList()));
            value.setSupplementAmount(sum(sv.stream().map(ChildSupplementIntakeNutrient::getAmount).toList()));
            value.setTotalAmount(sum(Arrays.asList(value.getFoodAmount(),value.getSupplementAmount())));value.setKnownItemCount(fv.size()+sv.size());
            value.setCoveragePercent(count==0?BigDecimal.ZERO:percent(BigDecimal.valueOf(value.getKnownItemCount()),BigDecimal.valueOf(count)));
            var ref=refs.get(nutrientId);if(ref!=null){value.setTargetAmount(ref.target());value.setUpperLimit(ref.upperLimit());value.setReferenceType(ref.type());value.setCustomTarget(ref.custom());value.setCompletionPercent(percent(value.getTotalAmount(),ref.target()));}
            value.setStatus("ACTIVE");values.insert(value);if(definition.getNutrientCode().equals("ENERGY_KCAL"))day.setEnergyKcal(value.getTotalAmount());
        }
        days.updateById(day);
        if(Boolean.TRUE.equals(day.getMilkManaged()))dailySummary.updateMilkSummary(childId,date,day.getMilkMl().setScale(0,RoundingMode.HALF_UP).intValueExact(),SummarySource.NUTRITION);
        var week=readWeek(childId,date);var today=week.days().getLast();
        for(var candidate:rules.evaluate(today,week)) {
            var alert=new AlertEvent();alert.setChildId(childId);alert.setAlertType(candidate.type());alert.setAlertLevel(candidate.level());alert.setSourceType(SourceType.CUSTOM);alert.setSourceId(day.getId());alert.setTitle(candidate.title());alert.setContent(candidate.content());alert.setScheduledAt(date.atStartOfDay());
            alert.setDedupKey("nutrition:"+childId+":"+candidate.type()+":"+candidate.nutrientCode()+":"+date.with(java.time.DayOfWeek.MONDAY));alerts.createAndNotify(alert);
        }
    }
    public List<ChildMealRecord> mealRows(long childId,LocalDate date) {return meals.selectList(new LambdaQueryWrapper<ChildMealRecord>().eq(ChildMealRecord::getChildId,childId).eq(ChildMealRecord::getMealDate,date).orderByAsc(ChildMealRecord::getMealTime));}
    private List<ChildMealItem> itemRows(List<ChildMealRecord> mealRows) {return mealRows.isEmpty()?List.of():items.selectList(new LambdaQueryWrapper<ChildMealItem>().in(ChildMealItem::getMealId,mealRows.stream().map(ChildMealRecord::getId).toList()));}
    private ChildNutritionDaily findDay(long childId,LocalDate date) {return days.selectOne(new LambdaQueryWrapper<ChildNutritionDaily>().eq(ChildNutritionDaily::getChildId,childId).eq(ChildNutritionDaily::getSummaryDate,date));}
    private ChildNutritionDaily newDay(long childId,LocalDate date) {var d=new ChildNutritionDaily();d.setChildId(childId);d.setSummaryDate(date);d.setRecordingComplete(false);d.setMilkManaged(false);d.setStatus("ACTIVE");return d;}
    private Day readDay(long childId,LocalDate date) {
        var day=findDay(childId,date);var defs=catalog.definitions();var refs=dri.resolve(children.selectById(childId),date);
        var stored=day==null?List.<ChildNutritionDailyValue>of():values.selectList(new LambdaQueryWrapper<ChildNutritionDailyValue>().eq(ChildNutritionDailyValue::getNutritionDailyId,day.getId()));
        Map<Long,ChildNutritionDailyValue> byId=stored.stream().collect(Collectors.toMap(ChildNutritionDailyValue::getNutrientId,v->v));var output=new ArrayList<NutrientView>();
        for(var d:defs){var v=byId.get(d.getId());var ref=refs.get(d.getId());BigDecimal actual=v==null?null:v.getTotalAmount();BigDecimal coverage=v==null?BigDecimal.ZERO:v.getCoveragePercent();
            output.add(new NutrientView(d.getId(),d.getNutrientCode(),d.getNutrientNameCn(),d.getDefaultUnit(),actual,v==null?null:v.getFoodAmount(),v==null?null:v.getMilkAmount(),v==null?null:v.getSupplementAmount(),ref==null?null:ref.target(),ref==null?null:percent(actual,ref.target()),coverage,ref==null?null:ref.type(),ref==null?null:ref.upperLimit(),ref!=null&&ref.custom(),ref==null?null:ref.sourceUrl(),day!=null&&Boolean.TRUE.equals(day.getRecordingComplete())&&actual!=null&&coverage.compareTo(properties.getMinimumCoverage())>=0));
        }
        var diversity=itemRows(mealRows(childId,date)).stream().collect(Collectors.groupingBy(ChildMealItem::getFoodCategory,()->new EnumMap<>(FoodCategory.class),Collectors.counting()));
        return new Day(date,day!=null&&Boolean.TRUE.equals(day.getRecordingComplete()),day==null?0:Objects.requireNonNullElse(day.getFoodItemCount(),0),day==null?0:Objects.requireNonNullElse(day.getSupplementCount(),0),day==null?null:day.getMilkMl(),output,diversity);
    }
    private Week readWeek(long childId,LocalDate to) {
        var result=new ArrayList<Day>();LocalDate birth=children.selectById(childId).getBirthday();
        for(LocalDate d=to.minusDays(6);!d.isAfter(to);d=d.plusDays(1))if(!d.isBefore(birth))result.add(readDay(childId,d));
        return summarize(result,to);
    }
    public static Week summarize(List<Day> days,LocalDate to) {
        var nutrients=new ArrayList<WeekNutrient>();Set<String> codes=new LinkedHashSet<>();days.forEach(d->d.nutrients().forEach(n->codes.add(n.code())));
        for(String code:codes){var all=days.stream().flatMap(d->d.nutrients().stream()).filter(n->n.code().equals(code)).toList();var valid=all.stream().filter(NutrientView::validDay).toList();var first=all.getFirst();
            nutrients.add(new WeekNutrient(code,first.name(),first.unit(),average(valid.stream().map(NutrientView::actual).toList()),average(valid.stream().map(NutrientView::target).toList()),average(valid.stream().map(NutrientView::completion).toList()),valid.size(),average(valid.stream().map(NutrientView::coverage).toList()),valid.stream().filter(n->n.target()!=null&&n.actual().compareTo(n.target())<0).count(),valid.stream().filter(n->n.upperLimit()!=null&&n.actual().compareTo(n.upperLimit())>0).count()));
        }
        Map<FoodCategory,Long> diversity=new EnumMap<>(FoodCategory.class);days.forEach(d->d.foodDiversity().keySet().forEach(c->diversity.merge(c,1L,Long::sum)));
        return new Week(to.minusDays(6),to,days,nutrients,diversity);
    }
    public static boolean milk(FoodType type) {return Set.of(FoodType.MILK,FoodType.FORMULA,FoodType.SPECIAL_MEDICAL_FORMULA).contains(type);}
}
