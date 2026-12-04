package com.familygrowth.daily.service;

import com.familygrowth.daily.entity.ChildDailyTaskTemplate;
import com.familygrowth.daily.mapper.ChildDailyTaskTemplateMapper;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DailyTaskSchedulerTest {
    @Test void usesEachChildDateAndContinuesAfterOneChildFails() {
        var templates=mock(ChildDailyTaskTemplateMapper.class);
        var tasks=mock(DailyTaskService.class);
        var time=mock(ChildTimeService.class);
        var first=new ChildDailyTaskTemplate();first.setId(1L);first.setChildId(11L);
        var second=new ChildDailyTaskTemplate();second.setId(2L);second.setChildId(22L);
        when(templates.selectList(any())).thenReturn(List.of(first,second),List.of());
        var shanghai=LocalDate.of(2026,9,8);var utc=shanghai.minusDays(1);
        when(time.today(11L)).thenReturn(shanghai);when(time.today(22L)).thenReturn(utc);
        when(tasks.generate(11L,shanghai)).thenThrow(new IllegalStateException("isolated test failure"));
        new DailyTaskScheduler(templates,tasks,time).generate();
        verify(tasks).generate(11L,shanghai);verify(tasks).generate(22L,utc);
        verify(templates,times(2)).selectList(any());
    }
}
