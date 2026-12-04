package com.familygrowth.sleep;
import com.familygrowth.sleep.service.SleepRegularityAnalyzer;
import org.junit.jupiter.api.Test;
import java.time.LocalTime;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class SleepRegularityTest {
 private final SleepRegularityAnalyzer analyzer=new SleepRegularityAnalyzer();
 @Test void midnightAverageAndDeviation(){
  var result=analyzer.analyze(List.of(LocalTime.of(23,50),LocalTime.of(0,10)));
  assertThat(result.average()).isEqualTo(LocalTime.MIDNIGHT);assertThat(result.standardDeviationMinutes()).isCloseTo(10,within(0.001));assertThat(result.sampleDays()).isEqualTo(2);
 }
 @Test void missingAndUndefinedAreNotZero(){
  assertThat(analyzer.analyze(Arrays.asList(null,null)).average()).isNull();
  var ambiguous=analyzer.analyze(List.of(LocalTime.MIDNIGHT,LocalTime.NOON));assertThat(ambiguous.average()).isNull();assertThat(ambiguous.sampleDays()).isEqualTo(2);
 }
 @Test void targetComparisonWrapsMidnight(){
  assertThat(analyzer.difference(LocalTime.of(0,10),LocalTime.of(23,50))).isEqualTo(20);
  assertThat(analyzer.difference(LocalTime.of(21,20),LocalTime.of(21,30))).isEqualTo(-10);
 }
}
