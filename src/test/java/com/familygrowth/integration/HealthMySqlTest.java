package com.familygrowth.integration;

import com.familygrowth.health.service.*;
import com.familygrowth.health.dto.TemperatureRequest;
import com.familygrowth.health.enums.MeasurementSite;
import com.familygrowth.daily.service.DailyRecordService;
import com.familygrowth.daily.enums.SummarySource;
import com.familygrowth.system.security.CurrentUser;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL",matches=".+")
@SpringBootTest(properties={"spring.datasource.url=${MYSQL_TEST_URL}","spring.datasource.username=${MYSQL_TEST_USER:root}","spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
        "children-assistantor.auth.jwt-secret=only-for-integration-tests-0123456789012345678901234567890123456789",
        "children-assistantor.alert.scheduler-cron=-","children-assistantor.daily.task-cron=-","children-assistantor.daily.reminder-cron=-","children-assistantor.feishu.enabled=false"})
class HealthMySqlTest {
    @Autowired JdbcTemplate db;
    @Autowired TemperatureService temperatures;
    @Autowired SymptomService symptoms;
    @Autowired HealthDailySummaryService summaries;
    @Autowired DailyRecordService daily;
    private static final java.util.concurrent.atomic.AtomicLong IDS=new java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis()*100+900000);
    long user(){long id=IDS.incrementAndGet();db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,'test','健康测试')",id,"health-"+id);return id;}
    long child(long owner){long id=IDS.incrementAndGet();db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,'健康测试','MALE','2019-01-01','Asia/Shanghai')",id);member(id,owner,"CHILD_OWNER");return id;}
    void member(long child,long user,String role){db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER',?,NOW())",IDS.incrementAndGet(),child,user,role);}
    void login(long user){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(user,"health-test",Set.of()),null,List.of()));}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    TemperatureRequest request(LocalDate date,int hour,String value){return new TemperatureRequest(null,date.atTime(hour,0),new BigDecimal(value),MeasurementSite.AXILLARY,null,null,false,null);}

    @Test void oneOngoingSymptomKeepsHistoricalObservationsAndResolvesAcrossDays(){
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(5);
        var row=symptoms.create(child,new com.familygrowth.health.dto.SymptomRequest(83002L,null,date,null,com.familygrowth.health.enums.HealthSeverity.MILD,true,null,null,"开始咳嗽",null));
        symptoms.observe(row.getId(),new com.familygrowth.health.dto.SymptomObservationRequest(date.plusDays(1).atTime(10,0),com.familygrowth.health.enums.HealthSeverity.MODERATE,com.familygrowth.health.enums.SymptomStatus.WORSENING,null,"加重"));
        assertThat(symptoms.get(row.getId()).getSeverityLevel()).isEqualTo(com.familygrowth.health.enums.HealthSeverity.MODERATE);
        assertThat(summaries.recalculateDay(child,date).getMaxSymptomSeverity()).isEqualTo(com.familygrowth.health.enums.HealthSeverity.MILD);
        assertThat(summaries.recalculateDay(child,date.plusDays(1)).getMaxSymptomSeverity()).isEqualTo(com.familygrowth.health.enums.HealthSeverity.MODERATE);
        symptoms.observe(row.getId(),new com.familygrowth.health.dto.SymptomObservationRequest(date.plusDays(2).atTime(10,0),com.familygrowth.health.enums.HealthSeverity.MILD,com.familygrowth.health.enums.SymptomStatus.IMPROVING,null,"改善"));
        symptoms.resolve(row.getId(),new com.familygrowth.health.dto.SymptomResolveRequest(date.plusDays(3).atTime(12,0),"恢复"));
        assertThat(symptoms.get(row.getId()).getIsOngoing()).isFalse();
        assertThat(daily.get(child,date.plusDays(3)).getHasSymptom()).isTrue();
        assertThat(daily.get(child,date.plusDays(4)).getHasSymptom()).isNull();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_symptom_record WHERE child_id=? AND deleted=0",Integer.class,child)).isEqualTo(1);
        assertThat(symptoms.observations(row.getId())).hasSize(3);
        symptoms.delete(row.getId());
        assertThat(daily.get(child,date).getHasSymptom()).isNull();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_symptom_observation WHERE child_id=?",Integer.class,child)).isEqualTo(3);
    }

    @Test void allSymptomSeedsExistAndNoDiagnosisOrClinicalThresholdIsInvented(){
        assertThat(db.queryForObject("SELECT COUNT(*) FROM symptom_definition WHERE id BETWEEN 83001 AND 83023",Integer.class)).isEqualTo(23);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM symptom_definition WHERE symptom_code IN ('FLU','COVID','PNEUMONIA','COLD')",Integer.class)).isZero();
    }
    @Test void temperatureCrudRecalculatesMaximumLatestAndProtectsDailyWithoutErasingOtherFields(){
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        var a=temperatures.create(child,request(date,9,"37.8"));var b=temperatures.create(child,request(date,10,"38.2"));var c=temperatures.create(child,request(date,11,"37.6"));
        var day=summaries.recalculateDay(child,date);assertThat(day.getMaxTemperatureCelsius()).isEqualByComparingTo("38.2");assertThat(day.getLatestTemperatureCelsius()).isEqualByComparingTo("37.6");
        assertThat(day.getHasFeverRecord()).isNull();assertThat(daily.get(child,date).getTemperatureSourceType()).isEqualTo(SummarySource.HEALTH);
        assertThat(daily.get(child,date).getTemperatureCelsius()).isEqualByComparingTo("38.2");
        db.update("UPDATE child_daily_record SET water_ml=500 WHERE child_id=? AND record_date=?",child,date);
        var high=temperatures.create(child,request(date,12,"38.7"));temperatures.delete(high.getId());
        assertThat(daily.get(child,date).getTemperatureCelsius()).isEqualByComparingTo("38.2");
        temperatures.update(b.getId(),request(date.minusDays(1),10,"38.2"));
        assertThat(daily.get(child,date).getTemperatureCelsius()).isEqualByComparingTo("37.8");
        assertThat(daily.get(child,date.minusDays(1)).getTemperatureCelsius()).isEqualByComparingTo("38.2");
        temperatures.delete(a.getId());temperatures.delete(c.getId());
        assertThat(daily.get(child,date).getTemperatureCelsius()).isNull();assertThat(daily.get(child,date).getWaterMl()).isEqualTo(500);
        assertThat(summaries.recalculateDay(child,date).getMaxTemperatureCelsius()).isNull();
        assertThat(db.queryForObject("SELECT max_temperature_celsius FROM child_health_daily WHERE child_id=? AND summary_date=?",BigDecimal.class,child,date)).isNull();
    }
    @Test void sixRolesAndCrossFamilyEpisodeAreEnforced(){
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);var row=temperatures.create(child,request(date,9,"37.0"));
        for(String role:List.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","UNRELATED")){
            long actor=role.equals("CHILD_OWNER")?owner:user();if(!role.equals("CHILD_OWNER")&&!role.equals("UNRELATED"))member(child,actor,role);login(actor);
            boolean read=!Set.of("PICKUP_ONLY","UNRELATED").contains(role);boolean write=Set.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN").contains(role);
            if(read)assertThat(temperatures.get(row.getId()).getChildId()).isEqualTo(child);else assertThatThrownBy(()->temperatures.get(row.getId())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
            if(write)assertThatCode(()->temperatures.update(row.getId(),request(date,9,"37.0"))).doesNotThrowAnyException();else assertThatThrownBy(()->temperatures.update(row.getId(),request(date,9,"37.0"))).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        }
        long other=child(owner),episode=IDS.incrementAndGet();db.update("INSERT INTO child_health_episode(id,child_id,episode_type,title,timezone,started_at,start_utc,episode_status) VALUES(?,?,'OTHER','用户事件','Asia/Shanghai',?,?,'OPEN')",episode,other,date.atStartOfDay(),date.minusDays(1).atTime(16,0));login(owner);
        assertThatThrownBy(()->temperatures.create(child,new TemperatureRequest(episode,date.atTime(10,0),new BigDecimal("37.0"),MeasurementSite.EAR,null,null,false,null))).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        assertThatThrownBy(()->db.update("UPDATE child_temperature_record SET health_episode_id=? WHERE id=?",episode,row.getId())).isInstanceOf(org.springframework.dao.DataAccessException.class);
    }
    @Test void futureInvalidTemperatureAndUnattributedDiagnosisAreRejected(){
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(3);
        assertThatThrownBy(()->temperatures.create(child,request(date,10,"99.0"))).hasMessageContaining("无效");
        assertThatThrownBy(()->temperatures.create(child,request(LocalDate.now().plusDays(2),10,"37.0"))).hasMessageContaining("未来");
        assertThatThrownBy(()->db.update("INSERT INTO child_health_episode(id,child_id,episode_type,title,timezone,started_at,start_utc,episode_status,reported_diagnosis_text) VALUES(?,?,'OTHER','用户事件','UTC',?,?,'OPEN','用户提供的诊断')",IDS.incrementAndGet(),child,date.atStartOfDay(),date.atStartOfDay())).isInstanceOf(org.springframework.dao.DataAccessException.class);
    }
}
