package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.activity.dto.ActivityTargetRequest;
import com.familygrowth.activity.entity.ActivityTarget;
import com.familygrowth.activity.mapper.ActivityTargetMapper;
import com.familygrowth.activity.reference.ActivityReferenceProvider;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActivityTargetService {
    private final ActivityTargetMapper targets;
    private final ChildDailyRecordMapper locks;
    private final ChildMapper children;
    private final ChildPermissionService permissions;
    private final ChildTimeService time;
    private final List<ActivityReferenceProvider> providers;
    private final AuditService audit;
    private final ActivityTaskIntegrationService tasks;
    private final ActivitySettingService settings;

    public List<ActivityTarget> list(long childId) {
        permissions.require(childId, ChildAction.VIEW_ACTIVITY);
        return targets.selectList(new LambdaQueryWrapper<ActivityTarget>().eq(ActivityTarget::getChildId, childId)
                .eq(ActivityTarget::getStatus, "ACTIVE").orderByDesc(ActivityTarget::getValidFrom).orderByDesc(ActivityTarget::getId));
    }

    public ActivityReferenceProvider.Reference reference(long childId, LocalDate date, String code) {
        permissions.require(childId, ChildAction.VIEW_ACTIVITY);
        var child = children.selectById(childId);
        if (child == null) throw new ResourceNotFoundException("儿童", childId);
        return providers.stream().filter(p -> p.code().equals(code)).findFirst()
                .orElseThrow(() -> new BusinessException("未装载此活动参考来源"))
                .getActivityReference(child, date == null ? time.today(childId) : date);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ActivityTarget create(long childId, ActivityTargetRequest request) {
        permissions.require(childId, ChildAction.MANAGE_ACTIVITY);
        locks.lockChild(childId);
        permissions.require(childId, ChildAction.MANAGE_ACTIVITY);
        var target = new ActivityTarget();
        target.setChildId(childId);
        target.setStatus("ACTIVE");
        target.setSourceType("PARENT_DEFINED");
        apply(target, request);
        validate(target);
        targets.insert(target);
        settings.ensure(childId);
        tasks.refresh(childId,time.today(childId));
        audit.record("CREATE_ACTIVITY_TARGET", "ACTIVITY_TARGET", target.getId(), childId, "type=" + target.getTargetType());
        return target;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ActivityTarget update(long id, ActivityTargetRequest request) {
        var target = locked(id);
        apply(target, request);
        validate(target);
        // Explicit nulls must clear a previously bounded end date or remark.
        targets.update(null, new LambdaUpdateWrapper<ActivityTarget>().eq(ActivityTarget::getId, id)
                .set(ActivityTarget::getTargetType, target.getTargetType())
                .set(ActivityTarget::getTargetValueMinutes, target.getTargetValueMinutes())
                .set(ActivityTarget::getValidFrom, target.getValidFrom()).set(ActivityTarget::getValidTo, target.getValidTo())
                .set(ActivityTarget::getRemark, target.getRemark())
                .set(ActivityTarget::getUpdatedBy, com.familygrowth.system.security.SecurityUtils.currentUser().id()));
        audit.record("UPDATE_ACTIVITY_TARGET", "ACTIVITY_TARGET", id, target.getChildId(), "type=" + target.getTargetType());
        tasks.refresh(target.getChildId(),time.today(target.getChildId()));
        return targets.selectById(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(long id) {
        var target = locked(id);
        targets.deleteById(id);
        tasks.refresh(target.getChildId(),time.today(target.getChildId()));
        audit.record("DELETE_ACTIVITY_TARGET", "ACTIVITY_TARGET", id, target.getChildId(), "type=" + target.getTargetType());
    }

    private ActivityTarget locked(long id) {
        var target = existing(id);
        permissions.require(target.getChildId(), ChildAction.MANAGE_ACTIVITY);
        locks.lockChild(target.getChildId());
        target = existing(id);
        permissions.require(target.getChildId(), ChildAction.MANAGE_ACTIVITY);
        if (!"PARENT_DEFINED".equals(target.getSourceType())) throw new BusinessException("只能修改家庭自定义目标");
        return target;
    }

    private ActivityTarget existing(long id) {
        var target = targets.selectById(id);
        if (target == null) throw new ResourceNotFoundException("活动目标", id);
        return target;
    }

    private void apply(ActivityTarget target, ActivityTargetRequest request) {
        target.setTargetType(request.targetType());
        target.setTargetValueMinutes(request.targetValueMinutes());
        target.setValidFrom(request.validFrom());
        target.setValidTo(request.validTo());
        target.setRemark(request.remark());
    }

    private void validate(ActivityTarget target) {
        if (target.getTargetType() == null || target.getTargetValueMinutes() == null || target.getTargetValueMinutes() < 0
                || target.getTargetValueMinutes() > 1440 || target.getValidFrom() == null
                || target.getValidTo() != null && target.getValidTo().isBefore(target.getValidFrom()))
            throw new BusinessException("目标值或生效日期范围无效");
        var query = new LambdaQueryWrapper<ActivityTarget>().eq(ActivityTarget::getChildId, target.getChildId())
                .eq(ActivityTarget::getTargetType, target.getTargetType()).eq(ActivityTarget::getSourceType, "PARENT_DEFINED")
                .eq(ActivityTarget::getStatus, "ACTIVE").ne(target.getId() != null, ActivityTarget::getId, target.getId())
                .le(target.getValidTo() != null, ActivityTarget::getValidFrom, target.getValidTo())
                .and(q -> q.isNull(ActivityTarget::getValidTo).or().ge(ActivityTarget::getValidTo, target.getValidFrom()));
        if (targets.selectCount(query) > 0) throw new BusinessException("同类家庭目标的生效日期不能重叠");
    }
}
