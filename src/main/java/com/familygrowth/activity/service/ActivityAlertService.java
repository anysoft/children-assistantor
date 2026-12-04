package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.activity.reference.ActivityReferenceProvider;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.SourceType;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.daily.service.ChildTimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;
import java.time.temporal.WeekFields;
import java.util.List;

@Service @RequiredArgsConstructor
public class ActivityAlertService {
    private final ActivityTrendService trends;
    private final ActivityRuleEngine rules;
    private final ActivityRuleProperties config;
    private final ActivitySettingService settings;
    private final ActivityDailyMapper days;
    private final ActivityTargetMapper targets;
    private final ChildMapper children;
    private final List<ActivityReferenceProvider> providers;
    private final ChildTimeService time;
    private final AlertService alerts;

    public void evaluate(long childId){
        if(!config.isEnabled())return;
        var setting=settings.internal(childId);
        if(!Boolean.TRUE.equals(setting.getTrendAlertEnabled())&&!Boolean.TRUE.equals(setting.getScreenReminderEnabled()))return;
        var child=children.selectById(childId);if(child==null||!"ACTIVE".equals(child.getStatus()))return;
        var today=time.today(childId);var end=today.minusDays(1);
        var seven=trends.analyze(childId,end.minusDays(6),end,"7d");
        var thirty=trends.analyze(childId,end.minusDays(29),end,"30d");
        var daily=days.selectOne(new LambdaQueryWrapper<ActivityDaily>().eq(ActivityDaily::getChildId,childId).eq(ActivityDaily::getSummaryDate,today));
        var effective=targets.selectList(new LambdaQueryWrapper<ActivityTarget>().eq(ActivityTarget::getChildId,childId).eq(ActivityTarget::getStatus,"ACTIVE")
                .eq(ActivityTarget::getSourceType,"PARENT_DEFINED").le(ActivityTarget::getValidFrom,today)
                .and(w->w.isNull(ActivityTarget::getValidTo).or().ge(ActivityTarget::getValidTo,today)));
        var reference=providers.stream().filter(p->p.code().equals("WHO")).findFirst().orElseThrow().getActivityReference(child,today);
        var context=new ActivityRuleEngine.Context(child,daily,seven,thirty,reference,effective,setting);
        for(var candidate:rules.evaluate(context)){
            var event=new AlertEvent();event.setChildId(childId);event.setAlertType(candidate.type());event.setAlertLevel(candidate.level());
            event.setTitle(candidate.title());event.setContent(candidate.content());event.setSourceType(SourceType.CUSTOM);event.setSourceId(setting.getId());
            event.setScheduledAt(time.now(childId));
            String bucket=candidate.daily()?today.toString():today.get(WeekFields.ISO.weekBasedYear())+"-W"+today.get(WeekFields.ISO.weekOfWeekBasedYear());
            event.setDedupKey("activity:"+candidate.type()+":"+candidate.bucket()+":"+childId+":"+bucket);
            alerts.createAndNotify(event);
        }
    }
}
