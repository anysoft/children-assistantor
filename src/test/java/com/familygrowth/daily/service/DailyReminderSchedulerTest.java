package com.familygrowth.daily.service;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.mapper.*;
import com.familygrowth.daily.enums.MealStatus;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import java.time.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.assertj.core.api.Assertions.*;
class DailyReminderSchedulerTest {
    final ChildTimeService time=mock(ChildTimeService.class);
    final DailyRecordService records=mock(DailyRecordService.class);
    final AlertService alerts=mock(AlertService.class);
    final ChildDailyTaskMapper tasks=mock(ChildDailyTaskMapper.class);
    final DailyReminderScheduler scheduler=new DailyReminderScheduler(mock(ChildDailySettingMapper.class),mock(ChildDailyTaskTemplateMapper.class),tasks,time,records,alerts,mock(com.familygrowth.sleep.service.SleepTargetReminderService.class),mock(com.familygrowth.activity.service.ActivityReminderService.class),mock(com.familygrowth.preventive.service.PreventiveReminderService.class),mock(com.familygrowth.development.service.DevelopmentReminderService.class));
    final ZonedDateTime now=ZonedDateTime.of(2026,9,7,20,30,0,0,ZoneId.of("Asia/Shanghai"));
    ChildDailySetting setting(){var s=new ChildDailySetting();s.setId(2L);s.setChildId(1L);s.setDailyCheckinReminderEnabled(true);s.setDailyCheckinRemindTime(LocalTime.of(20,0));s.setMissingDataAlertEnabled(true);return s;}
    @BeforeEach void init(){when(time.zonedNow(1L)).thenReturn(now);}
    @Test void missingDayUsesChildDateAndOneCombinedKey(){
        scheduler.remind(setting());var event=ArgumentCaptor.forClass(AlertEvent.class);verify(alerts).createAndNotify(event.capture());
        assertThat(event.getValue().getDedupKey()).isEqualTo("daily-checkin:1:2026-09-07");
        assertThat(event.getValue().getAlertLevel()).isEqualTo(AlertLevel.NOTICE);
    }
    @Test void beforeTimeAndCompleteRecordDoNotNotify(){
        var s=setting();s.setDailyCheckinRemindTime(LocalTime.of(21,0));scheduler.remind(s);
        var r=new ChildDailyRecord();r.setRecordStatus("COMPLETED");when(records.find(1L,now.toLocalDate())).thenReturn(r);
        scheduler.remind(setting());verifyNoInteractions(alerts);
    }
    @Test void partialRecordProducesOneIncompleteNoticeNotPerField(){
        var r=new ChildDailyRecord();r.setMilkMl(0);r.setBreakfastStatus(MealStatus.SKIPPED);
        when(records.find(1L,now.toLocalDate())).thenReturn(r);scheduler.remind(setting());
        verify(alerts).createAndNotify(argThat(e->e.getAlertType()==AlertType.DAILY_RECORD_INCOMPLETE&&e.getContent().contains("6")));
    }
    @Test void missingRecordAndIncompleteRecordSwitchesAreIndependent(){
        var s=setting();s.setDailyCheckinReminderEnabled(false);
        scheduler.remind(s);verifyNoInteractions(alerts);
        var partial=new ChildDailyRecord();partial.setMilkMl(0);
        when(records.find(1L,now.toLocalDate())).thenReturn(partial);
        scheduler.remind(s);
        verify(alerts).createAndNotify(argThat(e->e.getAlertType()==AlertType.DAILY_RECORD_INCOMPLETE));
        clearInvocations(alerts);s.setMissingDataAlertEnabled(false);scheduler.remind(s);verifyNoInteractions(alerts);
    }
    @Test void domainScanFailuresDoNotSuppressDailyReminders(){
        var settings=mock(ChildDailySettingMapper.class);
        var templates=mock(ChildDailyTaskTemplateMapper.class);
        var sleep=mock(com.familygrowth.sleep.service.SleepTargetReminderService.class);
        var activity=mock(com.familygrowth.activity.service.ActivityReminderService.class);
        doThrow(new IllegalStateException("isolated sleep scan")).when(sleep).scan();
        doThrow(new IllegalStateException("isolated activity scan")).when(activity).scan();
        when(settings.selectList(any())).thenReturn(java.util.List.of(setting()),java.util.List.of());
        when(templates.selectList(any())).thenReturn(java.util.List.of());
        new DailyReminderScheduler(settings,templates,tasks,time,records,alerts,sleep,activity,mock(com.familygrowth.preventive.service.PreventiveReminderService.class),mock(com.familygrowth.development.service.DevelopmentReminderService.class)).remind();
        verify(activity).scan();
        verify(alerts).createAndNotify(argThat(e->e.getAlertType()==AlertType.DAILY_CHECKIN_REMINDER));
        verify(templates).selectList(any());
    }
}
