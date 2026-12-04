package com.familygrowth.activity;

import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.ActivityTargetType;
import com.familygrowth.activity.reference.ActivityReferenceProvider;
import com.familygrowth.activity.service.*;
import com.familygrowth.alert.enums.*;
import com.familygrowth.children.entity.Child;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ActivityRuleEngineTest {
    private final ActivityRuleProperties config=new ActivityRuleProperties();
    private final ActivityRuleEngine engine=new ActivityRuleEngine(config);
    private final LocalDate date=LocalDate.of(2026,9,8);
    private final ActivityReferenceProvider.Reference noReference=new ActivityReferenceProvider.Reference(false,"not loaded",null,null);

    private ActivityTarget target(ActivityTargetType type,int minutes){var t=new ActivityTarget();t.setTargetType(type);t.setTargetValueMinutes(minutes);return t;}
    private ActivitySetting setting(){var s=new ActivitySetting();s.setTrendAlertEnabled(true);s.setScreenReminderEnabled(true);s.setScreenWarningPercent(80);return s;}
    private ActivityDaily day(Integer activity,Integer screen){var d=new ActivityDaily();d.setTotalActivityMinutes(activity);d.setExerciseMinutes(activity);d.setScreenMinutes(screen);return d;}
    private List<ActivityTrendService.Point> points(Integer[] activity,Integer[] screen){
        var result=new ArrayList<ActivityTrendService.Point>();
        for(int i=0;i<activity.length;i++)result.add(new ActivityTrendService.Point(date.minusDays(activity.length-i),day(activity[i],screen[i]),activity[i]!=null,screen[i]!=null,
                Map.of(ActivityTargetType.EXERCISE,target(ActivityTargetType.EXERCISE,60),ActivityTargetType.SCREEN_MAX,target(ActivityTargetType.SCREEN_MAX,60)),Map.of(),noReference));
        return result;
    }
    private ActivityTrendService.Trend trend(List<ActivityTrendService.Point> points){
        var t=mock(ActivityTrendService.Trend.class);when(t.points()).thenReturn(points);when(t.validActivityDays()).thenReturn((int)points.stream().filter(ActivityTrendService.Point::validActivity).count());
        when(t.weekdayOutdoorMinutes()).thenReturn(new ActivityTrendService.Metric(null,0));when(t.weekendOutdoorMinutes()).thenReturn(new ActivityTrendService.Metric(null,0));
        when(t.weekdayScreenMinutes()).thenReturn(new ActivityTrendService.Metric(null,0));when(t.weekendScreenMinutes()).thenReturn(new ActivityTrendService.Metric(null,0));
        return t;
    }
    private ActivityRuleEngine.Context context(List<ActivityTrendService.Point> points,Integer screen){
        var t=trend(points);return new ActivityRuleEngine.Context(new Child(),day(null,screen),t,t,noReference,List.of(target(ActivityTargetType.SCREEN_MAX,60)),setting());
    }
    @Test void oneLowDayOnlyReportsInsufficientSamplesNeverLowActivityWarning(){
        var result=engine.evaluate(context(points(new Integer[]{10},new Integer[]{null}),null));
        assertThat(result).extracting(ActivityRuleEngine.Candidate::type).containsExactly(AlertType.ACTIVITY_DATA_INSUFFICIENT);
        assertThat(result).allSatisfy(c->assertThat(c.level()).isEqualTo(AlertLevel.NOTICE));
    }
    @Test void fiveRecordedLowDaysUseFiveTargetsAndProduceConservativeNotice(){
        var result=engine.evaluate(context(points(new Integer[]{10,10,null,10,10,null,10},new Integer[]{null,null,null,null,null,null,null}),null));
        assertThat(result).extracting(ActivityRuleEngine.Candidate::type).containsExactly(AlertType.ACTIVITY_TOO_LOW);
        assertThat(result.getFirst().content()).contains("5 天","10 分钟");assertThat(result.getFirst().level()).isEqualTo(AlertLevel.NOTICE);
    }
    @Test void unknownScreenNeverTriggersNearLimitOrPersistentWarning(){
        var result=engine.evaluate(context(points(new Integer[]{null},new Integer[]{null}),null));assertThat(result).isEmpty();
    }
    @Test void nearAndAtLimitUseDifferentDailyDedupBuckets(){
        var empty=points(new Integer[]{},new Integer[]{});
        var near=engine.evaluate(context(empty,48));var reached=engine.evaluate(context(empty,60));
        assertThat(near.getFirst().bucket()).isEqualTo("screen-near");assertThat(reached.getFirst().bucket()).isEqualTo("screen-limit");
        assertThat(near.getFirst().daily()).isTrue();assertThat(reached.getFirst().level()).isEqualTo(AlertLevel.NOTICE);
    }
    @Test void sustainedScreenExcessIsRequiredForWarningAndMissingBreaksStreak(){
        var result=engine.evaluate(context(points(new Integer[]{null,null,null},new Integer[]{70,70,70}),null));
        assertThat(result).extracting(ActivityRuleEngine.Candidate::type).containsExactly(AlertType.SCREEN_TIME_PERSISTENT_HIGH);
        assertThat(result.getFirst().level()).isEqualTo(AlertLevel.WARNING);
        var gap=engine.evaluate(context(points(new Integer[]{null,null,null},new Integer[]{70,null,70}),70));
        assertThat(gap).noneSatisfy(c->assertThat(c.type()).isEqualTo(AlertType.SCREEN_TIME_PERSISTENT_HIGH));
    }
    @Test void switchesAndGlobalDisableSuppressCandidates(){
        var c=context(points(new Integer[]{10},new Integer[]{70}),70);c.setting().setTrendAlertEnabled(false);c.setting().setScreenReminderEnabled(false);
        assertThat(engine.evaluate(c)).isEmpty();config.setEnabled(false);assertThat(engine.evaluate(context(List.of(),70))).isEmpty();
    }
    @Test void weekdayWeekendDifferenceNeedsBothSampleThresholds(){
        var c=context(List.of(),null);
        when(c.thirtyDays().weekdayOutdoorMinutes()).thenReturn(new ActivityTrendService.Metric(10.0,5));
        when(c.thirtyDays().weekendOutdoorMinutes()).thenReturn(new ActivityTrendService.Metric(120.0,1));
        assertThat(engine.evaluate(c)).isEmpty();
        when(c.thirtyDays().weekendOutdoorMinutes()).thenReturn(new ActivityTrendService.Metric(120.0,2));
        assertThat(engine.evaluate(c)).extracting(ActivityRuleEngine.Candidate::type).containsExactly(AlertType.ACTIVITY_SCHEDULE_IMBALANCE);
    }
}
