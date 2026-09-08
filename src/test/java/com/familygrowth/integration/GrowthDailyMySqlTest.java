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
        tasks.updateTemplate(child,template.getId(),new DailyTaskTemplateRequest(DailyTaskType.MILK,"牛奶",null,new BigDecimal("500"),"ml","1,2,3,4,5,6,7",date,null,false,0,false,null));
        assertThat(tasks.generate(child,date.plusDays(1))).isZero();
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
    @Test void summariesIgnoreMissingDaysButKeepExplicitZero(){
        for(int i=0;i<5;i++)summaries.updateSleepSummary(child,date.minusDays(i),540,SummarySource.CALCULATED);
        daily.upsert(child,date,patch(0,null),true);
        var week=summaries.week(child);
        assertThat(week.sleepSampleDays()).isEqualTo(5);assertThat(week.averageSleepMinutes()).isEqualTo(540);
        assertThat(week.milkSampleDays()).isEqualTo(1);assertThat(week.averageMilkMl()).isZero();
        assertThat(week.averageExerciseMinutes()).isNull();
    }
}
