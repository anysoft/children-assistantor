package com.familygrowth.development.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.health.service.HealthTimeService;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;
import static com.familygrowth.development.service.DevelopmentResource.*;

/** Shared plumbing over separate typed tables/DTOs; no arbitrary fields or JSON persistence. */
@Service @RequiredArgsConstructor
public class DevelopmentRecordService {
 private final JdbcTemplate db;
 private final ChildPermissionService permissions;
 private final ChildTimeService childTime;
 private final HealthTimeService time;
 private final DevelopmentAgeService ages;
 private final TimelineService timeline;
 private final AuditService audit;
 private final Validator validator;

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Map<String,Object> practiceTask(long childId,com.familygrowth.development.dto.DevelopmentReferenceDtos.PracticeTaskRequest request){
  lock(LEARNING,childId);permissions.require(childId,com.familygrowth.member.enums.ChildAction.MANAGE_DAILY);
  if(!validator.validate(request).isEmpty())throw new BusinessException("请填写任务名称、日期和请求标识");
  if(request.taskDate().isBefore(childTime.today(childId))||request.taskDate().isAfter(childTime.today(childId).plusYears(1)))throw new BusinessException("任务日期须在今天至未来一年内");
  String key="development-manual:"+childId+":"+request.requestId();
  db.update("INSERT INTO child_daily_task(id,child_id,task_date,task_type,title,description,task_status,source_type,dedup_key,status) VALUES(?,?,?,'CUSTOM',?,?,'PENDING','DEVELOPMENT',?,'ACTIVE') ON DUPLICATE KEY UPDATE id=id",IdWorker.getId(),childId,request.taskDate(),request.title(),request.description(),key);
  var row=rows("SELECT * FROM child_daily_task WHERE child_id=? AND dedup_key=?",childId,key).getFirst();audit.record("CONFIGURE_DEVELOPMENT_TASK","DAILY_TASK",number(row,"id"),childId,"explicit family choice; never diagnosis-generated");return row;
 }

 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Map<String,Object> create(DevelopmentResource resource,long childId,Object request) {
  lock(resource,childId);var values=values(resource,request);prepare(resource,childId,values,null,Map.of());
  long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
  values.put("id",id);values.put("childId",childId);values.put("createdBy",actor);values.put("updatedBy",actor);
  db.update("INSERT INTO "+resource.table+" ("+String.join(",",values.keySet().stream().map(DevelopmentResource::column).toList())+") VALUES ("+String.join(",",Collections.nCopies(values.size(),"?"))+")",values.values().toArray());
  var row=required(resource,id);publish(resource,row);audit.record("CREATE_DEVELOPMENT","DEVELOPMENT_"+resource.name(),id,childId,"source="+values.get("sourceType"));
  return detail(resource,row);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Map<String,Object> update(DevelopmentResource resource,long id,Object request) {
  var before=required(resource,id);long childId=number(before,"childId");lock(resource,childId);
  if(resource==MILESTONE)throw new BusinessException("里程碑采用追加观察，不覆盖历史；误录可删除后重新记录");
  before=required(resource,id);var values=values(resource,request);prepare(resource,childId,values,(String)before.get("timezone"),before);
  values.put("updatedBy",SecurityUtils.currentUser().id());var args=new ArrayList<>(values.values());args.add(id);args.add(childId);
  db.update("UPDATE "+resource.table+" SET "+String.join(",",values.keySet().stream().map(k->column(k)+"=?").toList())+",updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",args.toArray());
  var row=required(resource,id);publish(resource,row);audit.record("UPDATE_DEVELOPMENT","DEVELOPMENT_"+resource.name(),id,childId,"updated typed record");return detail(resource,row);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void delete(DevelopmentResource resource,long id) {
  var row=required(resource,id);long childId=number(row,"childId");lock(resource,childId);required(resource,id);
  db.update("UPDATE "+resource.table+" SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=?",SecurityUtils.currentUser().id(),id,childId);
  timeline.removeSource(childId,"DEVELOPMENT_"+resource.name(),id);
  audit.record("DELETE_DEVELOPMENT","DEVELOPMENT_"+resource.name(),id,childId,"logical delete; references retained");
 }
 public Map<String,Object> get(DevelopmentResource resource,long id){var row=required(resource,id);permissions.require(number(row,"childId"),resource.read);if(resource==ASSESSMENT)audit.record("READ_ASSESSMENT","DEVELOPMENT_ASSESSMENT",id,number(row,"childId"),"report detail");return detail(resource,row);}
 public List<Map<String,Object>> list(DevelopmentResource resource,long childId,LocalDate from,LocalDate to,String source){permissions.require(childId,resource.read);return query(resource,childId,from,to,source);}
 @PreAuthorize("hasAuthority('CHILD_READ')")
 public List<Map<String,Object>> adminList(DevelopmentResource resource,long childId,LocalDate from,LocalDate to,String source){audit.record("ADMIN_READ","DEVELOPMENT_"+resource.name(),null,childId,"explicit child query");return query(resource,childId,from,to,source);}
 @PreAuthorize("hasAuthority('CHILD_READ')")
 public Map<String,Object> adminDetail(DevelopmentResource resource,long id){var row=required(resource,id);audit.record("ADMIN_READ","DEVELOPMENT_"+resource.name(),id,number(row,"childId"),"report detail");return detail(resource,row);}
 List<Map<String,Object>> query(DevelopmentResource resource,long childId,LocalDate from,LocalDate to,String source) {
  if(from==null||to==null||from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>3660)throw new BusinessException("查询日期范围必须有效且不超过十年");
  boolean hasSource=Arrays.stream(resource.requestType.getRecordComponents()).anyMatch(c->c.getName().equals("sourceType"));
  if(source!=null&&!source.isBlank()){try{com.familygrowth.development.dto.DevelopmentDtos.Source.valueOf(source);}catch(IllegalArgumentException e){throw new BusinessException("观察来源无效");}}
  var args=new ArrayList<Object>(List.of(childId,from,to));String filter="";
  if(hasSource&&source!=null&&!source.isBlank()){filter=" AND source_type=?";args.add(source);}
  var result=rows("SELECT * FROM "+resource.table+" WHERE child_id=? AND deleted=0 AND record_date_local BETWEEN ? AND ?"+filter+" ORDER BY record_date_local,id LIMIT 1001",args.toArray());
  if(result.size()>1000)throw new BusinessException("记录超过 1000 条，请缩小查询范围");return result;
 }
 private LinkedHashMap<String,Object> values(DevelopmentResource resource,Object request){
  if(request==null||request.getClass()!=resource.requestType)throw new BusinessException("记录类型不匹配");
  if(!validator.validate(request).isEmpty())throw new BusinessException("记录字段或数值范围无效");
  var values=new LinkedHashMap<String,Object>();
  try{for(var component:resource.requestType.getRecordComponents()){Object value=component.getAccessor().invoke(request);values.put(component.getName(),value instanceof Enum<?> e?e.name():value);}}
  catch(ReflectiveOperationException e){throw new IllegalStateException("Invalid typed request",e);}return values;
 }
 private void prepare(DevelopmentResource resource,long childId,Map<String,Object> values,String savedZone,Map<String,Object> previous){
  if(resource==MILESTONE&&values.get("publishToTimeline")==null){var defaults=db.queryForList("SELECT milestone_timeline_default FROM child_development_setting WHERE child_id=?",Boolean.class,childId);values.put("publishToTimeline",!defaults.isEmpty()&&Boolean.TRUE.equals(defaults.getFirst()));}
  String zone=savedZone==null?childTime.zone(childId).getId():savedZone;
  LocalDate date;
  if(resource.timestamp){var point=time.point(childId,(LocalDateTime)values.get(resource.dateField),zone);date=point.date();values.put("observedAtUtc",point.utc());}
  else date=time.date(childId,(LocalDate)values.get(resource.dateField),zone);
  if(resource==INTEREST&&values.get("startedDate")==null&&previous.get("recordDateLocal") instanceof LocalDate original)date=original;
  values.put("recordDateLocal",date);values.put("timezone",zone);
  // Retain an existing deleted course reference, but never accept a new deleted/cross-child link.
  if(values.get("courseId")==null||!Objects.equals(values.get("courseId"),previous.get("courseId")))link(values,"courseId","course",childId);
  link(values,"schoolProfileId","child_school_profile",childId);
  link(values,"medicalVisitId","child_medical_visit",childId);link(values,"physicalExamId","child_physical_exam",childId);
  definition(values,"milestoneId","development_milestone_definition");definition(values,"subjectId","subject_definition");
  if(values.get("endDate") instanceof LocalDate end&&end.isBefore(date))throw new BusinessException("结束日期不能早于开始日期");
  if(values.get("nextFollowupDate") instanceof LocalDate next&&next.isBefore(date))throw new BusinessException("复查日期不能早于评估日期");
  if(resource==SUBJECT_PROGRESS&&values.get("scoreValue")!=null&&(values.get("scoreScale")==null||values.get("scoreScale").toString().isBlank()))throw new BusinessException("数值成绩必须保留原评分体系");
  if(resource==ASSESSMENT){boolean code=present(values.get("standardCode")),version=present(values.get("standardVersion"));if(code!=version)throw new BusinessException("评估标准与版本必须同时保留");if(present(values.get("sourceUrl")))DevelopmentReferenceService.validateUrl(values.get("sourceUrl").toString());}
 }
 private boolean present(Object value){return value!=null&&!value.toString().isBlank();}
 private void definition(Map<String,Object> values,String key,String table){if(values.get(key)!=null&&db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE id=? AND status='ACTIVE'",Integer.class,values.get(key))!=1)throw new BusinessException("定义不存在或未启用："+key);}
 private void link(Map<String,Object> values,String key,String table,long childId){
  if(values.get(key)!=null&&db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE id=? AND child_id=? AND deleted=0",Integer.class,values.get(key),childId)!=1)throw new ForbiddenException("关联记录必须属于同一儿童且未删除");
 }
 private void lock(DevelopmentResource resource,long childId){permissions.require(childId,resource.write);if(db.queryForList("SELECT id FROM child WHERE id=? AND deleted=0 FOR UPDATE",Long.class,childId).isEmpty())throw new ResourceNotFoundException("儿童",childId);permissions.require(childId,resource.write);}
 private Map<String,Object> required(DevelopmentResource resource,long id){var result=rows("SELECT * FROM "+resource.table+" WHERE id=? AND deleted=0",id);if(result.isEmpty())throw new ResourceNotFoundException("发展记录",id);return result.getFirst();}
 private Map<String,Object> detail(DevelopmentResource resource,Map<String,Object> row){
  long childId=number(row,"childId");var birthday=db.queryForObject("SELECT birthday FROM child WHERE id=?",LocalDate.class,childId);row.put("ageAtRecord",ages.at(birthday,(LocalDate)row.get("recordDateLocal")));
  if(resource==ASSESSMENT)row.put("domainScores",rows("SELECT s.*,d.name_cn AS domain_name FROM child_assessment_domain_score s JOIN development_domain_definition d ON d.id=s.domain_id WHERE assessment_id=? ORDER BY d.sort_order",row.get("id")));
  if(row.get("courseId")!=null){var courses=rows("SELECT id,course_name,deleted FROM course WHERE id=? AND child_id=?",row.get("courseId"),childId);row.put("course",courses.isEmpty()?null:courses.getFirst());}
  return row;
 }
 private void publish(DevelopmentResource resource,Map<String,Object> row){
  boolean allowed=Boolean.TRUE.equals(row.get("publishToTimeline"))||Objects.equals(row.get("publishToTimeline"),1);
  if(resource==MILESTONE)allowed&="ACHIEVED".equals(row.get("observationStatus"));
  long id=number(row,"id"),child=number(row,"childId");String source="DEVELOPMENT_"+resource.name();
  if(!allowed){timeline.removeSource(child,source,id);return;}
  String title=switch(resource){case MILESTONE->"记录了一项里程碑达成";case SCHOOL->"学校与年级记录";case INTEREST->"兴趣与优势记录";case ASSESSMENT->"专业评估档案";default->null;};
  if(title!=null)timeline.publishAt(child,TimelineEventType.CUSTOM,title,"用户记录；详情仅授权家庭成员可见。",source,id,null,TimelineVisibility.GUARDIAN_ONLY,"development:"+resource.name()+":"+id,SecurityUtils.currentUserIdOrNull(),((LocalDate)row.get("recordDateLocal")).atStartOfDay());
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Map<String,Object> saveScore(long assessmentId,com.familygrowth.development.dto.DevelopmentDtos.DomainScoreRequest request){
  var row=required(ASSESSMENT,assessmentId);long child=number(row,"childId");lock(ASSESSMENT,child);required(ASSESSMENT,assessmentId);
  if(!validator.validate(request).isEmpty())throw new BusinessException("评估结果字段无效");
  if(db.queryForObject("SELECT COUNT(*) FROM development_domain_definition WHERE id=? AND status='ACTIVE'",Integer.class,request.domainId())!=1)throw new BusinessException("发育领域不存在");
  db.update("INSERT INTO child_assessment_domain_score(id,assessment_id,domain_id,raw_score,standard_score,percentile,level_text,remark) VALUES(?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE raw_score=VALUES(raw_score),standard_score=VALUES(standard_score),percentile=VALUES(percentile),level_text=VALUES(level_text),remark=VALUES(remark)",IdWorker.getId(),assessmentId,request.domainId(),request.rawScore(),request.standardScore(),request.percentile(),request.levelText(),request.remark());
  audit.record("UPDATE_ASSESSMENT_SCORE","DEVELOPMENT_ASSESSMENT",assessmentId,child,"raw report values only");return detail(ASSESSMENT,row);
 }
 static long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
 List<Map<String,Object>> rows(String sql,Object... args){return db.queryForList(sql,args).stream().map(original->{Map<String,Object> row=new LinkedHashMap<>();original.forEach((key,value)->{StringBuilder name=new StringBuilder();boolean upper=false;for(char c:key.toLowerCase(Locale.ROOT).toCharArray()){if(c=='_'){upper=true;continue;}name.append(upper?Character.toUpperCase(c):c);upper=false;}row.put(name.toString(),value instanceof java.sql.Date d?d.toLocalDate():value instanceof java.sql.Timestamp t?t.toLocalDateTime():value);});return row;}).toList();}
}
