package com.familygrowth.preventive.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.*;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.daily.service.ChildTimeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.LocalDate;
import java.util.*;

/** Uses existing Daily tasks and Alert delivery; invoked by the existing DailyReminderScheduler. */
@Service @RequiredArgsConstructor @Slf4j
public class PreventiveReminderService {
 private final JdbcTemplate db;
 private final VaccineService vaccines;
 private final ChildTimeService time;
 private final AlertService alerts;
 private final PlatformTransactionManager transactions;
 public void scan() {
  long cursor=0;
  while(true) {
   var ids=db.queryForList("SELECT id FROM child WHERE deleted=0 AND id>? AND (EXISTS(SELECT 1 FROM child_vaccination_setting s WHERE s.child_id=child.id) OR EXISTS(SELECT 1 FROM child_vision_exam v WHERE v.child_id=child.id AND v.next_followup_date IS NOT NULL) OR EXISTS(SELECT 1 FROM child_dental_visit d WHERE d.child_id=child.id AND d.next_followup_date IS NOT NULL) OR EXISTS(SELECT 1 FROM child_physical_exam p WHERE p.child_id=child.id AND p.next_exam_date IS NOT NULL)) ORDER BY id LIMIT 200",Long.class,cursor);
   if(ids.isEmpty())return;
   for(long childId:ids)try{refresh(childId);}catch(Exception e){log.error("Preventive reminder failed childId={}",childId,e);}
   cursor=ids.getLast();
  }
 }
 public void refresh(long childId) {
  var tx=new TransactionTemplate(transactions);tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);
  List<AlertEvent> candidates=tx.execute(status->project(childId));
  // Delivery is after the task transaction commits. Unique alert keys make scheduler reruns safe.
  if(candidates!=null)for(var event:candidates)alerts.createAndNotify(event);
 }
 private List<AlertEvent> project(long childId) {
  if(db.queryForList("SELECT id FROM child WHERE id=? AND deleted=0 FOR UPDATE",Long.class,childId).isEmpty())return List.of();
  var today=time.today(childId);Set<String> active=new HashSet<>();List<AlertEvent> result=new ArrayList<>();
  var schedule=vaccines.scheduleForReminder(childId);
  if(schedule!=null)for(var item:schedule.items()) {
   if(item.status()==VaccinationScheduleService.Status.COMPLETED) {
    db.update("UPDATE child_daily_task SET task_status='COMPLETED',completion_mode='AUTO',completed_at=?,updated_at=UTC_TIMESTAMP(3) WHERE child_id=? AND source_type='PREVENTIVE' AND source_id=? AND task_status IN ('PENDING','IN_PROGRESS') AND deleted=0",time.now(childId),childId,item.entryId());
    continue;
   }
   if(item.reminderEligible())add(childId,item.entryId(),item.dueFrom(),today,
    item.status()==VaccinationScheduleService.Status.OVERDUE?AlertType.VACCINATION_OVERDUE:AlertType.VACCINATION_DUE,
    "接种计划提醒","所选计划有待核实事项，请打开儿童保健查看来源及版本，并向接种机构确认。",active,result);
  }
  followups(childId,today,"child_vision_exam","next_followup_date",AlertType.VISION_RECHECK_DUE,"视力复查提醒",active,result);
  followups(childId,today,"child_dental_visit","next_followup_date",AlertType.DENTAL_FOLLOWUP_DUE,"口腔复查提醒",active,result);
  followups(childId,today,"child_physical_exam","next_exam_date",AlertType.PHYSICAL_EXAM_DUE,"体检日期提醒",active,result);
  var existing=db.queryForList("SELECT dedup_key FROM child_daily_task WHERE child_id=? AND source_type='PREVENTIVE' AND task_status IN ('PENDING','IN_PROGRESS') AND deleted=0",String.class,childId);
  for(String key:existing)if(!active.contains(key))db.update("UPDATE child_daily_task SET task_status='CANCELLED',updated_at=UTC_TIMESTAMP(3) WHERE child_id=? AND dedup_key=? AND task_status IN ('PENDING','IN_PROGRESS')",childId,key);
  var alertKeys=db.queryForList("SELECT dedup_key FROM alert_event WHERE child_id=? AND source_type='PREVENTIVE' AND event_status IN ('PENDING','TRIGGERED') AND deleted=0",String.class,childId);
  for(String key:alertKeys)if(!active.contains(key))db.update("UPDATE alert_event SET event_status='CANCELLED',updated_at=UTC_TIMESTAMP(3) WHERE child_id=? AND dedup_key=? AND event_status IN ('PENDING','TRIGGERED')",childId,key);
  return result;
 }
 private void followups(long childId,LocalDate today,String table,String column,AlertType type,String title,Set<String> active,List<AlertEvent> result) {
  // table/column are private constant call-site identifiers, never request input.
  db.query("SELECT id,"+column+" FROM "+table+" WHERE child_id=? AND deleted=0 AND "+column+"<=?",rs->{
   add(childId,rs.getLong(1),rs.getDate(2).toLocalDate(),today,type,title,"已到记录中明确填写的复查日期，请结合医生建议安排。完成任务不会自动生成检查或诊断。",active,result);
  },childId,today);
 }
 private void add(long childId,long sourceId,LocalDate due,LocalDate today,AlertType type,String title,String content,Set<String> active,List<AlertEvent> result) {
  // Vaccine status can change from DUE to OVERDUE without creating a second task.
  String kind=type==AlertType.VACCINATION_OVERDUE?AlertType.VACCINATION_DUE.name():type.name();
  String key="preventive:"+kind+":"+childId+":"+sourceId+":"+due;active.add(key);
  if(kind.equals(AlertType.VACCINATION_DUE.name())) {
   // If the actual vaccination was deleted or changed, undo only our own automatic completion.
   db.update("UPDATE child_daily_task SET task_status='PENDING',completed_at=NULL,completed_by=NULL,completion_mode=NULL,updated_at=UTC_TIMESTAMP(3) WHERE dedup_key=? AND task_status='COMPLETED' AND completion_mode='AUTO'",key);
  }
  db.update("INSERT INTO child_daily_task(id,child_id,task_date,task_type,title,description,task_status,source_type,source_id,dedup_key,status) VALUES(?,?,?,'CUSTOM',?,?,'PENDING','PREVENTIVE',?,?,'ACTIVE') ON DUPLICATE KEY UPDATE task_date=IF(task_status IN ('PENDING','IN_PROGRESS'),VALUES(task_date),task_date),task_status=IF(task_status='CANCELLED','PENDING',task_status),updated_at=UTC_TIMESTAMP(3)",
   IdWorker.getId(),childId,today,title,"指定日期："+due+"。"+content,sourceId,key);
  String taskStatus=db.queryForObject("SELECT task_status FROM child_daily_task WHERE dedup_key=?",String.class,key);
  if(!Set.of("PENDING","IN_PROGRESS").contains(taskStatus))return;
  db.update("UPDATE alert_event SET alert_type=?,updated_at=UTC_TIMESTAMP(3) WHERE dedup_key=? AND source_type='PREVENTIVE' AND event_status='TRIGGERED'",type.name(),key);
  var event=new AlertEvent();event.setChildId(childId);event.setSourceType(SourceType.PREVENTIVE);event.setSourceId(sourceId);
  event.setAlertType(type);event.setAlertLevel(AlertLevel.NOTICE);event.setTitle(title);event.setContent(content);
  event.setScheduledAt(time.now(childId));event.setDedupKey(key);result.add(event);
 }
}
