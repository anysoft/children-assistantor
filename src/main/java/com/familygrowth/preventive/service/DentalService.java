package com.familygrowth.preventive.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.health.service.HealthTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.preventive.dto.DentalDtos.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.validation.annotation.Validated;
import java.time.LocalDate;
import java.util.List;

@Service @Validated @RequiredArgsConstructor
public class DentalService {
 private final JdbcTemplate db;
 private final ChildPermissionService permissions;
 private final ChildDailyRecordMapper locks;
 private final ChildTimeService childTime;
 private final HealthTimeService time;
 private final TimelineService timeline;
 private final AuditService audit;
 private void lock(long childId) {
  permissions.require(childId,ChildAction.MANAGE_DENTAL);
  if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);
  permissions.require(childId,ChildAction.MANAGE_DENTAL);
 }
 private void range(LocalDate from,LocalDate to) {
  if(from==null||to==null||from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>3660)
   throw new BusinessException("请提供不超过十年的日期范围");
 }
 public Chart chart(long childId) {
  permissions.require(childId,ChildAction.VIEW_DENTAL);
  var rows=db.query("SELECT * FROM child_tooth_event WHERE child_id=? AND deleted=0 ORDER BY event_date,id LIMIT 10001",new DataClassRowMapper<>(Event.class),childId);
  if(rows.size()>10000)throw new BusinessException("牙齿事件过多，请按日期查询");
  return new Chart(definitions(),rows);
 }
 private List<Tooth> definitions() { return db.query("SELECT * FROM tooth_definition ORDER BY tooth_code",new DataClassRowMapper<>(Tooth.class)); }
 @PreAuthorize("hasAuthority('CHILD_READ')")
 public List<Tooth> adminDefinitions() { return definitions(); }

 public Visit getVisit(long id) { var row=requiredVisit(id);permissions.require(row.childId(),ChildAction.VIEW_DENTAL);return row; }
 public List<Visit> listVisit(long childId,LocalDate from,LocalDate to) {
  permissions.require(childId,ChildAction.VIEW_DENTAL);return queryVisit(childId,from,to);
 }
 @PreAuthorize("hasAuthority('CHILD_READ')")
 public List<Visit> adminVisit(long childId,LocalDate from,LocalDate to) {
  var rows=queryVisit(childId,from,to);audit.record("ADMIN_READ","CHILD_DENTAL_VISIT",null,childId,"explicit child search");return rows;
 }
 private List<Visit> queryVisit(long childId,LocalDate from,LocalDate to) {
  range(from,to);
  var rows=db.query("SELECT * FROM child_dental_visit WHERE child_id=? AND deleted=0 AND visit_date BETWEEN ? AND ? ORDER BY visit_date,id LIMIT 1001",new DataClassRowMapper<>(Visit.class),childId,from,to);
  if(rows.size()>1000)throw new BusinessException("请缩小日期范围");return rows;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Visit createVisit(long childId,@Valid VisitRequest r) {
  lock(childId);String zone=childTime.zone(childId).getId();validateVisit(childId,zone,r);
  long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
  db.update("INSERT INTO child_dental_visit(id,child_id,visit_date,timezone,visit_type,institution_name,dentist_name,medical_visit_id,summary,recommendation,next_followup_date,record_source,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
   id,childId,r.visitDate(),zone,r.visitType().name(),r.institutionName(),r.dentistName(),r.medicalVisitId(),r.summary(),r.recommendation(),r.nextFollowupDate(),r.recordSource().name(),actor,actor);
  timeline.publishAt(childId,TimelineEventType.MEDICAL,"牙科就诊","已记录牙科就诊","DENTAL_VISIT",id,AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"dental-visit:"+id,SecurityUtils.currentUserIdOrNull(),r.visitDate().atStartOfDay());
  audit.record("CREATE_DENTAL_VISIT","CHILD_DENTAL_VISIT",id,childId,"recorded fact");return requiredVisit(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Visit updateVisit(long id,@Valid VisitRequest r) {
  var row=requiredVisit(id);lock(row.childId());row=requiredVisit(id);long childId=row.childId();validateVisit(childId,row.timezone(),r);
  db.update("UPDATE child_dental_visit SET visit_date=?,visit_type=?,institution_name=?,dentist_name=?,medical_visit_id=?,summary=?,recommendation=?,next_followup_date=?,record_source=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
   r.visitDate(),r.visitType().name(),r.institutionName(),r.dentistName(),r.medicalVisitId(),r.summary(),r.recommendation(),r.nextFollowupDate(),r.recordSource().name(),SecurityUtils.currentUser().id(),id,childId);
  timeline.publishAt(childId,TimelineEventType.MEDICAL,"牙科就诊","已记录牙科就诊","DENTAL_VISIT",id,AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"dental-visit:"+id,SecurityUtils.currentUserIdOrNull(),r.visitDate().atStartOfDay());
  audit.record("UPDATE_DENTAL_VISIT","CHILD_DENTAL_VISIT",id,childId,"recorded fact");return requiredVisit(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void deleteVisit(long id) {
  var row=requiredVisit(id);lock(row.childId());row=requiredVisit(id);
  db.update("UPDATE child_dental_visit SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",SecurityUtils.currentUser().id(),id,row.childId());
  timeline.removeSource(row.childId(),"DENTAL_VISIT",id);
  audit.record("DELETE_DENTAL_VISIT","CHILD_DENTAL_VISIT",id,row.childId(),"logical deletion");
 }
 private Visit requiredVisit(long id) {
  var rows=db.query("SELECT * FROM child_dental_visit WHERE id=? AND deleted=0",new DataClassRowMapper<>(Visit.class),id);
  if(rows.isEmpty())throw new ResourceNotFoundException("Dental Visit",id);return rows.getFirst();
 }
 private void validateVisit(long childId,String zone,VisitRequest r) {
  time.date(childId,r.visitDate(),zone);
  if(r.nextFollowupDate()!=null&&r.nextFollowupDate().isBefore(r.visitDate()))throw new BusinessException("复查不能早于就诊");
  if(r.medicalVisitId()!=null&&db.queryForObject("SELECT COUNT(*) FROM child_medical_visit WHERE id=? AND child_id=? AND deleted=0",Integer.class,r.medicalVisitId(),childId)!=1)throw new ForbiddenException("就医记录必须属于同一儿童");
 }

 public Event getEvent(long id) { var row=requiredEvent(id);permissions.require(row.childId(),ChildAction.VIEW_DENTAL);return row; }
 public List<Event> listEvent(long childId,LocalDate from,LocalDate to) {
  permissions.require(childId,ChildAction.VIEW_DENTAL);return queryEvent(childId,from,to);
 }
 @PreAuthorize("hasAuthority('CHILD_READ')")
 public List<Event> adminEvent(long childId,LocalDate from,LocalDate to) {
  var rows=queryEvent(childId,from,to);audit.record("ADMIN_READ","CHILD_TOOTH_EVENT",null,childId,"explicit child search");return rows;
 }
 private List<Event> queryEvent(long childId,LocalDate from,LocalDate to) {
  range(from,to);
  var rows=db.query("SELECT * FROM child_tooth_event WHERE child_id=? AND deleted=0 AND event_date BETWEEN ? AND ? ORDER BY event_date,id LIMIT 1001",new DataClassRowMapper<>(Event.class),childId,from,to);
  if(rows.size()>1000)throw new BusinessException("请缩小日期范围");return rows;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Event createEvent(long childId,@Valid EventRequest r) {
  lock(childId);String zone=childTime.zone(childId).getId();validateEvent(childId,zone,r);
  long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
  db.update("INSERT INTO child_tooth_event(id,child_id,event_date,timezone,tooth_code,event_type,dental_visit_id,detail,record_source,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
   id,childId,r.eventDate(),zone,r.toothCode(),r.eventType().name(),r.dentalVisitId(),r.detail(),r.recordSource().name(),actor,actor);
  
  audit.record("CREATE_DENTAL_EVENT","CHILD_TOOTH_EVENT",id,childId,"recorded fact");return requiredEvent(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Event updateEvent(long id,@Valid EventRequest r) {
  var row=requiredEvent(id);lock(row.childId());row=requiredEvent(id);long childId=row.childId();validateEvent(childId,row.timezone(),r);
  db.update("UPDATE child_tooth_event SET event_date=?,tooth_code=?,event_type=?,dental_visit_id=?,detail=?,record_source=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
   r.eventDate(),r.toothCode(),r.eventType().name(),r.dentalVisitId(),r.detail(),r.recordSource().name(),SecurityUtils.currentUser().id(),id,childId);
  
  audit.record("UPDATE_DENTAL_EVENT","CHILD_TOOTH_EVENT",id,childId,"recorded fact");return requiredEvent(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void deleteEvent(long id) {
  var row=requiredEvent(id);lock(row.childId());row=requiredEvent(id);
  db.update("UPDATE child_tooth_event SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",SecurityUtils.currentUser().id(),id,row.childId());
  
  audit.record("DELETE_DENTAL_EVENT","CHILD_TOOTH_EVENT",id,row.childId(),"logical deletion");
 }
 private Event requiredEvent(long id) {
  var rows=db.query("SELECT * FROM child_tooth_event WHERE id=? AND deleted=0",new DataClassRowMapper<>(Event.class),id);
  if(rows.isEmpty())throw new ResourceNotFoundException("Dental Event",id);return rows.getFirst();
 }
 private void validateEvent(long childId,String zone,EventRequest r) {
  time.date(childId,r.eventDate(),zone);
  if(db.queryForObject("SELECT COUNT(*) FROM tooth_definition WHERE tooth_code=?",Integer.class,r.toothCode())!=1)throw new BusinessException("无效的 FDI 牙位");
  if(r.dentalVisitId()!=null&&db.queryForObject("SELECT COUNT(*) FROM child_dental_visit WHERE id=? AND child_id=? AND deleted=0",Integer.class,r.dentalVisitId(),childId)!=1)throw new ForbiddenException("牙科就诊必须属于同一儿童");
 }
}

