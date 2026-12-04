package com.familygrowth.sleep;
import com.familygrowth.sleep.service.*;
import com.familygrowth.sleep.entity.SleepTarget;
import com.familygrowth.sleep.mapper.SleepTargetMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.alert.service.AlertService;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.mockito.Mockito.*;
class SleepReminderTest {
 @Test void expiredOrDisabledReminderDoesNotNotify(){
  var time=mock(ChildTimeService.class);var alerts=mock(AlertService.class);
  var tasks=mock(SleepTaskIntegrationService.class);
  var service=new SleepTargetReminderService(mock(SleepTargetMapper.class),time,alerts,tasks);
  when(time.zonedNow(1)).thenReturn(ZonedDateTime.of(2026,9,8,21,30,0,0,ZoneId.of("Asia/Shanghai")));
  var t=new SleepTarget();t.setChildId(1L);t.setValidFrom(LocalDate.of(2026,9,1));t.setTargetBedTime(LocalTime.of(21,0));t.setRemindBeforeMinutes(20);t.setReminderEnabled(true);
  service.remind(t);verifyNoInteractions(alerts);
  t.setTargetBedTime(LocalTime.of(21,40));t.setReminderEnabled(false);service.remind(t);verifyNoInteractions(alerts);
  verify(tasks,times(2)).refresh(1L,LocalDate.of(2026,9,8));
 }
 @Test void scanIsolatesOneChildFailure(){
  var mapper=mock(SleepTargetMapper.class);var time=mock(ChildTimeService.class);var tasks=mock(SleepTaskIntegrationService.class);
  var first=new SleepTarget();first.setId(1L);first.setChildId(1L);first.setValidFrom(LocalDate.of(2026,9,1));
  var second=new SleepTarget();second.setId(2L);second.setChildId(2L);second.setValidFrom(LocalDate.of(2026,9,1));
  when(mapper.selectList(org.mockito.ArgumentMatchers.<com.baomidou.mybatisplus.core.conditions.Wrapper<SleepTarget>>any())).thenReturn(java.util.List.of(first,second),java.util.List.of());
  when(time.zonedNow(1)).thenThrow(new IllegalStateException("isolated fixture"));
  when(time.zonedNow(2)).thenReturn(ZonedDateTime.of(2026,9,8,21,0,0,0,ZoneId.of("UTC")));
  new SleepTargetReminderService(mapper,time,mock(AlertService.class),tasks).scan();
  verify(tasks).refresh(2L,LocalDate.of(2026,9,8));
 }
 @Test void leadCrossesMidnightAndUsesTargetDate(){
  var time=mock(ChildTimeService.class);var alerts=mock(AlertService.class);
  var service=new SleepTargetReminderService(mock(SleepTargetMapper.class),time,alerts,mock(SleepTaskIntegrationService.class));
  when(time.zonedNow(1)).thenReturn(ZonedDateTime.of(2026,9,8,23,55,0,0,ZoneId.of("Asia/Shanghai")));
  var target=new SleepTarget();target.setId(2L);target.setChildId(1L);target.setValidFrom(LocalDate.of(2026,9,9));target.setTargetBedTime(LocalTime.of(0,10));target.setRemindBeforeMinutes(20);target.setReminderEnabled(true);
  service.remind(target);
  verify(alerts).createAndNotify(argThat(e->e.getDedupKey().equals("sleep-bedtime:1:2026-09-09")&&e.getScheduledAt().equals(LocalDateTime.of(2026,9,8,23,50))));
 }
}
