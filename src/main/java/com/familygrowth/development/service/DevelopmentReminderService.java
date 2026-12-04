package com.familygrowth.development.service;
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
import static com.familygrowth.development.service.DevelopmentResource.*;

@Service @RequiredArgsConstructor @Slf4j
public class DevelopmentReminderService {
 private final JdbcTemplate db;private final ChildTimeService time;private final DevelopmentRecordService records;
 private final DevelopmentReferenceService references;private final DevelopmentSummaryService summaries;
 private final DevelopmentRuleEngine engine;private final AlertService alerts;private final PlatformTransactionManager transactions;
 public void scan(){long cursor=0;while(true){var children=db.queryForList("SELECT c.id FROM child c JOIN child_development_setting s ON s.child_id=c.id WHERE c.deleted=0 AND c.id>? ORDER BY c.id LIMIT 200",Long.class,cursor);if(children.isEmpty())return;for(long child:children)try{refresh(child);}catch(Exception e){log.error("Development reminder failed childId={}",child,e);}cursor=children.getLast();}}
 public void refresh(long child){var tx=new TransactionTemplate(transactions);tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);var candidates=tx.execute(status->project(child));if(candidates!=null)for(var event:candidates)alerts.createAndNotify(event);}
 private List<AlertEvent> project(long child){
  if(db.queryForList("SELECT id FROM child WHERE id=? AND deleted=0 FOR UPDATE",Long.class,child).isEmpty())return List.of();
  var today=time.today(child);var from=today.minusDays(29);var setting=references.settingInternal(child);boolean enabled=setting!=null&&Boolean.TRUE.equals(setting.get("remindersEnabled"));
  var candidates=engine.evaluate(new DevelopmentRuleEngine.Input(today,enabled,setting==null?3:((Number)setting.get("minimumObservationDays")).intValue(),setting==null?5:((Number)setting.get("repeatedPatternCount")).intValue(),enabled?summaries.milestonesInternal(child,today,null,null):List.of(),enabled?records.query(BEHAVIOR,child,from,today,null):List.of(),enabled?records.query(EMOTION,child,from,today,null):List.of(),enabled?records.query(LEARNING,child,from,today,null):List.of(),enabled?records.query(SCHOOL_ADAPTATION,child,from,today,null):List.of(),enabled?records.rows("SELECT id,next_followup_date FROM child_development_assessment WHERE child_id=? AND deleted=0 AND next_followup_date<=?",child,today):List.of()));
  Set<String> active=new HashSet<>();List<AlertEvent> result=new ArrayList<>();
  for(var candidate:candidates){String key="development:"+child+":"+candidate.key();active.add(key);
   if(candidate.type().equals("ASSESSMENT_FOLLOWUP_DUE")){db.update("INSERT INTO child_daily_task(id,child_id,task_date,task_type,title,description,task_status,source_type,source_id,dedup_key,status) VALUES(?,?,?,'CUSTOM',?,?,'PENDING','DEVELOPMENT',?,?,'ACTIVE') ON DUPLICATE KEY UPDATE task_status=IF(task_status='CANCELLED','PENDING',task_status),updated_at=UTC_TIMESTAMP(3)",IdWorker.getId(),child,candidate.dueDate(),candidate.title(),candidate.explanation(),candidate.sourceId(),key);String status=db.queryForObject("SELECT task_status FROM child_daily_task WHERE dedup_key=?",String.class,key);if(!Set.of("PENDING","IN_PROGRESS").contains(status)){active.remove(key);continue;}}
   var event=new AlertEvent();event.setChildId(child);event.setSourceType(SourceType.DEVELOPMENT);event.setSourceId(candidate.sourceId());event.setAlertType(AlertType.valueOf(candidate.type()));event.setAlertLevel(AlertLevel.INFO);event.setTitle(candidate.title());event.setContent(candidate.explanation());event.setDedupKey(key);event.setScheduledAt(time.now(child));result.add(event);
  }
  for(String key:db.queryForList("SELECT dedup_key FROM alert_event WHERE child_id=? AND source_type='DEVELOPMENT' AND event_status='TRIGGERED' AND deleted=0",String.class,child))if(!active.contains(key))db.update("UPDATE alert_event SET event_status='CANCELLED',updated_at=UTC_TIMESTAMP(3) WHERE child_id=? AND dedup_key=? AND event_status='TRIGGERED'",child,key);
  for(String key:db.queryForList("SELECT dedup_key FROM child_daily_task WHERE child_id=? AND source_type='DEVELOPMENT' AND dedup_key LIKE 'development:%' AND task_status IN ('PENDING','IN_PROGRESS') AND deleted=0",String.class,child))if(!active.contains(key))db.update("UPDATE child_daily_task SET task_status='CANCELLED',updated_at=UTC_TIMESTAMP(3) WHERE child_id=? AND dedup_key=? AND task_status IN ('PENDING','IN_PROGRESS')",child,key);
  return result;
 }
}
