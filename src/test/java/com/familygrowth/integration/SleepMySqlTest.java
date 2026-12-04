package com.familygrowth.integration;

import com.familygrowth.common.exception.*;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.member.enums.*;
import com.familygrowth.sleep.dto.*;
import com.familygrowth.sleep.enums.*;
import com.familygrowth.sleep.service.*;
import com.familygrowth.system.security.CurrentUser;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.assertj.core.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL",matches=".+")
@SpringBootTest(properties={
 "spring.datasource.url=${MYSQL_TEST_URL}","spring.datasource.username=${MYSQL_TEST_USER:root}","spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
 "children-assistantor.auth.jwt-secret=only-for-integration-tests-0123456789012345678901234567890123456789",
 "children-assistantor.alert.scheduler-cron=-","children-assistantor.daily.task-cron=-","children-assistantor.daily.reminder-cron=-","children-assistantor.feishu.enabled=false"
})
class SleepMySqlTest {
 static final AtomicLong IDS=new AtomicLong(System.currentTimeMillis()*100+500000);
 @Autowired JdbcTemplate db;
 @Autowired SleepSessionService sleep;
 @Autowired DailyRecordService daily;
 @Autowired TimelineService timeline;
 @Autowired SleepTrendService trends;
 @Autowired SleepTargetService targets;
 @Autowired DailyTaskService dailyTasks;
 @Autowired org.springframework.web.context.WebApplicationContext context;
 @Autowired @org.springframework.beans.factory.annotation.Qualifier("springSecurityFilterChain") jakarta.servlet.Filter securityFilter;
 @Autowired com.familygrowth.system.security.JwtService jwt;
 @Autowired com.familygrowth.sleep.reference.AasmSleepReferenceProvider referenceProvider;
 long child,owner;LocalDate date;
 @BeforeEach void seed(){
  child=IDS.incrementAndGet();owner=user();db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,'睡眠验收','MALE','2019-01-01','Asia/Shanghai')",child);
  member(owner,"CHILD_OWNER");login(owner);date=LocalDate.now(ZoneId.of("Asia/Shanghai")).minusDays(3);
 }
 long user(){long id=IDS.incrementAndGet();db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,'not-login','测试')",id,"sleep-"+id);return id;}
 void member(long user,String role){db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER',?,NOW())",IDS.incrementAndGet(),child,user,role);}
 static void login(long id){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(id,"test",Set.of()),null,List.of()));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 SleepSessionRequest request(SleepType type,LocalDateTime onset,LocalDateTime wake){return new SleepSessionRequest(type,onset,wake,null,null,null,null,null,null,null,null,null);}
 SleepSessionRequest night(LocalDate d){return request(SleepType.NIGHT_SLEEP,d.atTime(22,0),d.plusDays(1).atTime(6,0));}
 @Test void manualSleepTaskDecisionSurvivesProfessionalRecalculation(){
  targets.create(child,new SleepTargetRequest(null,null,LocalTime.of(21,30),null,date,null,null,false,20));
  var s=sleep.create(child,night(date));
  var task=dailyTasks.list(child,date).getFirst();
  dailyTasks.status(child,task.getId(),new com.familygrowth.daily.dto.DailyTaskStatusRequest(DailyTaskStatus.SKIPPED,null));
  sleep.update(s.session().getId(),request(SleepType.NIGHT_SLEEP,date.atTime(21,20),date.plusDays(1).atTime(6,0)));
  assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(DailyTaskStatus.SKIPPED);
  dailyTasks.status(child,task.getId(),new com.familygrowth.daily.dto.DailyTaskStatusRequest(DailyTaskStatus.CANCELLED,null));
  sleep.recalculate(s.session().getId());
  assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(DailyTaskStatus.CANCELLED);
 }
 @Test void sevenDayAcceptanceAverageIsNineHoursFiveMinutes(){
  for(int i=0;i<7;i++){var d=date.minusDays(i);sleep.create(child,request(SleepType.NIGHT_SLEEP,d.atTime(21,25),d.plusDays(1).atTime(6,30)));}
  var trend=trends.trend(child,date.minusDays(6),date,"7d");
  assertThat(trend.validDays()).isEqualTo(7);assertThat(trend.averageTotalSleepMinutes().average()).isEqualTo(545);
  assertThat(trend.sleepOnset().average()).isEqualTo(LocalTime.of(21,25));assertThat(trend.wakeTime().average()).isEqualTo(LocalTime.of(6,30));
  assertThat(trend.socialJetlagMinutes()).isEqualTo(0);
 }
 @Test void everyReferenceBandHasExplicitLowerAndUpperAgeBoundaries(){
  var birthday=LocalDate.of(2000,1,1);
  int[][] bands={{4,12,720,960},{12,36,660,840},{36,72,600,780},{72,156,540,720},{156,228,480,600}};
  for(var band:bands){
   for(LocalDate at:List.of(birthday.plusMonths(band[0]),birthday.plusMonths(band[1]).minusDays(1))){
    var result=referenceProvider.reference(birthday,at);assertThat(result.supported()).isTrue();
    assertThat(result.range().getMinRecommendedMinutes()).isEqualTo(band[2]);assertThat(result.range().getMaxRecommendedMinutes()).isEqualTo(band[3]);
   }
  }
  assertThat(referenceProvider.reference(birthday,birthday.plusMonths(4).minusDays(1)).supported()).isFalse();
  assertThat(referenceProvider.reference(birthday,birthday.plusMonths(228)).supported()).isFalse();
  assertThat(referenceProvider.reference(null,birthday).supported()).isFalse();
 }
 @Test void httpBoundariesRejectIdorAndAdminReadsAreAudited()throws Exception{
  var s=sleep.create(child,night(date));long id=s.session().getId();
  long awakening=sleep.addAwakening(id,new SleepAwakeningRequest(null,null,5,null,null)).awakenings().getFirst().getId();
  var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
  for(String role:List.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","OUTSIDER")){
   long u=role.equals("CHILD_OWNER")?owner:user();if(!Set.of("CHILD_OWNER","OUTSIDER").contains(role))member(u,role);
   var token=jwt.createAccessToken(new CurrentUser(u,"test",Set.of()));SecurityContextHolder.clearContext();
   boolean read=!Set.of("PICKUP_ONLY","OUTSIDER").contains(role),write=Set.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN").contains(role);
   for(String path:List.of("/api/v1/sleep-sessions/"+id,"/api/v1/children/"+child+"/sleep/today","/api/v1/children/"+child+"/sleep/trend","/api/v1/children/"+child+"/sleep-targets")){
    mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).header("Authorization","Bearer "+token)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(read?200:403));
   }
   mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/sleep-awakenings/"+awakening).header("Authorization","Bearer "+token)
    .contentType("application/json").content("{\"durationMinutes\":5}")).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(write?200:403));
   mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/admin/sleep-records").param("childId",String.valueOf(child)).header("Authorization","Bearer "+token))
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
  }
  long admin=user();db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1001,0)",IDS.incrementAndGet(),admin);
  var token=jwt.createAccessToken(new CurrentUser(admin,"test",Set.of()));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/admin/sleep-records").param("childId",String.valueOf(child)).header("Authorization","Bearer "+token))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
  assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND action='ADMIN_READ' AND resource_type='SLEEP_SESSION'",Integer.class,child)).isEqualTo(1);
 }
 @Test void onsetTargetCompletesByClockAndRevertsWhenNightChanges(){
  targets.create(child,new SleepTargetRequest(540,null,LocalTime.of(21,30),null,date,null,null,false,20));
  var s=sleep.create(child,request(SleepType.NIGHT_SLEEP,date.atTime(21,20),date.plusDays(1).atTime(6,0)));
  var task=dailyTasks.list(child,date).stream().filter(t->SleepTaskIntegrationService.SOURCE.equals(t.getSourceType())).findFirst().orElseThrow();
  assertThat(task.getTaskStatus()).isEqualTo(DailyTaskStatus.COMPLETED);assertThat(task.getCompletedValue()).isEqualByComparingTo("1");
  sleep.update(s.session().getId(),night(date));
  assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(DailyTaskStatus.IN_PROGRESS);
  sleep.delete(s.session().getId());
  assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(DailyTaskStatus.PENDING);
 }
 @Test void fiveRecordedDaysUseFiveSamplesAndReferenceIsTraceable(){
  for(int i=0;i<5;i++)sleep.create(child,night(date.minusDays(i)));
  var trend=trends.trend(child,date.minusDays(6),date,"7d");
  assertThat(trend.validDays()).isEqualTo(5);assertThat(trend.averageTotalSleepMinutes().average()).isEqualTo(480);
  assertThat(trend.averageTotalSleepMinutes().sampleDays()).isEqualTo(5);assertThat(trend.points()).hasSize(7);
  assertThat(trend.points().stream().filter(p->p.summary()==null).count()).isEqualTo(2);
  assertThat(trend.bedtime().sampleDays()).isZero();assertThat(trend.sleepOnset().sampleDays()).isEqualTo(5);
  var reference=targets.reference(child,date,"AASM");assertThat(reference.supported()).isTrue();
  assertThat(reference.standard().getSource()).startsWith("https://aasm.org/");assertThat(reference.standard().getStandardVersion()).isEqualTo("2016");
  assertThat(reference.range().getMinRecommendedMinutes()).isEqualTo(540);
  assertThatThrownBy(()->targets.reference(child,date,"CHINA")).isInstanceOf(BusinessException.class).hasMessageContaining("未装载");
  assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='SLEEP_DURATION_LOW'",Integer.class,child)).isEqualTo(1);
  for(var s:sleep.list(child,null,null,null,1,100).records())sleep.recalculate(s.getId());
  assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='SLEEP_DURATION_LOW'",Integer.class,child)).isEqualTo(1);
 }
 @Test void singleNightDoesNotWarnAndRepeatedSnoringOnlyProducesObservationNotice(){
  var first=sleep.create(child,night(date));
  assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_level IN ('WARNING','CRITICAL')",Integer.class,child)).isZero();
  sleep.delete(first.session().getId());
  for(int i=0;i<3;i++){
   var d=date.minusDays(i);sleep.create(child,new SleepSessionRequest(SleepType.NIGHT_SLEEP,d.atTime(22,0),d.plusDays(1).atTime(6,0),null,null,null,null,null,null,null,Observation.YES,null));
  }
  var content=db.queryForObject("SELECT content FROM alert_event WHERE child_id=? AND alert_type='SLEEP_SNORING_REPORTED' LIMIT 1",String.class,child);
  assertThat(content).contains("观察提醒").doesNotContain("睡眠呼吸暂停");
  assertThat(db.queryForObject("SELECT alert_level FROM alert_event WHERE child_id=? AND alert_type='SLEEP_SNORING_REPORTED' LIMIT 1",String.class,child)).isEqualTo("NOTICE");
 }
 @Test void partialDayDoesNotPretendToBeFullDayAndTargetsHaveNonOverlappingValidity(){
  sleep.create(child,request(SleepType.NAP,date.atTime(13,0),date.atTime(14,0)));
  var trend=trends.trend(child,date.minusDays(6),date,"7d");assertThat(trend.validDays()).isZero();assertThat(trend.averageTotalSleepMinutes().average()).isNull();
  assertThat(trend.averageNapMinutes().average()).isEqualTo(60);
  var request=new SleepTargetRequest(540,LocalTime.of(21,0),LocalTime.of(21,30),LocalTime.of(6,30),date,null,null,true,20);
  var target=targets.create(child,request);assertThat(target.getSourceType()).isEqualTo("PARENT_DEFINED");
  assertThatThrownBy(()->targets.create(child,request)).isInstanceOf(BusinessException.class).hasMessageContaining("重叠");
  targets.update(target.getId(),new SleepTargetRequest(null,null,LocalTime.of(21,20),null,date,date.plusDays(1),null,false,20));
  var saved=targets.effective(child,date);assertThat(saved.getTargetSleepMinutes()).isNull();assertThat(saved.getTargetBedTime()).isNull();
  assertThat(targets.effective(child,date.plusDays(2))).isNull();
 }
 @Test void lifecycleRecalculatesNightNapAwakeningsOldDateAndTimeline(){
  var night=sleep.create(child,night(date));long id=night.session().getId();
  var nap=sleep.create(child,request(SleepType.NAP,date.atTime(13,0),date.atTime(14,0)));
  assertThat(daily.get(child,date).getSleepMinutes()).isEqualTo(540);assertThat(daily.get(child,date).getNapMinutes()).isEqualTo(60);
  assertThat(daily.get(child,date).getSleepMinutesBasis()).isEqualTo("TOTAL");assertThat(daily.get(child,date).getSleepSourceType()).isEqualTo(SummarySource.SLEEP);
  var amended=sleep.addAwakening(id,new SleepAwakeningRequest(date.plusDays(1).atTime(2,0),date.plusDays(1).atTime(2,15),null,null,null));
  assertThat(amended.session().getCalculatedSleepMinutes()).isEqualTo(465);assertThat(daily.get(child,date).getSleepMinutes()).isEqualTo(525);
  long aid=amended.awakenings().getFirst().getId();
  sleep.updateAwakening(aid,new SleepAwakeningRequest(null,null,30,"估算",null));assertThat(daily.get(child,date).getSleepMinutes()).isEqualTo(510);
  sleep.deleteAwakening(aid);sleep.delete(nap.session().getId());assertThat(daily.get(child,date).getNapMinutes()).isZero();
  sleep.update(id,night(date.minusDays(1)));
  assertThat(daily.get(child,date).getSleepMinutes()).isZero();assertThat(daily.get(child,date.minusDays(1)).getSleepMinutes()).isEqualTo(480);
  assertThat(sleep.day(child,date).summary()).isNull();
  var events=timeline.list(child,null,null,Set.of(TimelineEventType.SLEEP),1,20);assertThat(events.total()).isEqualTo(1);
  assertThat(events.records().getFirst().getVisibility()).isEqualTo(TimelineVisibility.GUARDIAN_ONLY);
  sleep.delete(id);assertThat(timeline.list(child,null,null,Set.of(TimelineEventType.SLEEP),1,20).total()).isZero();
 }
 @Test void timezoneSnapshotSurvivesChildChangeAndOverlapUsesUtc(){
  var existing=sleep.create(child,night(date));db.update("UPDATE child SET timezone='UTC' WHERE id=?",child);
  var saved=sleep.update(existing.session().getId(),night(date));assertThat(saved.session().getTimezone()).isEqualTo("Asia/Shanghai");assertThat(saved.session().getCalculatedSleepMinutes()).isEqualTo(480);
  assertThatThrownBy(()->sleep.create(child,request(SleepType.NAP,date.atTime(15,0),date.atTime(16,0)))).isInstanceOf(BusinessException.class).hasMessageContaining("重叠");
 }
 @Test void rolesAndResourceIdorEnforced(){
  long id=sleep.create(child,night(date)).session().getId();
  long aid=sleep.addAwakening(id,new SleepAwakeningRequest(null,null,5,null,null)).awakenings().getFirst().getId();
  for(String role:List.of("CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY")){
   long u=user();member(u,role);login(u);
   if(role.equals("PICKUP_ONLY"))assertThatThrownBy(()->sleep.get(id)).isInstanceOf(ForbiddenException.class);else assertThat(sleep.get(id).session().getId()).isEqualTo(id);
   if(Set.of("VIEWER","PICKUP_ONLY").contains(role)){
    assertThatThrownBy(()->sleep.update(id,night(date))).isInstanceOf(ForbiddenException.class);
    assertThatThrownBy(()->sleep.deleteAwakening(aid)).isInstanceOf(ForbiddenException.class);
   }else sleep.update(id,night(date));
  }
  login(user());assertThatThrownBy(()->sleep.get(id)).isInstanceOf(ForbiddenException.class);
  assertThatThrownBy(()->sleep.list(child,null,null,null,1,20)).isInstanceOf(ForbiddenException.class);
  assertThatThrownBy(()->sleep.addAwakening(id,new SleepAwakeningRequest(null,null,5,null,null))).isInstanceOf(ForbiddenException.class);
 }
 @Test void sameChildConcurrentOverlapCannotBothCommit()throws Exception{
  try(var pool=Executors.newFixedThreadPool(2)){
   var start=new CountDownLatch(1);Callable<Boolean> action=()->{login(owner);start.await();try{sleep.create(child,night(date));return true;}catch(BusinessException e){return false;}finally{SecurityContextHolder.clearContext();}};
   var a=pool.submit(action);var b=pool.submit(action);start.countDown();assertThat(List.of(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS))).containsExactlyInAnyOrder(true,false);
  }
 }
}
