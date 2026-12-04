package com.familygrowth.development;
import com.familygrowth.development.service.DevelopmentRuleEngine;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class DevelopmentRuleEngineTest {
 final DevelopmentRuleEngine engine=new DevelopmentRuleEngine();
 final LocalDate today=LocalDate.of(2026,9,12);
 Map<String,Object> learning(String source,String activity,int day){return Map.of("sourceType",source,"activityType",activity,"focusLevel","LOW","recordDateLocal",today.minusDays(day));}
 DevelopmentRuleEngine.Input input(boolean enabled,List<Map<String,Object>> learning){return new DevelopmentRuleEngine.Input(today,enabled,2,2,List.of(),List.of(),List.of(),learning,List.of(),List.of());}
 @Test void disabledMeansNoAlert(){assertTrue(engine.evaluate(input(false,List.of())).isEmpty());}
 @Test void noDataIsCoverageNotDiagnosis(){var result=engine.evaluate(input(true,List.of()));assertEquals(1,result.size());assertEquals("DEVELOPMENT_DATA_INSUFFICIENT",result.getFirst().type());assertTrue(result.getFirst().explanation().contains("空白日期不表示"));}
 @Test void sourcesAndLearningActivitiesNeverMix(){var result=engine.evaluate(input(true,List.of(learning("PARENT","READING",1),learning("TEACHER","READING",2),learning("PARENT","HOMEWORK",3))));assertTrue(result.isEmpty());}
 @Test void repeatedSameDayDoesNotMeetObservationDayThreshold(){assertEquals(1,engine.evaluate(input(true,List.of(learning("PARENT","READING",1),learning("PARENT","READING",1)))).size());}
 @Test void repeatHasFactualCountsAndNoDiagnosis(){var result=engine.evaluate(input(true,List.of(learning("PARENT","READING",1),learning("PARENT","READING",2))));assertEquals(1,result.size());assertEquals("LEARNING_PROGRESS_REVIEW",result.getFirst().type());assertTrue(result.getFirst().explanation().contains("2 条、2 个"));assertTrue(result.getFirst().explanation().contains("不代表原因或诊断"));}
}
