package com.familygrowth.integration;
import com.familygrowth.medical.service.MedicalVisitService;
import com.familygrowth.medical.dto.MedicalVisitRequest;
import com.familygrowth.medical.enums.*;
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
import static org.assertj.core.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL",matches=".+")
@SpringBootTest(properties={"spring.datasource.url=${MYSQL_TEST_URL}","spring.datasource.username=${MYSQL_TEST_USER:root}","spring.datasource.password=${MYSQL_TEST_PASSWORD:}","children-assistantor.auth.jwt-secret=only-for-integration-tests-0123456789012345678901234567890123456789","children-assistantor.alert.scheduler-cron=-","children-assistantor.daily.task-cron=-","children-assistantor.daily.reminder-cron=-","children-assistantor.feishu.enabled=false"})
class MedicalVisitMySqlTest {
 @Autowired JdbcTemplate db; @Autowired MedicalVisitService service;
 static final java.util.concurrent.atomic.AtomicLong IDS=new java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis()*100);
 long user(){long id=IDS.incrementAndGet();db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,'test','医疗测试')",id,"medical-"+id);return id;}
 void member(long child,long user,String role){db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER',?,NOW())",IDS.incrementAndGet(),child,user,role);}
 long child(long owner){long id=IDS.incrementAndGet();db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,'医疗测试','MALE','2019-01-01','Asia/Shanghai')",id);member(id,owner,"CHILD_OWNER");return id;}
 void login(long id){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(id,"test",Set.of()),null,List.of()));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 MedicalVisitRequest request(LocalDate date,VisitStatus status){return new MedicalVisitRequest(null,date,null,null,VisitType.OUTPATIENT,"用户填写的医院",null,"儿科",null,null,"用户填写的就医原因",null,null,null,status);}
 @Test void plannedIsNotActualAndTimelineIsDeduplicatedAndDeleted(){long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(1);var visit=service.create(child,request(date,VisitStatus.PLANNED));assertThat(timeline(child)).isZero();service.update(visit.getId(),request(date,VisitStatus.COMPLETED));service.update(visit.getId(),request(date,VisitStatus.COMPLETED));assertThat(timeline(child)).isEqualTo(1);assertThat(service.get(visit.getId()).getVisitReason()).isEqualTo("用户填写的就医原因");service.delete(visit.getId());assertThat(timeline(child)).isZero();assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND action='VIEW_MEDICAL_VISIT'",Integer.class,child)).isPositive();}
 int timeline(long child){return db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='MEDICAL_VISIT' AND deleted=0",Integer.class,child);}
 @Test void allRolesSeparateMedicalReadRecordAndManagement(){long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(1);var row=service.create(child,request(date,VisitStatus.COMPLETED));for(String role:List.of("CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","UNRELATED")){long actor=user();if(!role.equals("UNRELATED"))member(child,actor,role);login(actor);boolean read=Set.of("CHILD_ADMIN","GUARDIAN").contains(role);if(read){assertThat(service.get(row.getId()).getChildId()).isEqualTo(child);assertThatCode(()->service.create(child,request(date,VisitStatus.PLANNED))).doesNotThrowAnyException();}else {assertThatThrownBy(()->service.get(row.getId())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);assertThatThrownBy(()->service.create(child,request(date,VisitStatus.PLANNED))).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);}if(role.equals("CHILD_ADMIN"))service.update(row.getId(),request(date,VisitStatus.COMPLETED));else assertThatThrownBy(()->service.update(row.getId(),request(date,VisitStatus.COMPLETED))).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);}}
 @Test void futurePlansAllowedButFutureActualRejected(){long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().plusDays(2);assertThat(service.create(child,request(date,VisitStatus.PLANNED)).getVisitDate()).isEqualTo(date);assertThatThrownBy(()->service.create(child,request(date,VisitStatus.COMPLETED))).hasMessageContaining("未来");}
}
