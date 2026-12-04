package com.familygrowth.daily.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.*;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.ZonedDateTime;
import java.util.Set;

/** Both record and template reminders share one child/day dedup key. */
@Slf4j @Component @RequiredArgsConstructor
public class DailyReminderScheduler {
    private final ChildDailySettingMapper settings;
    private final ChildDailyTaskTemplateMapper templates;
    private final ChildDailyTaskMapper tasks;
    private final ChildTimeService time;
    private final DailyRecordService records;
    private final AlertService alerts;
    private final com.familygrowth.sleep.service.SleepTargetReminderService sleep;
    private final com.familygrowth.activity.service.ActivityReminderService activity;
    private final com.familygrowth.preventive.service.PreventiveReminderService preventive;
    private final com.familygrowth.development.service.DevelopmentReminderService development;

    @Scheduled(cron="${children-assistantor.daily.reminder-cron:0 * * * * *}")
    public void remind() {
        // A domain-wide scan failure must not suppress other domains or Daily reminders.
        try { sleep.scan(); } catch(Exception ex) { log.error("Sleep reminder scan failed",ex); }
        try { activity.scan(); } catch(Exception ex) { log.error("Activity reminder scan failed",ex); }
        try { preventive.scan(); } catch(Exception ex) { log.error("Preventive reminder scan failed",ex); }
        try { development.scan(); } catch(Exception ex) { log.error("Development reminder scan failed",ex); }
        long cursor=0;
        while(true) {
            var batch=settings.selectList(new LambdaQueryWrapper<ChildDailySetting>()
                    .eq(ChildDailySetting::getDailyCheckinEnabled,true)
                    .and(q->q.eq(ChildDailySetting::getDailyCheckinReminderEnabled,true)
                            .or().eq(ChildDailySetting::getMissingDataAlertEnabled,true))
                    .eq(ChildDailySetting::getStatus,"ACTIVE")
                    .gt(ChildDailySetting::getId,cursor).orderByAsc(ChildDailySetting::getId).last("LIMIT 200"));
            if(batch.isEmpty())break;
            for(var setting:batch)try { remind(setting); }
                catch(Exception ex){log.error("Daily reminder failed childId={}",setting.getChildId(),ex);}
            cursor=batch.getLast().getId();
        }
        cursor=0;
        while(true) {
            var batch=templates.selectList(new LambdaQueryWrapper<ChildDailyTaskTemplate>()
                    .eq(ChildDailyTaskTemplate::getReminderEnabled,true).eq(ChildDailyTaskTemplate::getEnabled,true)
                    .eq(ChildDailyTaskTemplate::getStatus,"ACTIVE").gt(ChildDailyTaskTemplate::getId,cursor)
                    .orderByAsc(ChildDailyTaskTemplate::getId).last("LIMIT 200"));
            if(batch.isEmpty())return;
            for(var template:batch)try { remindTask(template); }
                catch(Exception ex){log.error("Task reminder failed templateId={}",template.getId(),ex);}
            cursor=batch.getLast().getId();
        }
    }

    void remind(ChildDailySetting setting) {
        var now=time.zonedNow(setting.getChildId());
        if(setting.getDailyCheckinRemindTime()==null||now.toLocalTime().isBefore(setting.getDailyCheckinRemindTime()))return;
        var record=records.find(setting.getChildId(),now.toLocalDate());
        if(record==null&&Boolean.TRUE.equals(setting.getDailyCheckinReminderEnabled())) {
            send(setting.getChildId(),setting.getId(),now,AlertType.DAILY_CHECKIN_REMINDER,"今天还没有完成孩子的日常记录。");
        } else if(record!=null&&Boolean.TRUE.equals(setting.getMissingDataAlertEnabled())&&!"COMPLETED".equals(record.getRecordStatus())) {
            int missing=missing(record);
            if(missing>0)send(setting.getChildId(),setting.getId(),now,AlertType.DAILY_RECORD_INCOMPLETE,"今天还有 "+missing+" 项核心日常记录未填写，可打开每日记录继续补充。");
        }
    }

    void remindTask(ChildDailyTaskTemplate template) {
        var now=time.zonedNow(template.getChildId());
        if(template.getReminderTime()==null||now.toLocalTime().isBefore(template.getReminderTime()))return;
        var pending=tasks.selectCount(new LambdaQueryWrapper<ChildDailyTask>()
                .eq(ChildDailyTask::getChildId,template.getChildId()).eq(ChildDailyTask::getTemplateId,template.getId())
                .eq(ChildDailyTask::getTaskDate,now.toLocalDate())
                .in(ChildDailyTask::getTaskStatus,Set.of(DailyTaskStatus.PENDING,DailyTaskStatus.IN_PROGRESS)));
        if(pending>0)send(template.getChildId(),null,now,AlertType.DAILY_CHECKIN_REMINDER,"今天还有日常关注事项未完成，请查看每日任务。");
    }

    private void send(long childId,Long settingId,ZonedDateTime now,AlertType type,String content) {
        var event=new AlertEvent();event.setChildId(childId);event.setAlertType(type);
        event.setSourceType(SourceType.DAILY_SETTING);event.setSourceId(settingId);
        event.setAlertLevel(AlertLevel.NOTICE);event.setTitle("今日生活记录提醒");event.setContent(content);
        event.setScheduledAt(now.toLocalDateTime());event.setDedupKey("daily-checkin:"+childId+":"+now.toLocalDate());
        alerts.createAndNotify(event);
    }
    private int missing(ChildDailyRecord r) {
        int count=0;
        for(var status:new MealStatus[]{r.getBreakfastStatus(),r.getLunchStatus(),r.getDinnerStatus()})
            if(status==null||status==MealStatus.NOT_RECORDED)count++;
        for(var n:new Integer[]{r.getMilkMl(),r.getWaterMl(),r.getSleepMinutes(),r.getExerciseMinutes(),r.getOutdoorMinutes()})
            if(n==null)count++;
        return count;
    }
}
