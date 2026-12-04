package com.familygrowth.activity;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.activity.service.*;
import com.familygrowth.alert.enums.*;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.daily.service.ChildTimeService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ActivityReminderTest {
    private final ActivitySettingMapper settings=mock(ActivitySettingMapper.class);
    private final ActivityTargetMapper targets=mock(ActivityTargetMapper.class);
    private final ActivityDailyMapper days=mock(ActivityDailyMapper.class);
    private final ChildTimeService time=mock(ChildTimeService.class);
    private final ActivityTaskIntegrationService tasks=mock(ActivityTaskIntegrationService.class);
    private final ActivityAlertService rules=mock(ActivityAlertService.class);
    private final AlertService alerts=mock(AlertService.class);
    private final ActivityReminderService service=new ActivityReminderService(settings,targets,days,time,tasks,rules,alerts,new ActivityRuleProperties());
    private final ZonedDateTime now=ZonedDateTime.of(2026,9,8,17,0,0,0,ZoneId.of("Asia/Shanghai"));
    @BeforeEach void init(){
        for(var type:List.of(ActivitySetting.class,ActivityTarget.class,ActivityDaily.class))TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(),""),type);
        when(time.zonedNow(1L)).thenReturn(now);
    }
    private ActivitySetting setting(){var s=new ActivitySetting();s.setId(2L);s.setChildId(1L);s.setOutdoorReminderEnabled(true);s.setOutdoorRemindTime(LocalTime.of(17,0));return s;}
    @Test void reminderUsesChildDateAndOnlyRecordedShortfall(){
        var target=new ActivityTarget();target.setId(3L);target.setTargetValueMinutes(60);when(targets.selectOne(any())).thenReturn(target);
        service.remind(setting());verifyNoInteractions(alerts);
        var day=new ActivityDaily();day.setOutdoorMinutes(20);when(days.selectOne(any())).thenReturn(day);
        service.remind(setting());verify(alerts).createAndNotify(argThat(e->e.getDedupKey().equals("activity-outdoor:1:2026-09-08")&&e.getAlertLevel()==AlertLevel.NOTICE));
    }
    @Test void beforeTimeDisabledAndAlreadyReachedDoNotSend(){
        var s=setting();s.setOutdoorRemindTime(LocalTime.of(18,0));service.remind(s);
        s.setOutdoorReminderEnabled(false);service.remind(s);verifyNoInteractions(alerts);
    }
    @Test void dailyBookkeepingAvoidsRepeatingTaskAndTrendWork(){
        var s=setting();s.setOutdoorReminderEnabled(false);s.setLastTaskDate(now.toLocalDate());s.setLastRuleDate(now.toLocalDate());
        service.remind(s);verifyNoInteractions(tasks,rules,alerts);
    }
    @Test void batchContinuesAfterOneChildFails(){
        var failed=setting();var next=setting();next.setId(4L);next.setChildId(5L);next.setOutdoorReminderEnabled(false);
        when(settings.selectList(any())).thenReturn(List.of(failed,next),List.of());when(time.zonedNow(1L)).thenThrow(new IllegalStateException("isolated fixture"));when(time.zonedNow(5L)).thenReturn(now);
        service.scan();verify(tasks).refresh(5L,now.toLocalDate());verify(rules).evaluate(5L);
    }
}
