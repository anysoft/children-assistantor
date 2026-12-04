package com.familygrowth.integration;

import com.familygrowth.alert.enums.*;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.dto.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.service.*;
import com.familygrowth.growth.dto.GrowthRecordRequest;
import com.familygrowth.growth.enums.*;
import com.familygrowth.growth.service.GrowthRecordService;
import com.familygrowth.member.enums.*;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.security.CurrentUser;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.assertj.core.api.Assertions.*;

/** Opt-in against an isolated database initialized with full_schema.sql; never run on production. */
@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL", matches=".+")
@SpringBootTest(properties={
 "spring.datasource.url=${MYSQL_TEST_URL}", "spring.datasource.username=${MYSQL_TEST_USER:root}",
 "spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
 "children-assistantor.auth.jwt-secret=only-for-integration-tests-0123456789012345678901234567890123456789",
 "children-assistantor.alert.scheduler-cron=-", "children-assistantor.daily.task-cron=-",
 "children-assistantor.daily.reminder-cron=-", "children-assistantor.feishu.enabled=false"
})
class GrowthDailyMySqlTest {
    static final AtomicLong IDS=new AtomicLong(System.currentTimeMillis()*100);
    @Autowired JdbcTemplate db;
    @Autowired DailyRecordService daily;
    @Autowired DailyTaskService tasks;
    @Autowired DailySummaryService summaries;
    @Autowired GrowthRecordService growth;
    @Autowired TimelineService timeline;
    @Autowired ChildPermissionService permissions;
    @Autowired ChildTimeService time;
    @Autowired DailySettingService settings;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    @Autowired com.familygrowth.pickup.service.PickupService pickups;
    @Autowired com.familygrowth.alert.service.AlertService alertService;
    @Autowired tools.jackson.databind.json.JsonMapper json;
    long child,owner,guardian;
    LocalDate date;
    @BeforeEach void seed() {
        child=IDS.incrementAndGet();owner=addUser();guardian=addUser();
        db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,?,'MALE','2019-01-01','Asia/Shanghai')",child,"集成验收");
        member(owner,"CHILD_OWNER");member(guardian,"GUARDIAN");
        login(owner);date=time.today(child);
    }
    long addUser(){long id=IDS.incrementAndGet();db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,?,?)",id,"test-"+id,"not-a-login-hash","测试成员");return id;}
    void member(long user,String role){db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER',?,NOW())",IDS.incrementAndGet(),child,user,role);}
    static void login(long user){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(user,"test",Set.of()),null,List.of()));}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    DailyRecordPatchRequest patch(Integer milk,Integer exercise){return new DailyRecordPatchRequest(null,null,null,null,null,milk,null,null,null,null,null,null,exercise,null,null,null,null,null,null,null,null,null,null,null,null,null,null);}
    @Test void simultaneousParentsPreserveFieldsAndOneRow() throws Exception {
        try(var pool=Executors.newFixedThreadPool(2)){
            var start=new CountDownLatch(1);
            var a=pool.submit(()->{login(owner);start.await();try{return daily.upsert(child,date,patch(500,null),true);}finally{SecurityContextHolder.clearContext();}});
            var b=pool.submit(()->{login(guardian);start.await();try{return daily.upsert(child,date,patch(null,30),true);}finally{SecurityContextHolder.clearContext();}});
            start.countDown();a.get(15,TimeUnit.SECONDS);b.get(15,TimeUnit.SECONDS);
        }
        var saved=daily.get(child,date);
        assertThat(saved.getMilkMl()).isEqualTo(500);assertThat(saved.getExerciseMinutes()).isEqualTo(30);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_daily_record WHERE child_id=?",Integer.class,child)).isEqualTo(1);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=?",Integer.class,child)).isEqualTo(1);
        assertThat(saved.getUpdatedBy()).isIn(owner,guardian);
    }
    @Test void firstDailyWritesForDifferentChildrenDoNotDeadlock() throws Exception {
        long otherChild=IDS.incrementAndGet();
        db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,?,'FEMALE','2020-01-01','Asia/Shanghai')",otherChild,"并发验收");
        db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER','CHILD_OWNER',NOW())",IDS.incrementAndGet(),otherChild,owner);
        try(var pool=Executors.newFixedThreadPool(2)){
            var start=new CountDownLatch(1);
            var first=pool.submit(()->{login(owner);start.await();try{return daily.upsert(child,date,patch(500,null),true);}finally{SecurityContextHolder.clearContext();}});
            var second=pool.submit(()->{login(owner);start.await();try{return daily.upsert(otherChild,date,patch(600,null),true);}finally{SecurityContextHolder.clearContext();}});
            start.countDown();
            assertThat(first.get(15,TimeUnit.SECONDS).getMilkMl()).isEqualTo(500);
            assertThat(second.get(15,TimeUnit.SECONDS).getMilkMl()).isEqualTo(600);
        }
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_daily_record WHERE child_id IN (?,?)",Integer.class,child,otherChild)).isEqualTo(2);
    }
    @Test void milkTaskAutoCompletesAndSkippedSurvivesReevaluation() {
        var template=tasks.createTemplate(child,new DailyTaskTemplateRequest(DailyTaskType.MILK,"牛奶",null,new BigDecimal("500"),"ml","1,2,3,4,5,6,7",date,null,true,0,false,null));
        assertThat(tasks.generate(child,date)).isEqualTo(1);assertThat(tasks.generate(child,date)).isZero();
        daily.upsert(child,date,patch(500,null),true);
        var task=tasks.list(child,date).getFirst();
        assertThat(task.getTaskStatus()).isEqualTo(DailyTaskStatus.COMPLETED);
        assertThat(task.getCompletedBy()).isEqualTo(owner);
        tasks.status(child,task.getId(),new DailyTaskStatusRequest(DailyTaskStatus.SKIPPED,null));
        daily.upsert(child,date,patch(600,null),true);
        assertThat(tasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(DailyTaskStatus.SKIPPED);
        assertThat(tasks.list(child,date).getFirst().getCompletedAt()).isNull();
        assertThat(tasks.list(child,date).getFirst().getCompletedBy()).isNull();
        assertThat(tasks.list(child,date).getFirst().getCompletedValue()).isNull();
        tasks.updateTemplate(child,template.getId(),new DailyTaskTemplateRequest(DailyTaskType.MILK,"牛奶",null,new BigDecimal("500"),"ml","1,2,3,4,5,6,7",date,null,false,0,false,null));
        assertThat(tasks.generate(child,date.plusDays(1))).isZero();
    }
    @Test void professionalSummarySeesRowsCommittedAfterItsOuterTransactionSnapshot() throws Exception {
        var snapshotRead=new CountDownLatch(1);var manualCommitted=new CountDownLatch(1);
        try(var pool=Executors.newSingleThreadExecutor()){
            var result=pool.submit(()->{
                login(guardian);
                try {
                    var transaction=new org.springframework.transaction.support.TransactionTemplate(transactionManager);
                    transaction.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
                    transaction.executeWithoutResult(status->{
                        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_daily_record WHERE child_id=?",Integer.class,child)).isZero();
                        snapshotRead.countDown();
                        try {assertThat(manualCommitted.await(10,TimeUnit.SECONDS)).isTrue();}
                        catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IllegalStateException(ex);}
                        summaries.updateMilkSummary(child,date,700,SummarySource.NUTRITION);
                    });
                } finally {SecurityContextHolder.clearContext();}
            });
            assertThat(snapshotRead.await(10,TimeUnit.SECONDS)).isTrue();
            try {daily.upsert(child,date,patch(500,30),true);}finally{manualCommitted.countDown();}
            result.get(15,TimeUnit.SECONDS);
        }
        var saved=daily.get(child,date);
        assertThat(saved.getMilkMl()).isEqualTo(700);
        assertThat(saved.getExerciseMinutes()).isEqualTo(30);
        assertThat(saved.getCreatedBy()).isEqualTo(owner);
        assertThat(saved.getUpdatedBy()).isEqualTo(guardian);
        assertThat(saved.getMilkSourceType()).isEqualTo(SummarySource.NUTRITION);
        assertThatThrownBy(()->daily.upsert(child,date,patch(800,null),true)).isInstanceOf(BusinessException.class);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_daily_record WHERE child_id=?",Integer.class,child)).isEqualTo(1);
    }
    @Test void clearedTimezoneAndTemplateEndDateActuallyPersist() {
        settings.update(child,new DailySettingRequest(true,LocalTime.of(20,0),true,null,true,true,"UTC"));
        assertThat(time.zone(child)).isEqualTo(ZoneId.of("UTC"));
        settings.update(child,new DailySettingRequest(true,LocalTime.of(20,0),true,null,false,true,null));
        assertThat(time.zone(child)).isEqualTo(ZoneId.of("Asia/Shanghai"));
        assertThat(settings.get(child).getTimezoneOverride()).isNull();
        var template=tasks.createTemplate(child,new DailyTaskTemplateRequest(DailyTaskType.CUSTOM,"阅读",null,new BigDecimal("20"),"分钟","1,2,3,4,5,6,7",date,date,true,0,false,null));
        tasks.updateTemplate(child,template.getId(),new DailyTaskTemplateRequest(DailyTaskType.CUSTOM,"阅读",null,null,null,"1,2,3,4,5,6,7",date,null,true,0,false,null));
        var saved=tasks.templates(child).getFirst();
        assertThat(saved.getEndDate()).isNull();assertThat(saved.getTargetValue()).isNull();assertThat(saved.getTargetUnit()).isNull();
        assertThat(tasks.generate(child,date.plusDays(1))).isEqualTo(1);
        assertThat(tasks.generate(child,date.plusDays(1))).isZero();
        settings.update(child,new DailySettingRequest(true,LocalTime.of(20,0),true,null,false,false,null));
        assertThat(tasks.generate(child,date.plusDays(2))).isZero();
    }
    @Test void growthCrudUpdatesSnapshotAndSameDayHistoryIsRetained() {
        var first=growth.create(child,measurement("123.5","21.2"));
        var second=growth.create(child,measurement("124.0","21.3"));
        assertThat(json.readTree(json.writeValueAsString(first)).get("id").asString()).isEqualTo(first.getId().toString());
        assertThat(first.getBmi()).isEqualByComparingTo("13.90");
        assertThat(growth.list(child,null,null,1,20).total()).isEqualTo(2);
        assertThat(growth.trend(child,null,null,null)).hasSize(1);
        assertThat(growth.analysis(first.getId(),GrowthStandardCode.WHO).getHeightZScore()).isNotNull();
        growth.update(first.getId(),measurement("125.0","22.0"));
        String snapshot=db.queryForObject("SELECT summary FROM child_timeline_event WHERE source_type='GROWTH_RECORD' AND source_id=?",String.class,first.getId());
        assertThat(snapshot).contains("125.0");
        growth.delete(first.getId());
        assertThat(growth.list(child,null,null,1,20).records()).extracting("id").containsExactly(second.getId());
        assertThat(db.queryForObject("SELECT deleted FROM child_timeline_event WHERE source_type='GROWTH_RECORD' AND source_id=?",Integer.class,first.getId())).isEqualTo(1);
    }
    @Test void growthAlertsAreDeduplicatedAndIncludedInSummary() {
        var low = new GrowthRecordRequest(date,new BigDecimal("100"),new BigDecimal("15"),null,null,null,MeasurementSource.HOME,null);
        growth.create(child,low);
        growth.create(child,low);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='GROWTH_HEIGHT_LOW'",Integer.class,child)).isEqualTo(1);
        var summary=growth.summary(child,GrowthStandardCode.WHO);
        assertThat(summary.activeAlertCount()).isGreaterThan(0);
        assertThat(summary.latestAlert()).isNotNull();
        assertThat(summary.latestAlert().getSourceType()).isEqualTo(SourceType.GROWTH_RECORD);
    }
    GrowthRecordRequest measurement(String height,String weight){return new GrowthRecordRequest(date,new BigDecimal(height),new BigDecimal(weight),null,null,null,MeasurementSource.HOME,null);}
    @Test void roleMatrixAndCrossFamilyIdorAreEnforcedOnRealServices(){
        daily.upsert(child,date,patch(250,null),true);
        for(var role:ChildMemberRole.values()){
            long user=role==ChildMemberRole.CHILD_OWNER?owner:addUser();if(user!=owner)member(user,role.name());login(user);
            if(role==ChildMemberRole.PICKUP_ONLY){assertThatThrownBy(()->daily.today(child)).isInstanceOf(ForbiddenException.class);assertThatThrownBy(()->growth.summary(child,null)).isInstanceOf(ForbiddenException.class);}
            else {assertThat(daily.today(child).getMilkMl()).isEqualTo(250);if(role==ChildMemberRole.VIEWER)assertThatThrownBy(()->daily.upsert(child,date,patch(300,null),true)).isInstanceOf(ForbiddenException.class);}
        }
        login(addUser());
        assertThatThrownBy(()->daily.get(child,date)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(()->timeline.list(child,null,null,null,1,20)).isInstanceOf(ForbiddenException.class);
    }
    @Test void pickupOnlyTimelineCannotLeakGrowthEvenWithTypeFilter(){
        timeline.publishAt(child,TimelineEventType.GROWTH,"成长","敏感","CUSTOM",1L,AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"it-growth:"+child,owner,date.atTime(12,0));
        timeline.pickup(child,child,owner,"爸爸已接到孩子");
        long user=addUser();member(user,"PICKUP_ONLY");login(user);
        var result=timeline.list(child,date,date,Set.of(TimelineEventType.PICKUP,TimelineEventType.GROWTH),1,20);
        assertThat(result.records()).hasSize(1);assertThat(result.records().getFirst().getEventType()).isEqualTo(TimelineEventType.PICKUP);
    }
    @Test void actualPickupAndImportantAlertsPublishDeduplicatedPermissionFilteredTimeline(){
        db.update("UPDATE child_member SET relation_type='FATHER' WHERE child_id=? AND user_id=?",child,owner);
        pickups.create(new com.familygrowth.pickup.dto.PickupPlanRequest(child,null,com.familygrowth.pickup.enums.PickupType.SCHOOL,"校门",LocalTime.of(16,20),10,10,true,owner,null,"ACTIVE"));
        var pickup=pickups.today(child).getFirst();
        var task=tasks.list(child,date).getFirst();
        assertThatThrownBy(()->tasks.status(child,task.getId(),new DailyTaskStatusRequest(DailyTaskStatus.COMPLETED,null))).isInstanceOf(BusinessException.class);
        pickups.confirm(pickup.getId());pickups.confirm(pickup.getId());
        var pickupEvents=timeline.list(child,date,date,Set.of(TimelineEventType.PICKUP),1,1);
        assertThat(pickupEvents.total()).isEqualTo(1);
        assertThat(pickupEvents.records().getFirst().getSummary()).isEqualTo("爸爸已接到孩子");
        assertThat(pickupEvents.records().getFirst().getActorUserId()).isEqualTo(owner);
        assertThat(tasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(DailyTaskStatus.COMPLETED);
        assertThat(tasks.list(child,date).getFirst().getCompletedBy()).isEqualTo(owner);
        for(AlertLevel level:AlertLevel.values()){
            var e=new com.familygrowth.alert.entity.AlertEvent();e.setChildId(child);e.setAlertType(AlertType.CUSTOM);
            e.setAlertLevel(level);e.setSourceType(SourceType.DAILY_SETTING);e.setTitle("测试提醒");e.setContent("家庭记录");
            e.setScheduledAt(time.now(child));e.setDedupKey("daily-audit:"+child+":"+level);
            assertThat(alertService.createAndNotify(e)).isTrue();
        }
        var alerts=timeline.list(child,date,date,Set.of(TimelineEventType.ALERT),1,1);
        assertThat(alerts.total()).isEqualTo(2);assertThat(alerts.records()).hasSize(1);
        assertThat(timeline.list(child,date,date,Set.of(TimelineEventType.ALERT),2,1).records()).hasSize(1);
        long pickupOnly=addUser();member(pickupOnly,"PICKUP_ONLY");login(pickupOnly);
        assertThat(timeline.list(child,date,date,null,1,20).records()).extracting("eventType").containsExactly(TimelineEventType.PICKUP);
    }
    @Test void summariesIgnoreMissingDaysButKeepExplicitZero(){
        for(int i=0;i<5;i++)summaries.updateSleepSummary(child,date.minusDays(i),540,SummarySource.CALCULATED);
        daily.upsert(child,date,patch(0,null),true);
        var week=summaries.week(child);
        assertThat(week.sleepSampleDays()).isEqualTo(5);assertThat(week.averageSleepMinutes()).isEqualTo(540);
        assertThat(week.milkSampleDays()).isEqualTo(1);assertThat(week.averageMilkMl()).isZero();
        assertThat(week.averageExerciseMinutes()).isNull();
    }
}
