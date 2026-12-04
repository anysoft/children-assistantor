package com.familygrowth.sleep;
import com.familygrowth.alert.enums.*;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.reference.SleepReferenceProvider;
import com.familygrowth.sleep.service.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class SleepRuleEngineTest {
 final SleepRuleProperties config=new SleepRuleProperties();
 final SleepRuleEngine engine=new SleepRuleEngine(config,new SleepRegularityAnalyzer());
 SleepTrendService.Trend trend(int count,int minutes,boolean target,double deviation,double latency,int latencySamples,double awakenings){
  var points=new ArrayList<SleepTrendService.Point>();
  for(int i=0;i<count;i++){
   var d=new SleepDaily();d.setTotalSleepMinutes(minutes);d.setSnoringCount(0);d.setSleepOnsetTime(LocalTime.of(22,30));
   var range=new SleepDurationReference();range.setMinRecommendedMinutes(540);range.setMaxRecommendedMinutes(720);
   var t=new SleepTarget();t.setTargetSleepOnsetTime(LocalTime.of(21,30));
   points.add(new SleepTrendService.Point(LocalDate.of(2026,9,1).plusDays(i),d,new SleepReferenceProvider.Reference(true,null,null,range),target?t:null,true));
  }
  var metric=new SleepTrendService.Metric((double)minutes,count);var timing=new SleepRegularityAnalyzer.Timing(LocalTime.of(22,30),deviation,0,0,count);
  return new SleepTrendService.Trend(LocalDate.of(2026,9,1),LocalDate.of(2026,9,7),points,count,metric,metric,metric,
   new SleepTrendService.Metric(latency,latencySamples),new SleepTrendService.Metric(awakenings,count),metric,timing,timing,timing,timing,timing,timing,timing,null,0,0,0,0,0,count);
 }
 Set<AlertType> types(SleepTrendService.Trend trend){var result=new HashSet<AlertType>();engine.evaluate(trend).forEach(c->{result.add(c.type());assertThat(c.level()).isEqualTo(AlertLevel.NOTICE);});return result;}
 @Test void singleNightCannotTriggerDurationOrScheduleAlerts(){assertThat(types(trend(1,400,true,120,60,1,5))).isEmpty();}
 @Test void minimumSamplesAndExactRangeBoundaries(){
  assertThat(types(trend(4,400,false,0,0,4,0))).containsExactly(AlertType.SLEEP_DATA_INSUFFICIENT);
  assertThat(types(trend(5,540,false,0,0,5,0))).isEmpty();
  assertThat(types(trend(5,720,false,0,0,5,0))).isEmpty();
  assertThat(types(trend(5,539,false,0,0,5,0))).containsExactly(AlertType.SLEEP_DURATION_LOW);
  assertThat(types(trend(5,721,false,0,0,5,0))).containsExactly(AlertType.SLEEP_DURATION_HIGH);
 }
 @Test void allScheduleObservationRulesAndIndependentLatencySamples(){
  assertThat(types(trend(5,600,true,61,31,5,3))).containsExactlyInAnyOrder(AlertType.SLEEP_BEDTIME_LATE,AlertType.SLEEP_SCHEDULE_IRREGULAR,AlertType.SLEEP_WAKEUP_IRREGULAR,AlertType.SLEEP_LATENCY_LONG,AlertType.SLEEP_FREQUENT_AWAKENING);
  assertThat(types(trend(5,600,false,60,31,4,2))).isEmpty();
 }
 @Test void noFamilyTargetDoesNotAssumeGlobalBedtime(){assertThat(types(trend(5,600,false,0,0,5,0))).doesNotContain(AlertType.SLEEP_BEDTIME_LATE);}
 @Test void configurableThresholdAndDisable(){
  config.setMinValidDays(6);assertThat(types(trend(5,400,false,0,0,5,0))).containsExactly(AlertType.SLEEP_DATA_INSUFFICIENT);
  config.setEnabled(false);assertThat(types(trend(7,400,true,120,60,7,5))).isEmpty();
 }
}
