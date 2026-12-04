package com.familygrowth.integration;

import com.familygrowth.activity.reference.WhoActivityReferenceProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
@SpringBootTest(properties = {
        "spring.datasource.url=${MYSQL_TEST_URL}", "spring.datasource.username=${MYSQL_TEST_USER:root}", "spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
        "children-assistantor.auth.jwt-secret=only-for-integration-tests-0123456789012345678901234567890123456789",
        "children-assistantor.alert.scheduler-cron=-", "children-assistantor.daily.task-cron=-", "children-assistantor.daily.reminder-cron=-", "children-assistantor.feishu.enabled=false"
})
class ActivityMySqlTest {
    @Autowired WhoActivityReferenceProvider references;
    @Autowired JdbcTemplate db;
    @Autowired com.familygrowth.activity.service.ActivityTargetService targets;
    @Autowired com.familygrowth.activity.service.ActivitySessionService sessions;
    @Autowired com.familygrowth.activity.service.ActivityDailySummaryService activityDaily;
    @Autowired com.familygrowth.daily.service.DailyRecordService daily;
    @Autowired com.familygrowth.daily.service.DailyTaskService dailyTasks;
    @Autowired com.familygrowth.activity.service.ActivityTrendService trends;
    @Autowired com.familygrowth.activity.service.ActivitySettingService settings;
    @Autowired com.familygrowth.activity.service.ActivityAlertService activityAlerts;
    @Autowired com.familygrowth.activity.service.ActivityReminderService reminders;
    @Autowired org.springframework.web.context.WebApplicationContext context;
    @Autowired @org.springframework.beans.factory.annotation.Qualifier("springSecurityFilterChain") jakarta.servlet.Filter securityFilter;
    @Autowired com.familygrowth.system.security.JwtService jwt;
    private static final java.util.concurrent.atomic.AtomicLong IDS = new java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis() * 100 + 800000);

    private long user() {
        long id = IDS.incrementAndGet();
        db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,'not-login','活动测试')", id, "activity-" + id);
        return id;
    }

    private long child(long owner) {
        long id = IDS.incrementAndGet();
        db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,'活动验收','MALE','2019-01-01','Asia/Shanghai')", id);
        member(id, owner, "CHILD_OWNER");
        return id;
    }

    private void member(long child, long user, String role) {
        db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER',?,NOW())", IDS.incrementAndGet(), child, user, role);
    }

    private static void login(long user) {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        new com.familygrowth.system.security.CurrentUser(user, "activity-test", java.util.Set.of()), null, List.of()));
    }

    @org.junit.jupiter.api.AfterEach void clearAuthentication() { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }

    private com.familygrowth.activity.dto.ActivityTargetRequest target(LocalDate from, LocalDate to) {
        return new com.familygrowth.activity.dto.ActivityTargetRequest(com.familygrowth.activity.enums.ActivityTargetType.SCREEN_MAX, 60, from, to, "家庭设定");
    }

    private long type(String code) { return db.queryForObject("SELECT id FROM activity_type_definition WHERE activity_code=?",Long.class,code); }
    private com.familygrowth.daily.dto.DailyRecordPatchRequest patch(Integer milk,Integer exercise,Integer screen) {
        return new com.familygrowth.daily.dto.DailyRecordPatchRequest(null,null,null,null,null,milk,null,null,null,null,null,null,exercise,null,screen,null,null,null,null,null,null,null,null,null,null,null,null);
    }
    private com.familygrowth.activity.dto.ActivitySessionRequest quick(String code,LocalDate date,int minutes,boolean outdoor) {
        return new com.familygrowth.activity.dto.ActivitySessionRequest(type(code),date,null,null,minutes,com.familygrowth.activity.enums.ActivityIntensity.MODERATE,outdoor,null,null);
    }
    private com.familygrowth.activity.dto.ScreenSessionRequest screen(LocalDate date,int minutes,boolean educational,boolean background) {
        return new com.familygrowth.activity.dto.ScreenSessionRequest(com.familygrowth.activity.enums.ScreenDeviceType.TV,
                com.familygrowth.activity.enums.ScreenUsageType.VIDEO,date,null,null,minutes,educational,background,null);
    }

    @Test void reservedQualitiesPreserveIntervalRulesAndSummarySemantics() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var activity=sessions.createActivity(child,quick("BASKETBALL",date,30,true));
        var viewing=sessions.createScreen(child,screen(date,30,false,false));
        for(String table:List.of("child_activity_session","child_screen_session")) {
            long id=table.equals("child_activity_session")?activity.getId():viewing.getId();
            for(String quality:List.of("DEVICE","IMPORTED")) {
                db.update("UPDATE "+table+" SET data_quality=?,source_type=? WHERE id=?",quality,quality.equals("DEVICE")?"SMART_WATCH":"IMPORT",id);
                var summary=activityDaily.recalculate(child,date);
                assertThat(summary.getExerciseMinutes()).isEqualTo(30);
                assertThat(summary.getScreenMinutes()).isEqualTo(30);
            }
            assertThatThrownBy(()->db.update("UPDATE "+table+" SET data_quality='EXACT' WHERE id=?",id))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
            assertThatThrownBy(()->db.update("UPDATE "+table+" SET start_utc=? WHERE id=?",date.atTime(10,0),id))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
            db.update("UPDATE "+table+" SET started_at=?,ended_at=?,start_utc=?,end_utc=? WHERE id=?",
                    date.atTime(18,0),date.atTime(18,30),date.atTime(10,0),date.atTime(10,30),id);
            for(String quality:List.of("EXACT","USER_REPORTED","DEVICE","IMPORTED")) {
                db.update("UPDATE "+table+" SET data_quality=? WHERE id=?",quality,id);
                activityDaily.recalculate(child,date);
                assertThat(db.queryForObject("SELECT data_quality FROM "+table+" WHERE id=?",String.class,id)).isEqualTo(quality);
            }
            assertThatThrownBy(()->db.update("UPDATE "+table+" SET data_quality='ESTIMATED' WHERE id=?",id))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
        }
        var summary=activityDaily.recalculate(child,date);
        assertThat(summary.getTotalActivityMinutes()).isEqualTo(30);
        assertThat(summary.getScreenMinutes()).isEqualTo(30);
    }

    @Test void householdWritesCannotForgeExternalProvenance() throws Exception {
        long owner=user(),child=child(owner);
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
        var token=jwt.createAccessToken(new com.familygrowth.system.security.CurrentUser(owner,"owner",java.util.Set.of()));
        String extras="\"sourceType\":\"SMART_WATCH\",\"dataQuality\":\"EXACT\",\"externalSourceId\":\"forged\"";
        String date=LocalDate.now().minusDays(3).toString();
        for(String kind:List.of("activities","screen-sessions")) {
            String fields=kind.equals("activities")?"\"activityTypeId\":"+type("BASKETBALL")+",\"activityDate\":\""+date+"\"":
                    "\"deviceType\":\"TV\",\"usageType\":\"VIDEO\",\"screenDate\":\""+date+"\"";
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/children/"+child+"/"+kind+"/quick")
                    .header("Authorization","Bearer "+token).contentType("application/json").content("{"+fields+",\"durationMinutes\":30,"+extras+"}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.sourceType").value("PARENT_REPORTED"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.dataQuality").value("ESTIMATED"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.externalSourceId").doesNotExist());
        }
    }

    @Test void sessionsRecalculateIndependentDimensionsAndDeleteClearsOwnedDailyFields() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var basketball=sessions.createActivity(child,quick("BASKETBALL",date,60,true));
        var day=sessions.day(child,date);
        assertThat(day.summary().getTotalActivityMinutes()).isEqualTo(60);
        assertThat(day.summary().getExerciseMinutes()).isEqualTo(60);
        assertThat(day.summary().getMvpaMinutes()).isEqualTo(60);
        assertThat(day.summary().getOutdoorMinutes()).isEqualTo(60);
        assertThat(day.summary().getScreenMinutes()).isNull();
        var free=sessions.createActivity(child,new com.familygrowth.activity.dto.ActivitySessionRequest(type("FREE_PLAY"),date,null,null,20,
                com.familygrowth.activity.enums.ActivityIntensity.LIGHT,true,null,null));
        var viewing=sessions.createScreen(child,screen(date,30,false,false));
        assertThat(daily.get(child,date).getExerciseMinutes()).isEqualTo(60);
        assertThat(daily.get(child,date).getOutdoorMinutes()).isEqualTo(80);
        assertThat(daily.get(child,date).getScreenMinutes()).isEqualTo(30);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='ACTIVITY_DAILY' AND deleted=0",Integer.class,child)).isEqualTo(1);
        sessions.deleteActivity(basketball.getId());
        assertThat(sessions.day(child,date).summary().getExerciseMinutes()).isZero();
        assertThat(sessions.day(child,date).summary().getOutdoorMinutes()).isEqualTo(20);
        sessions.deleteActivity(free.getId());
        assertThat(daily.get(child,date).getExerciseMinutes()).isNull();
        assertThat(daily.get(child,date).getOutdoorMinutes()).isNull();
        assertThat(daily.get(child,date).getScreenMinutes()).isEqualTo(30);
        sessions.deleteScreen(viewing.getId());
        assertThat(daily.get(child,date).getScreenMinutes()).isNull();
        assertThat(sessions.day(child,date).summary()).isNull();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='ACTIVITY_DAILY' AND deleted=0",Integer.class,child)).isZero();
        sessions.createScreen(child,screen(date,10,false,false));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='ACTIVITY_DAILY' AND deleted=0",Integer.class,child)).isEqualTo(1);
    }

    @Test void preciseScreenUnionRecomputesDurationAndEducationalBackgroundRemainSeparate() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var first=new com.familygrowth.activity.dto.ScreenSessionRequest(com.familygrowth.activity.enums.ScreenDeviceType.TV,com.familygrowth.activity.enums.ScreenUsageType.VIDEO,
                date,date.atTime(18,0),date.atTime(18,30),999,false,false,null);
        var tv=sessions.createScreen(child,first);
        assertThat(tv.getDurationMinutes()).isEqualTo(30);
        assertThatThrownBy(()->sessions.createScreen(child,first)).hasMessageContaining("重叠");
        sessions.createScreen(child,new com.familygrowth.activity.dto.ScreenSessionRequest(com.familygrowth.activity.enums.ScreenDeviceType.TABLET,
                com.familygrowth.activity.enums.ScreenUsageType.LEARNING,date,date.atTime(18,20),date.atTime(18,40),999,false,false,null));
        sessions.createScreen(child,screen(date,60,false,true));
        var result=sessions.day(child,date).summary();
        assertThat(result.getScreenMinutes()).isEqualTo(40);
        assertThat(result.getEducationalScreenMinutes()).isEqualTo(20);
        assertThat(result.getBackgroundScreenMinutes()).isEqualTo(60);
        sessions.updateScreen(tv.getId(),screen(date.plusDays(1),15,false,false));
        assertThat(sessions.getScreen(tv.getId()).getStartUtc()).isNull();
        assertThat(sessions.day(child,date).summary().getScreenMinutes()).isEqualTo(20);
        assertThat(sessions.day(child,date.plusDays(1)).summary().getScreenMinutes()).isEqualTo(15);
    }

    @Test void exactActivityOverlapDeduplicatesPerMetricAndMovingDatesRecalculatesBothDays() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var request=new com.familygrowth.activity.dto.ActivitySessionRequest(type("BASKETBALL"),date,date.atTime(23,30),date.plusDays(1).atTime(0,30),999,
                com.familygrowth.activity.enums.ActivityIntensity.MODERATE,true,"学校","备注");
        var row=sessions.createActivity(child,request);
        assertThat(row.getDurationMinutes()).isEqualTo(60);
        assertThat(row.getActivityDate()).isEqualTo(date);
        assertThat(row.getStartUtc()).isEqualTo(date.atTime(15,30));
        assertThatThrownBy(()->sessions.createActivity(child,request)).hasMessageContaining("重叠");
        sessions.createActivity(child,new com.familygrowth.activity.dto.ActivitySessionRequest(type("RUNNING"),date,date.atTime(23,45),date.plusDays(1).atTime(0,15),30,
                com.familygrowth.activity.enums.ActivityIntensity.VIGOROUS,true,null,null));
        assertThat(sessions.day(child,date).summary().getTotalActivityMinutes()).isEqualTo(60);
        db.update("UPDATE child SET timezone='UTC' WHERE id=?",child);
        sessions.updateActivity(row.getId(),quick("BASKETBALL",date.plusDays(1),45,false));
        var edited=sessions.getActivity(row.getId());
        assertThat(edited.getTimezone()).isEqualTo("Asia/Shanghai");
        assertThat(edited.getStartedAt()).isNull();assertThat(edited.getStartUtc()).isNull();assertThat(edited.getRemark()).isNull();
        assertThat(sessions.day(child,date).summary().getExerciseMinutes()).isEqualTo(30);
        assertThat(sessions.day(child,date.plusDays(1)).summary().getExerciseMinutes()).isEqualTo(45);
    }

    @Test void concurrentParentsDoNotOverwriteSessionsOrUnrelatedDailyFields() throws Exception {
        long owner=user(),child=child(owner),guardian=user();member(child,guardian,"GUARDIAN");login(owner);
        var date=LocalDate.now().minusDays(3);
        daily.upsert(child,date,patch(220,null,25),true);
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var gate=new java.util.concurrent.CountDownLatch(1);
            var first=pool.submit(()->{login(owner);try{gate.await();return sessions.createActivity(child,quick("BASKETBALL",date,60,true));}finally{clearAuthentication();}});
            var second=pool.submit(()->{login(guardian);try{gate.await();return sessions.createActivity(child,quick("SWIMMING",date,30,false));}finally{clearAuthentication();}});
            gate.countDown();first.get(10,java.util.concurrent.TimeUnit.SECONDS);second.get(10,java.util.concurrent.TimeUnit.SECONDS);
        }
        var summary=sessions.day(child,date).summary();assertThat(summary.getExerciseMinutes()).isEqualTo(90);
        assertThat(summary.getActivitySessionCount()).isEqualTo(2);
        assertThat(daily.get(child,date).getMilkMl()).isEqualTo(220);
        assertThat(daily.get(child,date).getScreenMinutes()).isEqualTo(25);
        assertThat(summary.getScreenMinutes()).isNull();
        assertThatThrownBy(()->daily.upsert(child,date,patch(null,1,null),true)).hasMessageContaining("专业记录");
    }

    @Test void outdoorTaskAutoCompletesThenReturnsPendingAfterLastRecordDeleted() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);long task=IDS.incrementAndGet();
        db.update("INSERT INTO child_daily_task(id,child_id,task_date,task_type,title,target_value,target_unit,task_status,dedup_key) VALUES(?,?,?,'OUTDOOR','户外60分钟',60,'分钟','PENDING',?)",task,child,date,"activity-test-"+task);
        var row=sessions.createActivity(child,quick("BASKETBALL",date,60,true));
        assertThat(db.queryForObject("SELECT task_status FROM child_daily_task WHERE id=?",String.class,task)).isEqualTo("COMPLETED");
        sessions.deleteActivity(row.getId());
        assertThat(db.queryForObject("SELECT task_status FROM child_daily_task WHERE id=?",String.class,task)).isEqualTo("PENDING");
    }

    @Test void screenMaximumTaskUsesRecordedDataAndPreservesManualDecision() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        targets.create(child,target(date,null));
        var background=sessions.createScreen(child,screen(date,60,false,true));
        var task=dailyTasks.list(child,date).getFirst();
        assertThat(task.getComparisonType()).isEqualTo(com.familygrowth.daily.enums.TaskComparisonType.MAX_TARGET);
        assertThat(task.getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.PENDING);
        assertThat(task.getCompletedValue()).isNull();
        var active=sessions.createScreen(child,screen(date,35,false,false));
        task=dailyTasks.list(child,date).getFirst();
        assertThat(task.getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.COMPLETED);
        assertThat(task.getCompletedValue()).isEqualByComparingTo("35");
        var completedAt=task.getCompletedAt();
        sessions.updateScreen(active.getId(),screen(date,40,false,false));
        assertThat(dailyTasks.list(child,date).getFirst().getCompletedAt()).isEqualTo(completedAt);
        sessions.updateScreen(active.getId(),screen(date,75,false,false));
        assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.IN_PROGRESS);
        sessions.deleteScreen(active.getId());
        assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.PENDING);
        dailyTasks.status(child,task.getId(),new com.familygrowth.daily.dto.DailyTaskStatusRequest(com.familygrowth.daily.enums.DailyTaskStatus.SKIPPED,null));
        sessions.createScreen(child,screen(date,30,false,false));
        assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.SKIPPED);
        sessions.deleteScreen(background.getId());
    }

    @Test void professionalTargetSnapshotDoesNotRewriteExistingTaskAndAutogenerationCanBeDisabled() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var target=targets.create(child,target(date,null));
        sessions.createScreen(child,screen(date,35,false,false));
        targets.update(target.getId(),new com.familygrowth.activity.dto.ActivityTargetRequest(com.familygrowth.activity.enums.ActivityTargetType.SCREEN_MAX,20,date,null,null));
        sessions.createScreen(child,screen(date,5,false,false));
        assertThat(dailyTasks.list(child,date).getFirst().getTargetValue()).isEqualByComparingTo("60");
        assertThat(dailyTasks.list(child,date).getFirst().getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.COMPLETED);
        long other=child(owner);
        db.update("INSERT INTO child_daily_setting(id,child_id,task_auto_generate_enabled) VALUES(?,?,0)",IDS.incrementAndGet(),other);
        targets.create(other,target(date,null));sessions.createScreen(other,screen(date,35,false,false));
        assertThat(dailyTasks.list(other,date)).isEmpty();
    }

    @Test void screenTemplateDefaultsToMaximumAndMvpaTemplateUsesProfessionalSummary() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var template=dailyTasks.createTemplate(child,new com.familygrowth.daily.dto.DailyTaskTemplateRequest(com.familygrowth.daily.enums.DailyTaskType.SCREEN,"屏幕上限",null,
                java.math.BigDecimal.valueOf(60),"分钟","1,2,3,4,5,6,7",date,null,true,0,false,null));
        assertThat(template.getComparisonType()).isEqualTo(com.familygrowth.daily.enums.TaskComparisonType.MAX_TARGET);
        dailyTasks.createTemplate(child,new com.familygrowth.daily.dto.DailyTaskTemplateRequest(com.familygrowth.daily.enums.DailyTaskType.MVPA,"MVPA",null,
                java.math.BigDecimal.valueOf(60),"分钟","1,2,3,4,5,6,7",date,null,true,0,false,null));
        dailyTasks.generate(child,date);
        sessions.createScreen(child,screen(date,35,false,false));sessions.createActivity(child,quick("BASKETBALL",date,60,true));
        assertThat(dailyTasks.list(child,date)).hasSize(2).allSatisfy(t->assertThat(t.getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.COMPLETED));
    }

    @Test void trendUsesIndependentRecordedDaysAndMissingDatesBreakStreaks() {
        long owner=user(),child=child(owner);login(owner);var end=LocalDate.now().minusDays(3);var start=end.minusDays(6);
        targets.create(child,new com.familygrowth.activity.dto.ActivityTargetRequest(com.familygrowth.activity.enums.ActivityTargetType.EXERCISE,60,start,null,null));
        targets.create(child,target(start,null));
        for(int offset:new int[]{0,1,3,4,6})sessions.createActivity(child,quick("BASKETBALL",start.plusDays(offset),30,true));
        sessions.createScreen(child,screen(start,80,false,false));
        sessions.createScreen(child,screen(start.plusDays(1),40,true,false));
        sessions.createScreen(child,screen(start.plusDays(2),120,false,true));
        var trend=trends.trend(child,start,end,"7d");
        assertThat(trend.points()).hasSize(7);
        assertThat(trend.validActivityDays()).isEqualTo(5);assertThat(trend.validScreenDays()).isEqualTo(2);
        assertThat(trend.averageExerciseMinutes().average()).isEqualTo(30);assertThat(trend.averageExerciseMinutes().sampleDays()).isEqualTo(5);
        assertThat(trend.averageScreenMinutes().average()).isEqualTo(60);assertThat(trend.averageScreenMinutes().sampleDays()).isEqualTo(2);
        assertThat(trend.activityCoverage()).isEqualTo(5.0/7);assertThat(trend.screenCoverage()).isEqualTo(2.0/7);
        assertThat(trend.longestLowActivityStreak()).isEqualTo(2);assertThat(trend.longestScreenOverStreak()).isEqualTo(1);
        assertThat(trend.targetAttainment().get(com.familygrowth.activity.enums.ActivityTargetType.SCREEN_MAX).rate()).isEqualTo(0.5);
        assertThat(trend.activityDiversityCount()).isEqualTo(1);assertThat(trend.activityTypes().getFirst().sessions()).isEqualTo(5);
        assertThat(trend.weekdayOutdoorMinutes().sampleDays()+trend.weekendOutdoorMinutes().sampleDays()).isEqualTo(5);
        assertThat(trend.weeks().stream().mapToInt(w->w.validActivityDays()).sum()).isEqualTo(5);
    }

    @Test void sixOfSevenMvpaTargetDaysAndThirtyDayStructureRetainSampleCounts() {
        long owner=user(),child=child(owner);login(owner);var end=LocalDate.now().minusDays(3);var start=end.minusDays(6);
        targets.create(child,new com.familygrowth.activity.dto.ActivityTargetRequest(com.familygrowth.activity.enums.ActivityTargetType.MVPA,60,start,null,null));
        for(int i=0;i<7;i++)sessions.createActivity(child,quick(i==0?"SWIMMING":"BASKETBALL",start.plusDays(i),i==0?30:60,i!=0));
        var trend=trends.trend(child,start,end,"7d");
        assertThat(trend.averageMvpaMinutes().average()).isCloseTo(390.0/7,within(0.0001));
        assertThat(trend.targetAttainment().get(com.familygrowth.activity.enums.ActivityTargetType.MVPA).metDays()).isEqualTo(6);
        assertThat(trend.activityDiversityCount()).isEqualTo(2);
        assertThat(trend.points().getFirst().reference().range().getMvpaBasis()).isEqualTo("WEEKLY_DAILY_AVERAGE");
        var month=trends.trend(child,null,end,"30d");
        assertThat(month.points()).hasSize(30);assertThat(month.validActivityDays()).isEqualTo(7);assertThat(month.validScreenDays()).isZero();
        assertThat(month.averageScreenMinutes().average()).isNull();assertThat(month.weeks()).hasSizeGreaterThanOrEqualTo(4);
    }

    @Test void sixValidMvpaDaysUseSixAsDenominatorAndLeaveMissingDayUnknown() {
        long owner=user(),child=child(owner);login(owner);
        var end=LocalDate.now().minusDays(3);var start=end.minusDays(6);
        var mvpa=com.familygrowth.activity.enums.ActivityTargetType.MVPA;
        targets.create(child,new com.familygrowth.activity.dto.ActivityTargetRequest(mvpa,60,start,null,null));
        for(int i=0;i<6;i++)sessions.createActivity(child,quick("BASKETBALL",start.plusDays(i),i==0?30:60,true));
        var trend=trends.trend(child,start,end,"7d");
        assertThat(trend.validActivityDays()).isEqualTo(6);
        assertThat(trend.activityCoverage()).isCloseTo(6.0/7,within(0.0001));
        assertThat(trend.averageMvpaMinutes().sampleDays()).isEqualTo(6);
        assertThat(trend.averageMvpaMinutes().average()).isEqualTo(55.0);
        assertThat(trend.targetAttainment().get(mvpa).metDays()).isEqualTo(5);
        assertThat(trend.targetAttainment().get(mvpa).sampleDays()).isEqualTo(6);
        assertThat(trend.points().getLast().summary()).isNull();
        assertThat(trend.points().getLast().targetMet()).doesNotContainKey(mvpa);
        assertThat(trend.validScreenDays()).isZero();
        assertThat(trend.averageScreenMinutes().average()).isNull();
    }

    @Test void plannedCourseNeverBecomesActivityUntilExplicitActualConfirmation() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        long course=IDS.incrementAndGet(),schedule=IDS.incrementAndGet();
        db.update("INSERT INTO course(id,child_id,course_name,course_type) VALUES(?,?,'体育课','SCHOOL')",course,child);
        db.update("INSERT INTO course_schedule(id,child_id,course_id,day_of_week,start_time,end_time,valid_from) VALUES(?,?,?,?,'09:00:00','09:40:00',?)",schedule,child,course,date.getDayOfWeek().getValue(),date);
        dailyTasks.syncCourseTasks(child,date);
        assertThat(sessions.day(child,date).summary()).isNull();
        var request=new com.familygrowth.activity.dto.CourseActivityRequest(true,quick("PE_CLASS",date,40,false));
        assertThatThrownBy(()->sessions.recordCourse(child,schedule,new com.familygrowth.activity.dto.CourseActivityRequest(false,request.activity()))).hasMessageContaining("实际参与");
        var actual=sessions.recordCourse(child,schedule,request);
        assertThat(actual.getSourceType()).isEqualTo("COURSE");assertThat(actual.getSourceId()).isEqualTo(schedule);
        assertThat(sessions.day(child,date).summary().getExerciseMinutes()).isEqualTo(40);
        assertThatThrownBy(()->sessions.recordCourse(child,schedule,request)).hasMessageContaining("已有活动记录");
        assertThatThrownBy(()->sessions.updateActivity(actual.getId(),quick("PE_CLASS",date.plusDays(1),40,false))).hasMessageContaining("原课程");
        long other=child(owner);
        assertThatThrownBy(()->sessions.recordCourse(other,schedule,request)).isInstanceOf(com.familygrowth.common.exception.ResourceNotFoundException.class);
        sessions.deleteActivity(actual.getId());
        assertThat(sessions.day(child,date).summary()).isNull();
        assertThat(sessions.recordCourse(child,schedule,request).getId()).isNotEqualTo(actual.getId());
    }

    @Test void typeConfigurationChangesDoNotRewriteHistoricalClassificationSnapshots() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);long type=IDS.incrementAndGet();
        db.update("INSERT INTO activity_type_definition(id,activity_code,name_cn,category,default_intensity,is_exercise_default,is_outdoor_default,is_mvpa_default,is_bone_strengthening_default) VALUES(?,?,'测试活动','OTHER','MODERATE',1,1,1,1)",type,"TEST_"+type);
        var request=new com.familygrowth.activity.dto.ActivitySessionRequest(type,date,null,null,60,null,null,null,null);
        var row=sessions.createActivity(child,request);
        db.update("UPDATE activity_type_definition SET name_cn='修改名称',is_exercise_default=0,is_bone_strengthening_default=0,default_intensity='LIGHT',is_mvpa_default=0,status='DISABLED' WHERE id=?",type);
        sessions.updateActivity(row.getId(),new com.familygrowth.activity.dto.ActivitySessionRequest(type,date,null,null,45,null,null,null,"只改时长"));
        var updated=sessions.getActivity(row.getId());
        assertThat(updated.getActivityTypeName()).isEqualTo("测试活动");assertThat(updated.getIsExercise()).isTrue();
        assertThat(updated.getIsBoneStrengthening()).isTrue();assertThat(updated.getIntensityLevel()).isEqualTo(com.familygrowth.activity.enums.ActivityIntensity.MODERATE);
        assertThat(sessions.day(child,date).summary().getExerciseMinutes()).isEqualTo(45);
        assertThatThrownBy(()->sessions.createActivity(child,request)).hasMessageContaining("停用");
    }

    @Test void screenThresholdAlertsAreDailyIdempotentAndRequireOptIn() {
        long owner=user(),child=child(owner);login(owner);var today=LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        targets.create(child,target(today.minusDays(7),null));
        assertThat(settings.get(child).getScreenReminderEnabled()).isFalse();
        var record=sessions.createScreen(child,screen(today,48,false,false));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='SCREEN_TIME_HIGH'",Integer.class,child)).isZero();
        settings.save(child,new com.familygrowth.activity.dto.ActivitySettingRequest(true,false,false,80,java.time.LocalTime.of(17,0)));
        activityAlerts.evaluate(child);activityAlerts.evaluate(child);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='SCREEN_TIME_HIGH'",Integer.class,child)).isEqualTo(1);
        sessions.updateScreen(record.getId(),screen(today,60,false,false));sessions.updateScreen(record.getId(),screen(today,75,false,false));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='SCREEN_TIME_HIGH'",Integer.class,child)).isEqualTo(2);
        for(int i=1;i<=3;i++)sessions.createScreen(child,screen(today.minusDays(i),75,false,false));
        activityAlerts.evaluate(child);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='SCREEN_TIME_PERSISTENT_HIGH' AND alert_level='WARNING'",Integer.class,child)).isEqualTo(1);
        settings.save(child,new com.familygrowth.activity.dto.ActivitySettingRequest(false,false,false,80,java.time.LocalTime.of(17,0)));
        assertThat(settings.get(child).getScreenReminderEnabled()).isFalse();
    }

    @Test void lowActivityNeedsSamplesAndOutdoorReminderIsDeduplicatedWithoutTreatingUnknownAsZero() {
        long owner=user(),child=child(owner);login(owner);var today=LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        sessions.createActivity(child,quick("BASKETBALL",today.minusDays(1),10,false));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_level='WARNING'",Integer.class,child)).isZero();
        for(int i=2;i<=5;i++)sessions.createActivity(child,quick("BASKETBALL",today.minusDays(i),10,false));
        activityAlerts.evaluate(child);activityAlerts.evaluate(child);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND alert_type='MVPA_TOO_LOW'",Integer.class,child)).isEqualTo(1);
        targets.create(child,new com.familygrowth.activity.dto.ActivityTargetRequest(com.familygrowth.activity.enums.ActivityTargetType.OUTDOOR,60,today,null,null));
        var setting=settings.save(child,new com.familygrowth.activity.dto.ActivitySettingRequest(false,true,false,80,java.time.LocalTime.MIDNIGHT));
        reminders.remind(setting);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND dedup_key LIKE 'activity-outdoor:%'",Integer.class,child)).isZero();
        sessions.createActivity(child,quick("SWIMMING",today,30,false));
        reminders.remind(settings.get(child));reminders.remind(settings.get(child));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND dedup_key LIKE 'activity-outdoor:%'",Integer.class,child)).isEqualTo(1);
        assertThat(settings.get(child).getLastTaskDate()).isEqualTo(today);
    }

    @Test void explicitZeroScreenObservationIsRecordedNotMissingAndCannotContradictPositiveRecords() {
        long owner=user(),child=child(owner);login(owner);var today=LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        targets.create(child,new com.familygrowth.activity.dto.ActivityTargetRequest(com.familygrowth.activity.enums.ActivityTargetType.SCREEN_MAX,0,today,null,null));
        var zero=new com.familygrowth.activity.dto.ScreenSessionRequest(com.familygrowth.activity.enums.ScreenDeviceType.OTHER,com.familygrowth.activity.enums.ScreenUsageType.OTHER,today,null,null,0,false,false,"明确确认未使用",true);
        var observation=sessions.createScreen(child,zero);
        assertThat(observation.getDataQuality()).isEqualTo("REPORTED_ZERO");assertThat(observation.getStartedAt()).isNull();
        assertThat(sessions.day(child,today).summary().getScreenMinutes()).isZero();
        assertThat(sessions.day(child,today).summary().getScreenContainsEstimates()).isFalse();
        assertThat(dailyTasks.list(child,today).getFirst().getTaskStatus()).isEqualTo(com.familygrowth.daily.enums.DailyTaskStatus.COMPLETED);
        assertThat(trends.trend(child,null,today,"7d").validScreenDays()).isEqualTo(1);
        sessions.createScreen(child,screen(today,20,false,false));
        assertThat(sessions.day(child,today).summary().getScreenMinutes()).isEqualTo(20);
        assertThatThrownBy(()->sessions.createScreen(child,zero)).hasMessageContaining("已有主动屏幕");
    }

    @Test void adminTypeManagementRequiresPlatformPermissionAndRecordsAudit() throws Exception {
        long owner=user(),child=child(owner);login(owner);
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
        var ownerToken=jwt.createAccessToken(new com.familygrowth.system.security.CurrentUser(owner,"owner",java.util.Set.of()));clearAuthentication();
        String code="ADMIN_TEST_"+IDS.incrementAndGet();
        String body="{\"activityCode\":\""+code+"\",\"nameCn\":\"新增球类\",\"category\":\"BALL_SPORT\",\"defaultIntensity\":\"MODERATE\",\"isExerciseDefault\":true,\"isOutdoorDefault\":true,\"isBoneStrengtheningDefault\":false,\"status\":\"ACTIVE\"}";
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/admin/activity-types").header("Authorization","Bearer "+ownerToken).contentType("application/json").content(body))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        long admin=user();db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1002,0)",IDS.incrementAndGet(),admin);
        var token=jwt.createAccessToken(new com.familygrowth.system.security.CurrentUser(admin,"admin",java.util.Set.of()));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/admin/activity-types").header("Authorization","Bearer "+token).contentType("application/json").content(body))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        long type=type(code);
        assertThat(db.queryForObject("SELECT is_mvpa_default FROM activity_type_definition WHERE id=?",Boolean.class,type)).isTrue();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/admin/activity-types/"+type).header("Authorization","Bearer "+token).contentType("application/json").content(body.replace("ACTIVE","DISABLED")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE resource_type='ACTIVITY_TYPE' AND resource_id=?",Integer.class,type)).isEqualTo(2);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/admin/activity-references").header("Authorization","Bearer "+token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/admin/activity-references").header("Authorization","Bearer "+token).contentType("application/json").content("{}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isMethodNotAllowed());
        login(owner);assertThat(sessions.types(child)).noneSatisfy(t->assertThat(t.getId()).isEqualTo(type));
    }

    @Test void httpSessionIdorAndAdminAuditHaveRealAuthenticationBoundaries() throws Exception {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var activity=sessions.createActivity(child,quick("BASKETBALL",date,60,true));
        var screen=sessions.createScreen(child,screen(date,35,false,false));
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
        for(String role:List.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","OUTSIDER")){
            long actor=role.equals("CHILD_OWNER")?owner:user();if(!java.util.Set.of("CHILD_OWNER","OUTSIDER").contains(role))member(child,actor,role);
            var token=jwt.createAccessToken(new com.familygrowth.system.security.CurrentUser(actor,"activity-test",java.util.Set.of()));clearAuthentication();
            boolean read=!java.util.Set.of("PICKUP_ONLY","OUTSIDER").contains(role),write=java.util.Set.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN").contains(role);
            for(String path:List.of("/api/v1/activities/"+activity.getId(),"/api/v1/screen-sessions/"+screen.getId(),"/api/v1/children/"+child+"/activity/today","/api/v1/children/"+child+"/activity-types"))
                mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).header("Authorization","Bearer "+token)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(read?200:403));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/screen-sessions/"+screen.getId()).header("Authorization","Bearer "+token)
                    .contentType("application/json").content("{\"deviceType\":\"TV\",\"usageType\":\"VIDEO\",\"screenDate\":\""+date+"\",\"durationMinutes\":35}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(write?200:403));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/admin/activity-records").param("childId",String.valueOf(child)).header("Authorization","Bearer "+token))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        }
        long admin=user();db.update("INSERT INTO sys_user_role(id,user_id,role_id,created_by) VALUES(?,?,1001,0)",IDS.incrementAndGet(),admin);
        var token=jwt.createAccessToken(new com.familygrowth.system.security.CurrentUser(admin,"activity-admin",java.util.Set.of()));
        for(String path:List.of("activity-records","screen-records"))mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/admin/"+path).param("childId",String.valueOf(child)).header("Authorization","Bearer "+token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND action='ADMIN_READ' AND resource_type IN ('ACTIVITY_SESSION','SCREEN_SESSION')",Integer.class,child)).isEqualTo(2);
    }

    @Test void invalidActivityQueryParametersReturnClientErrorsNotServerErrors() throws Exception {
        long owner=user(),child=child(owner);
        db.update("INSERT INTO sys_user_role(id,user_id,role_id) VALUES(?,?,1001)",IDS.incrementAndGet(),owner);
        var token=jwt.createAccessToken(new com.familygrowth.system.security.CurrentUser(owner,"activity-query",java.util.Set.of()));
        clearAuthentication();
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
        for(String path:List.of("/api/v1/children/"+child+"/activities?from=not-a-date",
                "/api/v1/children/"+child+"/activities?intensity=IMPOSSIBLE",
                "/api/v1/children/"+child+"/activity/not-a-date",
                "/api/v1/children/"+child+"/screen-sessions?page=invalid",
                "/api/v1/admin/activity-records","/api/v1/admin/screen-records"))
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).header("Authorization","Bearer "+token))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
    }

    @Test void targetDatesAreInclusiveNonoverlappingAndNullCanClearEndDate() {
        long owner = user(), child = child(owner);
        login(owner);
        var from = LocalDate.of(2026, 9, 1);
        var first = targets.create(child, target(from, from.plusDays(3)));
        assertThat(first.getSourceType()).isEqualTo("PARENT_DEFINED");
        assertThatThrownBy(() -> targets.create(child, target(from.plusDays(3), null))).hasMessageContaining("重叠");
        var second = targets.create(child, target(from.plusDays(4), from.plusDays(6)));
        assertThatThrownBy(() -> targets.update(first.getId(), target(from, null))).hasMessageContaining("重叠");
        targets.delete(second.getId());
        var updated = targets.update(first.getId(), new com.familygrowth.activity.dto.ActivityTargetRequest(
                com.familygrowth.activity.enums.ActivityTargetType.SCREEN_MAX, 35, from, null, null));
        assertThat(updated.getValidTo()).isNull();
        assertThat(updated.getRemark()).isNull();
        assertThat(updated.getTargetValueMinutes()).isEqualTo(35);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND resource_type='ACTIVITY_TARGET'", Integer.class, child)).isEqualTo(4);
    }

    @Test void targetsAndReferencesUseCentralFamilyPermissionMatrixAndResourceIdorGuard() {
        long owner = user(), child = child(owner);
        login(owner);
        var request = target(LocalDate.of(2026, 9, 1), null);
        var target = targets.create(child, request);
        for (String role : List.of("CHILD_ADMIN", "GUARDIAN", "VIEWER", "PICKUP_ONLY", "OUTSIDER")) {
            long actor = user();
            if (!role.equals("OUTSIDER")) member(child, actor, role);
            login(actor);
            if (java.util.Set.of("PICKUP_ONLY", "OUTSIDER").contains(role)) {
                assertThatThrownBy(() -> targets.list(child)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(() -> targets.reference(child, null, "WHO")).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
            } else {
                assertThat(targets.list(child)).hasSize(1);
                assertThat(targets.reference(child, null, "WHO").supported()).isTrue();
            }
            if (java.util.Set.of("CHILD_ADMIN", "GUARDIAN").contains(role)) {
                assertThat(targets.update(target.getId(), request).getId()).isEqualTo(target.getId());
            } else {
                assertThatThrownBy(() -> targets.update(target.getId(), request)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(() -> targets.delete(target.getId())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
            }
        }
    }

    @Test void concurrentFamilyTargetCreationCannotInstallOverlappingRanges() throws Exception {
        long owner = user(), child = child(owner);
        var request = target(LocalDate.of(2026, 9, 1), null);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var start = new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> create = () -> {
                login(owner);
                try {
                    start.await();
                    targets.create(child, request);
                    return true;
                } catch (com.familygrowth.common.exception.BusinessException expected) {
                    assertThat(expected).hasMessageContaining("重叠");
                    return false;
                } finally { clearAuthentication(); }
            };
            var first = executor.submit(create);
            var second = executor.submit(create);
            start.countDown();
            assertThat(List.of(first.get(10, java.util.concurrent.TimeUnit.SECONDS), second.get(10, java.util.concurrent.TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        }
        login(owner);
        assertThat(targets.list(child)).hasSize(1);
    }

    @Test void authoritativeRangesRetainAgeBoundariesAndWeeklySemantics() {
        LocalDate birthday = LocalDate.of(2000, 1, 1);
        Integer[][] bands = {{0,12,null,null,0},{12,24,180,null,0},{24,36,180,null,60},{36,60,180,60,60},{60,216,null,60,null}};
        for (var band : bands) {
            for (var date : List.of(birthday.plusMonths(band[0]), birthday.plusMonths(band[1]).minusDays(1))) {
                var reference = references.reference(birthday, date);
                assertThat(reference.supported()).isTrue();
                assertThat(reference.range().getRecommendedActivityMinutes()).isEqualTo(band[2]);
                assertThat(reference.range().getRecommendedMvpaMinutes()).isEqualTo(band[3]);
                assertThat(reference.range().getRecommendedScreenMaxMinutes()).isEqualTo(band[4]);
                assertThat(reference.range().getRecommendedOutdoorMinutes()).isNull();
                assertThat(reference.range().getMvpaBasis()).isEqualTo(band[0] == 60 ? "WEEKLY_DAILY_AVERAGE" : "DAILY");
                assertThat(reference.standard().getStandardVersion()).isEqualTo(band[0] == 60 ? "2020" : "2019");
                assertThat(reference.standard().getSource()).startsWith("https://www.who.int/");
                assertThat(reference.standard().getRetrievedAt()).isEqualTo(LocalDate.of(2026, 9, 8));
            }
        }
        assertThat(references.reference(birthday, birthday.plusYears(18)).supported()).isFalse();
        assertThat(references.reference(null, birthday).supported()).isFalse();
        assertThat(references.reference(birthday, birthday.minusDays(1)).supported()).isFalse();
    }

    @Test void typeSeedCoversRequestedSportsAndDoesNotPretendPeIntensityWasMeasured() {
        var codes = db.queryForList("SELECT activity_code FROM activity_type_definition WHERE status='ACTIVE' AND deleted=0", String.class);
        assertThat(codes).contains("WALKING", "RUNNING", "CYCLING", "FOOTBALL", "BASKETBALL", "BADMINTON", "TABLE_TENNIS", "TENNIS",
                "SWIMMING", "JUMP_ROPE", "DANCE", "GYMNASTICS", "MARTIAL_ARTS", "PLAYGROUND", "PE_CLASS", "HIKING", "FREE_PLAY", "OTHER");
        assertThat(db.queryForObject("SELECT default_intensity FROM activity_type_definition WHERE activity_code='PE_CLASS'", String.class)).isEqualTo("UNKNOWN");
        assertThat(db.queryForObject("SELECT is_exercise_default FROM activity_type_definition WHERE activity_code='FREE_PLAY'", Boolean.class)).isFalse();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM activity_type_definition WHERE is_mvpa_default <> (default_intensity IN ('MODERATE','VIGOROUS','VERY_VIGOROUS'))", Integer.class)).isZero();
    }
}
