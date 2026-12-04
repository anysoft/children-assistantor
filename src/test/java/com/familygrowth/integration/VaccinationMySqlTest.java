package com.familygrowth.integration;

import com.familygrowth.preventive.dto.VaccineDtos.*;
import com.familygrowth.preventive.service.VaccineService;
import com.familygrowth.preventive.service.VaccinationScheduleService.Status;
import com.familygrowth.system.security.CurrentUser;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.assertj.core.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL", matches=".+")
@SpringBootTest(properties={"spring.datasource.url=${MYSQL_TEST_URL}","spring.datasource.username=${MYSQL_TEST_USER:root}","spring.datasource.password=${MYSQL_TEST_PASSWORD:}","children-assistantor.auth.jwt-secret=only-for-integration-tests-0123456789012345678901234567890123456789","children-assistantor.alert.scheduler-cron=-","children-assistantor.daily.task-cron=-","children-assistantor.daily.reminder-cron=-","children-assistantor.feishu.enabled=false"})
class VaccinationMySqlTest {
    @Autowired JdbcTemplate db;
    @Autowired VaccineService service;
    @Autowired com.familygrowth.preventive.service.VisionService vision;
    @Autowired com.familygrowth.preventive.service.VisionMeasurementService measurements;
    @Autowired com.familygrowth.preventive.service.DentalService dental;
    @Autowired com.familygrowth.preventive.service.PhysicalExamService physical;
    @Autowired com.familygrowth.preventive.service.PreventiveReminderService preventiveReminders;
    @Autowired com.familygrowth.alert.service.AlertService alerts;
    @Autowired com.familygrowth.daily.service.DailyTaskService dailyTasks;
    @Autowired com.familygrowth.medical.service.HealthAttachmentService attachments;

    @Test void allSixRolesAreEnforcedAcrossPreventiveDomainsAndAttachments() throws Exception {
        long owner=user(),child=child(owner);login(owner,"VACCINATION_STANDARD_MANAGE");
        var vaccine=definition();var vr=request(vaccine.id(),null,null);var vaccination=service.create(child,vr);
        var eye=vision.create(child,visionRequest());var date=LocalDate.now().minusDays(1);
        var dr=new com.familygrowth.preventive.dto.DentalDtos.VisitRequest(date,com.familygrowth.preventive.dto.DentalDtos.VisitType.ROUTINE_CHECK,null,null,null,null,null,null,RecordSource.PARENT_REPORTED);
        var dentalRecord=dental.createVisit(child,dr);
        var pr=new com.familygrowth.preventive.dto.PhysicalDtos.Request(date,com.familygrowth.preventive.dto.PhysicalDtos.ExamType.SCHOOL_PHYSICAL,null,null,null,null,null,null,null,null,null,null,RecordSource.SCHOOL);
        var physicalRecord=physical.create(child,pr);
        var type=com.familygrowth.medical.service.HealthAttachmentService.OwnerType.VACCINATION;
        var file=new org.springframework.mock.web.MockMultipartFile("file","proof.pdf","application/pdf","%PDF-1.4\nsynthetic".getBytes());
        var proof=attachments.upload(child,type,vaccination.id(),file);
        for(String role:List.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","UNRELATED")) {
            long actor=role.equals("CHILD_OWNER")?owner:user();
            if(!role.equals("CHILD_OWNER")&&!role.equals("UNRELATED"))member(child,actor,role);
            login(actor);
            if(Set.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN").contains(role)) {
                assertThat(service.get(vaccination.id()).childId()).isEqualTo(child);service.update(vaccination.id(),vr);
                assertThat(vision.get(eye.exam().id()).exam().childId()).isEqualTo(child);vision.update(eye.exam().id(),visionRequest());
                assertThat(dental.getVisit(dentalRecord.id()).childId()).isEqualTo(child);dental.updateVisit(dentalRecord.id(),dr);
                assertThat(physical.get(physicalRecord.exam().id()).exam().childId()).isEqualTo(child);physical.update(physicalRecord.exam().id(),pr);
                assertThat(attachments.download(proof.id()).bytes()).isNotEmpty();
                var extra=attachments.upload(child,type,vaccination.id(),file);attachments.delete(extra.id());
            } else {
                assertThatThrownBy(()->service.get(vaccination.id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->service.update(vaccination.id(),vr)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->vision.get(eye.exam().id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->vision.update(eye.exam().id(),visionRequest())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->dental.getVisit(dentalRecord.id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->dental.updateVisit(dentalRecord.id(),dr)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->physical.get(physicalRecord.exam().id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->physical.update(physicalRecord.exam().id(),pr)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->attachments.download(proof.id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->attachments.upload(child,type,vaccination.id(),file)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
            }
        }
    }

    @Test void vaccinationReminderCompletionFollowsActualRecordAndReopensAfterDeletion() {
        long owner=user(),child=child(owner);login(owner,"VACCINATION_STANDARD_MANAGE");
        var vaccine=definition();var standard=service.importStandard(reference(vaccine.id(),"reminder-test"));
        service.saveSetting(child,new SettingRequest(standard.id(),true,7));
        preventiveReminders.refresh(child);
        var record=service.create(child,request(vaccine.id(),null,null));preventiveReminders.refresh(child);
        assertThat(db.queryForObject("SELECT task_status FROM child_daily_task WHERE child_id=? AND source_type='PREVENTIVE'",String.class,child)).isEqualTo("COMPLETED");
        service.delete(record.id());preventiveReminders.refresh(child);
        assertThat(db.queryForObject("SELECT task_status FROM child_daily_task WHERE child_id=? AND source_type='PREVENTIVE'",String.class,child)).isEqualTo("PENDING");
        assertThat(db.queryForObject("SELECT event_status FROM alert_event WHERE child_id=? AND source_type='PREVENTIVE'",String.class,child)).isEqualTo("TRIGGERED");
        preventiveReminders.refresh(child);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND source_type='PREVENTIVE'",Integer.class,child)).isEqualTo(1);
    }

    @Test void healthAttachmentsRequireOwnerChildPermissionAndRejectActiveContent() throws Exception {
        long owner=user(),child=child(owner);login(owner);var exam=vision.create(child,visionRequest());
        var type=com.familygrowth.medical.service.HealthAttachmentService.OwnerType.VISION_EXAM;
        var content="%PDF-1.4\nsynthetic test fixture".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        var file=new org.springframework.mock.web.MockMultipartFile("file","../report.pdf","application/pdf",content);
        var attachment=attachments.upload(child,type,exam.exam().id(),file);
        assertThat(attachment.originalName()).doesNotContain("/");
        assertThat(attachments.download(attachment.id()).bytes()).containsExactly(content);
        assertThatThrownBy(()->attachments.upload(child,type,exam.exam().id(),new org.springframework.mock.web.MockMultipartFile("file","fake.pdf","application/pdf","<script>alert(1)</script>".getBytes()))).isInstanceOf(com.familygrowth.common.exception.BusinessException.class);
        long other=child(owner);assertThatThrownBy(()->attachments.upload(other,type,exam.exam().id(),file)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        for(String role:List.of("VIEWER","PICKUP_ONLY","UNRELATED")) {
            long actor=user();if(!role.equals("UNRELATED"))member(child,actor,role);login(actor);
            assertThatThrownBy(()->attachments.download(attachment.id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        }
        login(owner);attachments.delete(attachment.id());
        assertThatThrownBy(()->attachments.download(attachment.id())).isInstanceOf(com.familygrowth.common.exception.ResourceNotFoundException.class);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND action='DOWNLOAD_HEALTH_ATTACHMENT'",Integer.class,child)).isEqualTo(1);
    }

    @Test void explicitFollowupReminderIsIdempotentAndPrivateAndCancelledAfterDeletion() {
        long owner=user(),child=child(owner);login(owner);var today=LocalDate.now();
        var visit=dental.createVisit(child,new com.familygrowth.preventive.dto.DentalDtos.VisitRequest(today.minusDays(1),
                com.familygrowth.preventive.dto.DentalDtos.VisitType.ROUTINE_CHECK,null,null,null,null,null,today,RecordSource.DOCTOR));
        SecurityContextHolder.clearContext();preventiveReminders.refresh(child);preventiveReminders.refresh(child);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_daily_task WHERE child_id=? AND source_type='PREVENTIVE'",Integer.class,child)).isEqualTo(1);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE child_id=? AND source_type='PREVENTIVE'",Integer.class,child)).isEqualTo(1);
        long viewer=user();member(child,viewer,"VIEWER");login(viewer);
        assertThat(alerts.listChild(child,null,1,100).records()).isEmpty();
        assertThat(alerts.listForCurrentUser(null,1,100).records()).isEmpty();
        assertThat(dailyTasks.list(child,today)).isEmpty();
        login(owner);dental.deleteVisit(visit.id());SecurityContextHolder.clearContext();preventiveReminders.refresh(child);
        assertThat(db.queryForObject("SELECT task_status FROM child_daily_task WHERE child_id=? AND source_type='PREVENTIVE'",String.class,child)).isEqualTo("CANCELLED");
        assertThat(db.queryForObject("SELECT event_status FROM alert_event WHERE child_id=? AND source_type='PREVENTIVE'",String.class,child)).isEqualTo("CANCELLED");
    }

    @Test void physicalCreatesRealGrowthAndVisionAndMetricsDoNotFloodTimeline() {
        long owner=user(),child=child(owner);login(owner,"PHYSICAL_METRIC_MANAGE");var date=LocalDate.now().minusDays(1);
        var growthRequest=new com.familygrowth.growth.dto.GrowthRecordRequest(date,new java.math.BigDecimal("120"),new java.math.BigDecimal("22"),null,null,null,
                com.familygrowth.growth.enums.MeasurementSource.HOSPITAL,null);
        var request=new com.familygrowth.preventive.dto.PhysicalDtos.Request(date,com.familygrowth.preventive.dto.PhysicalDtos.ExamType.SCHOOL_PHYSICAL,
                "学校",null,null,null,null,null,null,growthRequest,null,visionRequest(),RecordSource.SCHOOL);
        var exam=physical.create(child,request);
        assertThat(exam.growth().getId()).isEqualTo(exam.exam().growthRecordId());
        assertThat(exam.vision().exam().id()).isEqualTo(exam.exam().visionExamId());
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_growth_record WHERE id=?",Integer.class,exam.exam().growthRecordId())).isEqualTo(1);
        var def=physical.createDefinition(new com.familygrowth.preventive.dto.PhysicalDtos.DefinitionRequest("TEST_"+IDS.incrementAndGet(),"原始测量",null,"TEST",com.familygrowth.preventive.dto.PhysicalDtos.ValueType.NUMERIC,"test",null,0));
        var metric=new com.familygrowth.preventive.dto.PhysicalDtos.MetricRequest(def.id(),new java.math.BigDecimal("1.5"),null,null,"test",null,com.familygrowth.preventive.dto.PhysicalDtos.ResultFlag.NOT_RECORDED,null);
        physical.saveMetric(exam.exam().id(),metric);physical.saveMetric(exam.exam().id(),metric);
        assertThat(physical.get(exam.exam().id()).metrics()).hasSize(1);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='PHYSICAL_EXAM' AND deleted=0",Integer.class,child)).isEqualTo(1);
        assertThatThrownBy(()->physical.saveMetric(exam.exam().id(),new com.familygrowth.preventive.dto.PhysicalDtos.MetricRequest(def.id(),null,"invalid type",null,null,null,com.familygrowth.preventive.dto.PhysicalDtos.ResultFlag.NOT_RECORDED,null))).isInstanceOf(com.familygrowth.common.exception.BusinessException.class);
        physical.delete(exam.exam().id());assertThat(vision.get(exam.exam().visionExamId()).exam().childId()).isEqualTo(child);
    }

    @Test void dentalRetainsPrimaryLossAndPermanentEruptionWithoutInferringHealth() {
        long owner=user(),child=child(owner);login(owner);var date=LocalDate.now().minusDays(1);
        var visitRequest=new com.familygrowth.preventive.dto.DentalDtos.VisitRequest(date,
                com.familygrowth.preventive.dto.DentalDtos.VisitType.FLUORIDE,"用户记录机构",null,null,null,null,date.plusMonths(1),RecordSource.DOCTOR);
        var visit=dental.createVisit(child,visitRequest);dental.updateVisit(visit.id(),visitRequest);
        var lost=new com.familygrowth.preventive.dto.DentalDtos.EventRequest("51",com.familygrowth.preventive.dto.DentalDtos.EventType.LOST,date,visit.id(),null,RecordSource.PARENT_REPORTED);
        var event=dental.createEvent(child,lost);dental.updateEvent(event.id(),lost);
        dental.createEvent(child,new com.familygrowth.preventive.dto.DentalDtos.EventRequest("11",com.familygrowth.preventive.dto.DentalDtos.EventType.ERUPTED,date,null,null,RecordSource.PARENT_REPORTED));
        assertThat(dental.chart(child).definitions()).hasSize(52);
        assertThat(dental.chart(child).events()).extracting(com.familygrowth.preventive.dto.DentalDtos.Event::eventType).containsExactly("LOST","ERUPTED");
        assertThatThrownBy(()->dental.createEvent(child,new com.familygrowth.preventive.dto.DentalDtos.EventRequest("58",com.familygrowth.preventive.dto.DentalDtos.EventType.OTHER,date,null,null,RecordSource.PARENT_REPORTED))).isInstanceOf(com.familygrowth.common.exception.BusinessException.class);
        long other=child(owner);assertThatThrownBy(()->dental.createEvent(other,lost)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='DENTAL_VISIT' AND deleted=0",Integer.class,child)).isEqualTo(1);
        dental.deleteEvent(event.id());assertThat(dental.chart(child).events()).hasSize(1);
        dental.deleteVisit(visit.id());assertThat(dental.listVisit(child,date,date)).isEmpty();
    }

    @Test void axialAndGlassesKeepIndependentEyesAndRejectForeignExam() {
        long owner=user(),child=child(owner);login(owner);var exam=vision.create(child,visionRequest());
        var date=LocalDate.now().minusDays(1);
        var axialRequest=new com.familygrowth.preventive.dto.VisionMeasurementDtos.AxialRequest(exam.exam().id(),date,
                new java.math.BigDecimal("23.100"),null,"原报告设备",null,RecordSource.HOSPITAL,null);
        var axial=measurements.createAxial(child,axialRequest);
        assertThat(axial.leftEyeMm()).isNull();
        assertThat(measurements.updateAxial(axial.id(),axialRequest).rightEyeMm()).isEqualByComparingTo("23.1");
        var prescriptionRequest=new com.familygrowth.preventive.dto.VisionMeasurementDtos.PrescriptionRequest(exam.exam().id(),date,
                new java.math.BigDecimal("-2.00"),new java.math.BigDecimal("-1.00"),90,null,null,null,null,null,null,
                "原报告机构",RecordSource.HOSPITAL,null);
        var prescription=measurements.createPrescription(child,prescriptionRequest);
        assertThat(measurements.updatePrescription(prescription.id(),prescriptionRequest).leftSphere()).isNull();
        assertThat(measurements.listAxial(child,date,date)).hasSize(1);
        assertThat(measurements.listPrescription(child,date,date)).hasSize(1);
        long other=child(owner);
        assertThatThrownBy(()->measurements.createAxial(other,axialRequest)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        assertThatThrownBy(()->measurements.createPrescription(other,prescriptionRequest)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
        measurements.deleteAxial(axial.id());measurements.deletePrescription(prescription.id());
        assertThat(measurements.listAxial(child,date,date)).isEmpty();
        assertThat(measurements.listPrescription(child,date,date)).isEmpty();
    }

    com.familygrowth.preventive.dto.VisionDtos.ExamRequest visionRequest() {
        return new com.familygrowth.preventive.dto.VisionDtos.ExamRequest(LocalDate.now().minusDays(1),
                com.familygrowth.preventive.dto.VisionDtos.ExamType.SCHOOL_SCREENING,
                com.familygrowth.preventive.dto.VisionDtos.AcuityScale.DECIMAL,"学校",null,
                new java.math.BigDecimal("0.8"),null,null,null,null,RecordSource.SCHOOL,null,null,
                List.of(new com.familygrowth.preventive.dto.VisionDtos.Refraction(
                        com.familygrowth.preventive.dto.VisionDtos.Eye.RIGHT,new java.math.BigDecimal("-2.00"),
                        new java.math.BigDecimal("-1.00"),90,"用户填写的测量方法",
                        com.familygrowth.preventive.dto.VisionDtos.Cycloplegic.UNKNOWN,null)));
    }

    @Test void visionSingleEyeCalculationTimelineAndDeletion() {
        long owner=user(),child=child(owner);login(owner);
        var row=vision.create(child,visionRequest());
        assertThat(row.exam().uncorrectedVisualAcuityLeft()).isNull();
        assertThat(row.refractions().getFirst().sphericalEquivalent()).isEqualByComparingTo("-2.50");
        assertThat(row.refractions().getFirst().cycloplegic()).isEqualTo("UNKNOWN");
        vision.update(row.exam().id(),visionRequest());
        assertThat(vision.trend(child,LocalDate.now().minusDays(10),LocalDate.now())).hasSize(1);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='VISION_EXAM' AND deleted=0",Integer.class,child)).isEqualTo(1);
        vision.delete(row.exam().id());
        assertThat(vision.list(child,LocalDate.now().minusDays(10),LocalDate.now())).isEmpty();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_refraction_record WHERE vision_exam_id=?",Integer.class,row.exam().id())).isEqualTo(1);
    }

    @Test void visionHealthPermissionsAndAdminDetailAudit() {
        long owner=user(),child=child(owner);login(owner);var row=vision.create(child,visionRequest());
        for(String role:List.of("CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","UNRELATED")) {
            long actor=user();if(!role.equals("UNRELATED"))member(child,actor,role);login(actor);
            if(Set.of("CHILD_ADMIN","GUARDIAN").contains(role)) {
                assertThat(vision.get(row.exam().id()).exam().childId()).isEqualTo(child);
                assertThatCode(()->vision.update(row.exam().id(),visionRequest())).doesNotThrowAnyException();
            } else {
                assertThatThrownBy(()->vision.get(row.exam().id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->vision.create(child,visionRequest())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
            }
            assertThatThrownBy(()->vision.adminDetail(row.exam().id())).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        }
        login(user(),"CHILD_READ");vision.adminDetail(row.exam().id());
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND resource_type='CHILD_VISION_EXAM' AND action='ADMIN_READ'",Integer.class,child)).isEqualTo(1);
    }
    static final AtomicLong IDS = new AtomicLong(System.currentTimeMillis()*100);
    long user() {
        long id=IDS.incrementAndGet();
        db.update("INSERT INTO sys_user(id,username,password_hash,nickname) VALUES(?,?,'test','疫苗测试')",id,"vaccine-"+id);
        return id;
    }
    void member(long child,long user,String role) {
        db.update("INSERT INTO child_member(id,child_id,user_id,relation_type,member_role,joined_at) VALUES(?,?,?,'OTHER',?,NOW())",IDS.incrementAndGet(),child,user,role);
    }
    long child(long owner) {
        long id=IDS.incrementAndGet();
        db.update("INSERT INTO child(id,name,gender,birthday,timezone) VALUES(?,'疫苗测试','MALE','2020-01-01','Asia/Shanghai')",id);
        member(id,owner,"CHILD_OWNER"); return id;
    }
    void login(long id, String... authorities) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new CurrentUser(id,"test",Set.of()),null,Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList()));
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    Definition definition() {
        return service.createDefinition(new DefinitionRequest("SYNTHETIC_"+IDS.incrementAndGet(),"仅测试非医学疫苗",null,null,VaccineType.OTHER,null,null));
    }
    ImportRequest reference(long vaccine, String version) {
        return new ImportRequest("SYNTHETIC_"+vaccine,"仅测试非医学计划","TEST","TEST",version,
                "Synthetic fixture, not clinical guidance","https://example.invalid/test",LocalDate.of(2020,1,1),null,true,
                List.of(new EntryRequest(vaccine,1,0,3000,null,false,null,0),new EntryRequest(vaccine,2,4000,5000,null,false,null,1)));
    }
    VaccinationRequest request(long vaccine, Long entry, String institution) {
        return new VaccinationRequest(vaccine,entry,1,LocalDate.now().minusDays(1),institution,null,null,null,null,null,null,null,RecordSource.PARENT_REPORTED,null);
    }
    @Test void actualRecordUpdatesScheduleAndSingleTimelineAndDeletionRestoresDue() {
        long owner=user(),child=child(owner); login(owner,"VACCINATION_STANDARD_MANAGE");
        var v=definition(); var standard=service.importStandard(reference(v.id(),"v1"));
        service.saveSetting(child,new SettingRequest(standard.id(),true,7));
        assertThat(service.schedule(child).items().getFirst().status()).isEqualTo(Status.DUE);
        var entry=service.entries(child,standard.id()).getFirst();
        var record=service.create(child,request(v.id(),entry.id(),"机构"));
        service.update(record.id(),request(v.id(),entry.id(),null));
        assertThat(service.get(record.id()).institutionName()).isNull();
        assertThat(service.schedule(child).items().getFirst().status()).isEqualTo(Status.COMPLETED);
        assertThat(service.schedule(child).items().get(1).status()).isEqualTo(Status.UPCOMING);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='VACCINATION' AND deleted=0",Integer.class,child)).isEqualTo(1);
        service.delete(record.id());
        assertThat(service.schedule(child).items().getFirst().status()).isEqualTo(Status.DUE);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM child_timeline_event WHERE child_id=? AND source_type='VACCINATION' AND deleted=0",Integer.class,child)).isZero();
    }
    @Test void familyRolesCannotBypassResourceOrPlatformPermissions() {
        long owner=user(),child=child(owner);login(owner,"VACCINATION_STANDARD_MANAGE");
        var v=definition();var row=service.create(child,request(v.id(),null,null));
        for(String role:List.of("CHILD_ADMIN","GUARDIAN","VIEWER","PICKUP_ONLY","UNRELATED")) {
            long actor=user();if(!role.equals("UNRELATED"))member(child,actor,role);login(actor);
            if(Set.of("CHILD_ADMIN","GUARDIAN").contains(role)) {
                assertThat(service.get(row.id()).childId()).isEqualTo(child);
                assertThatCode(()->service.update(row.id(),request(v.id(),null,null))).doesNotThrowAnyException();
            } else {
                assertThatThrownBy(()->service.get(row.id())).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->service.update(row.id(),request(v.id(),null,null))).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
                assertThatThrownBy(()->service.schedule(child)).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
            }
            assertThatThrownBy(()->service.importStandard(reference(v.id(),role))).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        }
        login(user(),"CHILD_READ");service.adminRecords(child,1,20);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM sys_audit_log WHERE child_id=? AND action='ADMIN_READ'",Integer.class,child)).isPositive();
        assertThatThrownBy(()->service.create(child,request(v.id(),null,null))).isInstanceOf(com.familygrowth.common.exception.ForbiddenException.class);
    }
    @Test void publishedVersionsAreDistinctAndImportFailureRollsBack() {
        long owner=user(),child=child(owner);login(owner,"VACCINATION_STANDARD_MANAGE");var v=definition();
        var first=service.importStandard(reference(v.id(),"v1"));
        var second=service.importStandard(reference(v.id(),"v2"));
        assertThat(first.id()).isNotEqualTo(second.id());
        assertThatThrownBy(()->service.importStandard(reference(v.id(),"v1"))).isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM vaccination_schedule_standard WHERE standard_code=?",Integer.class,first.standardCode())).isEqualTo(2);
        var entry=service.entries(child,first.id()).getFirst();service.create(child,request(v.id(),entry.id(),null));
        service.saveSetting(child,new SettingRequest(second.id(),false,7));
        assertThat(service.schedule(child).standard().version()).isEqualTo("v2");
        assertThat(service.schedule(child).items().getFirst().status()).isEqualTo(Status.DUE);
    }
}
