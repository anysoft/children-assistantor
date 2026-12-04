package com.familygrowth.daily.service;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.familygrowth.daily.entity.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.ChildDailyTaskMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DailyTaskEvaluationServiceTest {
    ChildDailyTaskMapper mapper;ChildTimeService time;DailyTaskEvaluationService service;
    @BeforeEach void setup(){mapper=mock(ChildDailyTaskMapper.class);time=mock(ChildTimeService.class);service=new DailyTaskEvaluationService(mapper,time);TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(),""),ChildDailyTask.class);when(time.now(1L)).thenReturn(LocalDateTime.of(2026,9,7,12,0));}
    ChildDailyRecord record(){var r=new ChildDailyRecord();r.setChildId(1L);r.setRecordDate(LocalDate.of(2026,9,7));r.setMilkMl(500);return r;}
    ChildDailyTask task(DailyTaskStatus status){var t=new ChildDailyTask();t.setId(2L);t.setChildId(1L);t.setTaskDate(LocalDate.of(2026,9,7));t.setTaskType(DailyTaskType.MILK);t.setTargetValue(new BigDecimal("500"));t.setTaskStatus(status);return t;}
    @SuppressWarnings("unchecked") @Test void reachesTargetAndUsesConditionalAtomicUpdate(){
        when(mapper.selectList(any())).thenReturn(List.of(task(DailyTaskStatus.PENDING)));
        service.evaluate(record());
        var capture=org.mockito.ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(mapper).update(isNull(),capture.capture());
        String sql=capture.getValue().getSqlSet();
        assertThat(sql).contains("completed_value","task_status","completed_at","completed_by");
        assertThat(capture.getValue().getParamNameValuePairs().values()).contains(DailyTaskStatus.COMPLETED,new BigDecimal("500"));
    }
    @Test void manualSkippedAndCancelledAreNeverOverwritten(){
        var manual=task(DailyTaskStatus.COMPLETED);manual.setCompletionMode("MANUAL");
        when(mapper.selectList(any())).thenReturn(List.of(task(DailyTaskStatus.SKIPPED),task(DailyTaskStatus.CANCELLED),manual));
        service.evaluate(record());verify(mapper,never()).update(any(),any());
    }
    @Test void unknownIsNotZeroAndExplicitNoFoodIsZero(){
        var r=record();r.setFruitStatus(MealStatus.NOT_RECORDED);
        assertThat(service.value(DailyTaskType.FRUIT,r)).isNull();
        r.setFruitStatus(MealStatus.SKIPPED);assertThat(service.value(DailyTaskType.FRUIT,r)).isEqualByComparingTo("0");
        r.setFruitStatus(MealStatus.NORMAL);assertThat(service.value(DailyTaskType.FRUIT,r)).isEqualByComparingTo("1");
        assertThat(service.value(DailyTaskType.SCREEN,r)).isNull();
    }
}
