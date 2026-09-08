package com.familygrowth.nutrition.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.*;
import com.familygrowth.daily.service.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.nutrition.calculator.NutritionCalculator;
import com.familygrowth.nutrition.dto.NutritionRequests.Intake;
import com.familygrowth.nutrition.dto.NutritionViews.IntakeView;
import com.familygrowth.nutrition.entity.*;
import com.familygrowth.nutrition.enums.DataQuality;
import com.familygrowth.nutrition.mapper.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.*;
import java.time.LocalDate;
import java.util.*;

@Service @RequiredArgsConstructor
public class SupplementIntakeService {
    private final ChildSupplementIntakeMapper intakes;private final ChildSupplementIntakeNutrientMapper snapshots;private final ChildDailyRecordMapper locks;
    private final ChildDailyTaskMapper tasks;private final ChildDailyTaskTemplateMapper templates;private final ChildPermissionService permissions;private final FoodCatalogService catalog;
    private final NutritionCalculationService calculation;private final TimelineService timeline;private final AuditService audit;
    public List<IntakeView> list(long childId,LocalDate from,LocalDate to){permissions.require(childId,ChildAction.VIEW_NUTRITION);if(from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("日期范围无效");return intakes.selectList(new LambdaQueryWrapper<ChildSupplementIntake>().eq(ChildSupplementIntake::getChildId,childId).ge(from!=null,ChildSupplementIntake::getIntakeDate,from).le(to!=null,ChildSupplementIntake::getIntakeDate,to).orderByDesc(ChildSupplementIntake::getIntakeDate).orderByDesc(ChildSupplementIntake::getIntakeTime)).stream().map(this::view).toList();}
    @Transactional(isolation=Isolation.READ_COMMITTED) public IntakeView create(long childId,Intake r){permissions.require(childId,ChildAction.MANAGE_NUTRITION);calculation.validateDate(childId,r.intakeDate());locks.lockChild(childId);var detail=catalog.lockSupplement(r.supplementProductId());var p=detail.product();var x=new ChildSupplementIntake();x.setChildId(childId);x.setSupplementProductId(p.getId());x.setIntakeDate(r.intakeDate());x.setIntakeTime(r.intakeTime());x.setServingAmount(r.servingAmount());x.setProductName(p.getProductName());x.setVersionLabel(p.getVersionLabel());x.setDataSource(p.getDataSource());x.setRemark(r.remark());x.setStatus("ACTIVE");intakes.insert(x);
        for(var v:detail.nutrients())if(v.getAmountPerServing()!=null&&v.getDataQuality()!=DataQuality.UNKNOWN){var s=new ChildSupplementIntakeNutrient();s.setIntakeId(x.getId());s.setNutrientId(v.getNutrientId());s.setAmount(v.getAmountPerServing().multiply(r.servingAmount(),NutritionCalculator.MATH));s.setSourceSupplementNutrientId(v.getId());s.setDataQuality(v.getDataQuality());s.setCalculationVersion(NutritionCalculator.VERSION);s.setStatus("ACTIVE");snapshots.insert(s);}after(x);audit.record("CREATE_SUPPLEMENT_INTAKE","SUPPLEMENT_INTAKE",x.getId(),childId,"product="+p.getId());timeline.publishAt(childId,TimelineEventType.SUPPLEMENT,"已记录补充剂",p.getProductName()+" "+r.servingAmount()+"份","SUPPLEMENT_INTAKE",x.getId(),AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"supplement:"+x.getId(),SecurityUtils.currentUserIdOrNull(),java.time.LocalDateTime.of(r.intakeDate(),r.intakeTime()));return view(x);}
    @Transactional(isolation=Isolation.READ_COMMITTED) public void delete(long id){var x=intakes.selectById(id);if(x==null)throw new ResourceNotFoundException("补充剂摄入",id);permissions.require(x.getChildId(),ChildAction.MANAGE_NUTRITION);locks.lockChild(x.getChildId());intakes.deleteById(id);timeline.removeSource(x.getChildId(),"SUPPLEMENT_INTAKE",id);after(x);audit.record("DELETE_SUPPLEMENT_INTAKE","SUPPLEMENT_INTAKE",id,x.getChildId(),null);}
    @Transactional public ChildDailyTaskTemplate linkTask(long childId,long templateId,long productId){permissions.require(childId,ChildAction.MANAGE_NUTRITION);catalog.supplement(productId);var t=templates.selectById(templateId);if(t==null||!t.getChildId().equals(childId))throw new ResourceNotFoundException("每日任务模板",templateId);if(t.getTaskType()!=DailyTaskType.SUPPLEMENT)throw new BusinessException("只能关联补充剂任务");t.setSourceType("SUPPLEMENT_PRODUCT");t.setSourceId(productId);templates.updateById(t);audit.record("LINK_SUPPLEMENT_TASK","DAILY_TASK_TEMPLATE",templateId,childId,"product="+productId);return t;}
    private void after(ChildSupplementIntake x){calculation.recalculateDay(x.getChildId(),x.getIntakeDate());syncTasks(x.getChildId(),x.getIntakeDate());}
    private void syncTasks(long childId,LocalDate date){var todays=tasks.selectList(new LambdaQueryWrapper<ChildDailyTask>().eq(ChildDailyTask::getChildId,childId).eq(ChildDailyTask::getTaskDate,date).eq(ChildDailyTask::getTaskType,DailyTaskType.SUPPLEMENT).last("FOR UPDATE"));var all=intakes.selectList(new LambdaQueryWrapper<ChildSupplementIntake>().eq(ChildSupplementIntake::getChildId,childId).eq(ChildSupplementIntake::getIntakeDate,date));for(var t:todays){if("MANUAL".equals(t.getCompletionMode())||t.getTaskStatus()==DailyTaskStatus.SKIPPED||t.getTaskStatus()==DailyTaskStatus.CANCELLED)continue;BigDecimal actual=all.stream().filter(i->t.getSourceId()==null||"SUPPLEMENT_PRODUCT".equals(t.getSourceType())&&t.getSourceId().equals(i.getSupplementProductId())).map(ChildSupplementIntake::getServingAmount).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal target=t.getTargetValue()==null?BigDecimal.ONE:t.getTargetValue();boolean complete=actual.compareTo(target)>=0;tasks.update(null,new LambdaUpdateWrapper<ChildDailyTask>().eq(ChildDailyTask::getId,t.getId()).set(ChildDailyTask::getCompletedValue,actual).set(ChildDailyTask::getTaskStatus,complete?DailyTaskStatus.COMPLETED:DailyTaskStatus.IN_PROGRESS).set(ChildDailyTask::getCompletionMode,"AUTO").set(ChildDailyTask::getCompletedAt,complete?java.time.LocalDateTime.now():null).set(ChildDailyTask::getCompletedBy,complete?SecurityUtils.currentUserIdOrNull():null));}}
    private IntakeView view(ChildSupplementIntake i){return new IntakeView(i,snapshots.selectList(new LambdaQueryWrapper<ChildSupplementIntakeNutrient>().eq(ChildSupplementIntakeNutrient::getIntakeId,i.getId())));}
}
