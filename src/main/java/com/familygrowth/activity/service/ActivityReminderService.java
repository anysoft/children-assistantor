package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.ActivityTargetType;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.*;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.daily.service.ChildTimeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.*;

/** Runs from the existing Daily reminder scheduler; cursor batching and per-child failure isolation. */
@Service @RequiredArgsConstructor @Slf4j
public class ActivityReminderService {
    private final ActivitySettingMapper settings;
    private final ActivityTargetMapper targets;
    private final ActivityDailyMapper days;
    private final ChildTimeService time;
    private final ActivityTaskIntegrationService tasks;
    private final ActivityAlertService activityAlerts;
    private final AlertService alerts;
    private final ActivityRuleProperties rules;

    public void scan(){
        long cursor=0;
        while(true){
            var batch=settings.selectList(new LambdaQueryWrapper<ActivitySetting>().eq(ActivitySetting::getStatus,"ACTIVE")
                    .gt(ActivitySetting::getId,cursor).orderByAsc(ActivitySetting::getId).last("LIMIT 200"));
            if(batch.isEmpty())return;
            for(var setting:batch)try{remind(setting);}catch(Exception ex){log.error("Activity reminder failed childId={}",setting.getChildId(),ex);}
            cursor=batch.getLast().getId();
        }
    }
    public void remind(ActivitySetting setting){
        long child=setting.getChildId();var now=time.zonedNow(child);var today=now.toLocalDate();
        if(!today.equals(setting.getLastTaskDate())){
            tasks.refresh(child,today);
            settings.update(null,new LambdaUpdateWrapper<ActivitySetting>().eq(ActivitySetting::getId,setting.getId()).set(ActivitySetting::getLastTaskDate,today));
        }
        if(!rules.isEnabled())return;
        if(!now.toLocalTime().isBefore(LocalTime.of(7,0))&&!today.equals(setting.getLastRuleDate())){
            activityAlerts.evaluate(child);
            settings.update(null,new LambdaUpdateWrapper<ActivitySetting>().eq(ActivitySetting::getId,setting.getId()).set(ActivitySetting::getLastRuleDate,today));
        }
        if(!Boolean.TRUE.equals(setting.getOutdoorReminderEnabled())||setting.getOutdoorRemindTime()==null||now.toLocalTime().isBefore(setting.getOutdoorRemindTime()))return;
        var target=targets.selectOne(new LambdaQueryWrapper<ActivityTarget>().eq(ActivityTarget::getChildId,child)
                .eq(ActivityTarget::getTargetType,ActivityTargetType.OUTDOOR).eq(ActivityTarget::getSourceType,"PARENT_DEFINED")
                .eq(ActivityTarget::getStatus,"ACTIVE").le(ActivityTarget::getValidFrom,today)
                .and(w->w.isNull(ActivityTarget::getValidTo).or().ge(ActivityTarget::getValidTo,today)));
        if(target==null)return;
        var daily=days.selectOne(new LambdaQueryWrapper<ActivityDaily>().eq(ActivityDaily::getChildId,child).eq(ActivityDaily::getSummaryDate,today));
        if(daily==null||daily.getOutdoorMinutes()==null||daily.getOutdoorMinutes()>=target.getTargetValueMinutes())return;
        var event=new AlertEvent();event.setChildId(child);event.setAlertType(AlertType.OUTDOOR_TOO_LOW);event.setAlertLevel(AlertLevel.NOTICE);
        event.setTitle("今日户外活动提醒");event.setContent("已记录户外 "+daily.getOutdoorMinutes()+" 分钟，家庭目标 "+target.getTargetValueMinutes()+" 分钟。可结合天气与实际情况安排；记录可能尚未补全。");
        event.setSourceType(SourceType.CUSTOM);event.setSourceId(target.getId());event.setScheduledAt(today.atTime(setting.getOutdoorRemindTime()));
        event.setDedupKey("activity-outdoor:"+child+":"+today);alerts.createAndNotify(event);
    }
}
