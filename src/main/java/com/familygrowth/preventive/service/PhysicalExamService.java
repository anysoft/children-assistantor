package com.familygrowth.preventive.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.health.service.HealthTimeService;
import com.familygrowth.growth.service.GrowthRecordService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.preventive.dto.PhysicalDtos.*;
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
public class PhysicalExamService {
 private final JdbcTemplate db;
 private final ChildPermissionService permissions;
 private final ChildDailyRecordMapper locks;
 private final ChildTimeService childTime;
 private final HealthTimeService time;
 private final GrowthRecordService growth;
 private final VisionService vision;
 private final TimelineService timeline;
 private final AuditService audit;

 public Detail get(long id) {
  var row=required(id);permissions.require(row.childId(),ChildAction.VIEW_PHYSICAL_EXAM);
  // Deleted professional records remain referenced historically, but are not exposed as active measurements.
  com.familygrowth.growth.entity.GrowthRecord g=null;
  com.familygrowth.preventive.dto.VisionDtos.Detail v=null;
  try{if(row.growthRecordId()!=null)g=growth.get(row.growthRecordId());}catch(ResourceNotFoundException ignored){/* Historical link, no active measurement. */}
  try{if(row.visionExamId()!=null)v=vision.get(row.visionExamId());}catch(ResourceNotFoundException ignored){/* Historical link, no active measurement. */}
  return new Detail(row,g,v,metrics(id));
 }
 public List<Exam> list(long childId,LocalDate from,LocalDate to) {
  permissions.require(childId,ChildAction.VIEW_PHYSICAL_EXAM);return query(childId,from,to);
 }
 @PreAuthorize("hasAuthority('CHILD_READ')")
 public List<Exam> adminList(long childId,LocalDate from,LocalDate to) {
  var result=query(childId,from,to);audit.record("ADMIN_READ","CHILD_PHYSICAL_EXAM",null,childId,"explicit child search");return result;
 }
 private List<Exam> query(long childId,LocalDate from,LocalDate to) {
  if(from==null||to==null||from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>3660)throw new BusinessException("请提供不超过十年的日期范围");
  var rows=db.query("SELECT * FROM child_physical_exam WHERE child_id=? AND deleted=0 AND exam_date BETWEEN ? AND ? ORDER BY exam_date,id LIMIT 1001",new DataClassRowMapper<>(Exam.class),childId,from,to);
  if(rows.size()>1000)throw new BusinessException("请缩小日期范围");return rows;
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail create(long childId,@Valid Request r) {
  lock(childId);String zone=childTime.zone(childId).getId();validate(childId,zone,r);
  Long growthId=r.growthRecordId(),visionId=r.visionExamId();
  if(r.growth()!=null)growthId=growth.create(childId,r.growth()).getId();
  if(r.vision()!=null)visionId=vision.create(childId,r.vision()).exam().id();
  long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
  db.update("INSERT INTO child_physical_exam(id,child_id,exam_date,timezone,exam_type,institution_name,doctor_name,medical_visit_id,overall_result,recommendation,next_exam_date,growth_record_id,vision_exam_id,record_source,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
   id,childId,r.examDate(),zone,r.examType().name(),r.institutionName(),r.doctorName(),r.medicalVisitId(),r.overallResult(),r.recommendation(),r.nextExamDate(),growthId,visionId,r.recordSource().name(),actor,actor);
  publish(id,childId,r.examDate());audit.record("CREATE_PHYSICAL_EXAM","CHILD_PHYSICAL_EXAM",id,childId,"recorded exam");return get(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Detail update(long id,@Valid Request r) {
  var row=required(id);lock(row.childId());row=required(id);
  if(r.growth()!=null||r.vision()!=null)throw new BusinessException("修改体检时请关联已有专业记录；测量修改请使用对应专业模块");
  validate(row.childId(),row.timezone(),r);
  db.update("UPDATE child_physical_exam SET exam_date=?,exam_type=?,institution_name=?,doctor_name=?,medical_visit_id=?,overall_result=?,recommendation=?,next_exam_date=?,growth_record_id=?,vision_exam_id=?,record_source=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
   r.examDate(),r.examType().name(),r.institutionName(),r.doctorName(),r.medicalVisitId(),r.overallResult(),r.recommendation(),r.nextExamDate(),r.growthRecordId(),r.visionExamId(),r.recordSource().name(),SecurityUtils.currentUser().id(),id,row.childId());
  publish(id,row.childId(),r.examDate());audit.record("UPDATE_PHYSICAL_EXAM","CHILD_PHYSICAL_EXAM",id,row.childId(),"recorded exam");return get(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void delete(long id) {
  var row=required(id);lock(row.childId());row=required(id);
  db.update("UPDATE child_physical_exam SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",SecurityUtils.currentUser().id(),id,row.childId());
  timeline.removeSource(row.childId(),"PHYSICAL_EXAM",id);
  audit.record("DELETE_PHYSICAL_EXAM","CHILD_PHYSICAL_EXAM",id,row.childId(),"logical deletion; linked professional records retained");
 }
 public List<Definition> definitions(long childId) {
  permissions.require(childId,ChildAction.VIEW_PHYSICAL_EXAM);return definitionList();
 }
 @PreAuthorize("hasAuthority('PHYSICAL_METRIC_MANAGE')")
 public List<Definition> adminDefinitions(){return definitionList();}
 private List<Definition> definitionList(){return db.query("SELECT * FROM physical_exam_metric_definition WHERE status='ACTIVE' ORDER BY sort_order,id",new DataClassRowMapper<>(Definition.class));}
 @PreAuthorize("hasAuthority('PHYSICAL_METRIC_MANAGE')") @Transactional
 public Definition createDefinition(@Valid DefinitionRequest r) {
  long id=IdWorker.getId();
  db.update("INSERT INTO physical_exam_metric_definition(id,metric_code,name_cn,name_en,category,value_type,default_unit,description,sort_order) VALUES(?,?,?,?,?,?,?,?,?)",id,r.metricCode(),r.nameCn(),r.nameEn(),r.category(),r.valueType().name(),r.defaultUnit(),r.description(),r.sortOrder());
  audit.record("CREATE_PHYSICAL_METRIC_DEFINITION","PHYSICAL_METRIC_DEFINITION",id,null,"definition only; no clinical threshold");return definition(id);
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public List<Metric> saveMetric(long id,@Valid MetricRequest r) {
  var row=required(id);lock(row.childId());row=required(id);var d=definition(r.metricDefinitionId());
  int count=(r.numericValue()!=null?1:0)+(r.textValue()!=null?1:0)+(r.booleanValue()!=null?1:0);
  if(count!=1||d.valueType().equals("NUMERIC")&&r.numericValue()==null||d.valueType().equals("TEXT")&&r.textValue()==null||d.valueType().equals("BOOLEAN")&&r.booleanValue()==null)
   throw new BusinessException("指标值必须唯一且匹配定义类型");
  db.update("INSERT INTO child_physical_exam_metric(id,physical_exam_id,metric_definition_id,numeric_value,text_value,boolean_value,unit,reference_range_text,result_flag,remark) VALUES(?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE numeric_value=?,text_value=?,boolean_value=?,unit=?,reference_range_text=?,result_flag=?,remark=?,updated_at=UTC_TIMESTAMP(3)",
   IdWorker.getId(),id,r.metricDefinitionId(),r.numericValue(),r.textValue(),r.booleanValue(),r.unit(),r.referenceRangeText(),r.resultFlag().name(),r.remark(),
   r.numericValue(),r.textValue(),r.booleanValue(),r.unit(),r.referenceRangeText(),r.resultFlag().name(),r.remark());
  audit.record("UPDATE_PHYSICAL_METRIC","CHILD_PHYSICAL_EXAM",id,row.childId(),"definition="+r.metricDefinitionId());return metrics(id);
 }
 private Definition definition(long id){var rows=db.query("SELECT * FROM physical_exam_metric_definition WHERE id=? AND status='ACTIVE'",new DataClassRowMapper<>(Definition.class),id);if(rows.isEmpty())throw new ResourceNotFoundException("体检指标定义",id);return rows.getFirst();}
 private List<Metric> metrics(long id){return db.query("SELECT * FROM child_physical_exam_metric WHERE physical_exam_id=? ORDER BY id",new DataClassRowMapper<>(Metric.class),id);}
 private void validate(long childId,String zone,Request r) {
  time.date(childId,r.examDate(),zone);
  if(r.nextExamDate()!=null&&r.nextExamDate().isBefore(r.examDate()))throw new BusinessException("下次体检不能早于本次");
  if(r.growth()!=null&&r.growthRecordId()!=null||r.vision()!=null&&r.visionExamId()!=null)throw new BusinessException("请选择创建或关联，不可同时提供");
  if(r.growth()!=null&&!r.growth().measurementDate().equals(r.examDate())||r.vision()!=null&&!r.vision().examDate().equals(r.examDate()))throw new BusinessException("新测量日期必须与体检日期一致");
  if(r.medicalVisitId()!=null&&db.queryForObject("SELECT COUNT(*) FROM child_medical_visit WHERE id=? AND child_id=? AND deleted=0",Integer.class,r.medicalVisitId(),childId)!=1)throw new ForbiddenException("就医关联必须属于同一儿童");
  if(r.growthRecordId()!=null) {var g=growth.get(r.growthRecordId());if(g.getChildId()!=childId)throw new ForbiddenException("生长测量必须属于同一儿童");}
  if(r.visionExamId()!=null) {var v=vision.get(r.visionExamId());if(v.exam().childId()!=childId)throw new ForbiddenException("视力检查必须属于同一儿童");}
 }
 private void lock(long childId){permissions.require(childId,ChildAction.MANAGE_PHYSICAL_EXAM);if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);permissions.require(childId,ChildAction.MANAGE_PHYSICAL_EXAM);}
 private Exam required(long id){var rows=db.query("SELECT * FROM child_physical_exam WHERE id=? AND deleted=0",new DataClassRowMapper<>(Exam.class),id);if(rows.isEmpty())throw new ResourceNotFoundException("体检",id);return rows.getFirst();}
 private void publish(long id,long childId,LocalDate date){timeline.publishAt(childId,TimelineEventType.MEDICAL,"儿童体检","已记录儿童体检","PHYSICAL_EXAM",id,AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"physical-exam:"+id,SecurityUtils.currentUserIdOrNull(),date.atStartOfDay());}
}
