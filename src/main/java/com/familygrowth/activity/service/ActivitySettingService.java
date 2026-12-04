package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.dto.ActivitySettingRequest;
import com.familygrowth.activity.entity.ActivitySetting;
import com.familygrowth.activity.mapper.ActivitySettingMapper;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.LocalTime;

@Service @RequiredArgsConstructor
public class ActivitySettingService {
    private final ActivitySettingMapper settings;
    private final ChildDailyRecordMapper locks;
    private final ChildPermissionService permissions;
    private final AuditService audit;

    public ActivitySetting get(long childId){permissions.require(childId,ChildAction.VIEW_ACTIVITY);return internal(childId);}
    public ActivitySetting internal(long childId){var row=find(childId);return row==null?defaults(childId):row;}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ActivitySetting ensure(long childId){locks.lockChild(childId);var row=find(childId);if(row==null){row=defaults(childId);settings.insert(row);}return row;}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ActivitySetting save(long childId,ActivitySettingRequest r){
        permissions.require(childId,ChildAction.MANAGE_ACTIVITY);locks.lockChild(childId);permissions.require(childId,ChildAction.MANAGE_ACTIVITY);
        if(r.screenReminderEnabled()==null||r.outdoorReminderEnabled()==null||r.trendAlertEnabled()==null||r.outdoorRemindTime()==null
                ||r.screenWarningPercent()==null||r.screenWarningPercent()<1||r.screenWarningPercent()>100)throw new BusinessException("活动提醒设置无效");
        var row=ensure(childId);row.setScreenReminderEnabled(r.screenReminderEnabled());row.setOutdoorReminderEnabled(r.outdoorReminderEnabled());
        row.setTrendAlertEnabled(r.trendAlertEnabled());row.setScreenWarningPercent(r.screenWarningPercent());row.setOutdoorRemindTime(r.outdoorRemindTime());
        settings.updateById(row);audit.record("UPDATE_ACTIVITY_SETTINGS","ACTIVITY_SETTING",row.getId(),childId,"reminder preferences");return row;
    }
    private ActivitySetting find(long childId){return settings.selectOne(new LambdaQueryWrapper<ActivitySetting>().eq(ActivitySetting::getChildId,childId));}
    private ActivitySetting defaults(long childId){
        var row=new ActivitySetting();row.setChildId(childId);row.setStatus("ACTIVE");row.setScreenReminderEnabled(false);row.setOutdoorReminderEnabled(false);
        row.setTrendAlertEnabled(true);row.setScreenWarningPercent(80);row.setOutdoorRemindTime(LocalTime.of(17,0));return row;
    }
}
