package com.familygrowth.report.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;import com.familygrowth.common.exception.*;
import com.familygrowth.report.dto.ReportRequests.*;import com.familygrowth.report.domain.ReportTypes.*;
import com.familygrowth.report.config.ReportConfig;import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.system.security.SecurityUtils;import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.time.*;import java.time.temporal.ChronoUnit;import java.util.*;
import static com.familygrowth.report.service.ReportStore.*;
@Service @RequiredArgsConstructor public class ReportService {
 private final ReportStore store;private final ReportAccess access;private final ChildTimeService time;private final ReportConfig config;private final AuditService audit;
 public static Set<Section> defaults(Type type){return switch(type){
 case GROWTH->Set.of(Section.OVERVIEW,Section.GROWTH);case NUTRITION->Set.of(Section.OVERVIEW,Section.NUTRITION);case SLEEP->Set.of(Section.OVERVIEW,Section.SLEEP);case ACTIVITY->Set.of(Section.OVERVIEW,Section.ACTIVITY,Section.SCREEN);
 case PREVENTIVE_CARE->Set.of(Section.OVERVIEW,Section.PREVENTIVE);case DEVELOPMENT->Set.of(Section.OVERVIEW,Section.DEVELOPMENT,Section.BEHAVIOR,Section.LEARNING);
 case HEALTH_EPISODE,MEDICAL_VISIT->Set.of(Section.OVERVIEW,Section.HEALTH,Section.MEDICAL,Section.MEDICATION,Section.TIMELINE);
 case DAILY->Set.of(Section.OVERVIEW,Section.GROWTH,Section.NUTRITION,Section.SLEEP,Section.ACTIVITY,Section.HEALTH,Section.COURSE,Section.PICKUP,Section.TASKS,Section.ALERTS);
 default->Set.of(Section.OVERVIEW,Section.GROWTH,Section.NUTRITION,Section.SLEEP,Section.ACTIVITY,Section.HEALTH,Section.MEDICAL,Section.MEDICATION,Section.PREVENTIVE,Section.DEVELOPMENT,Section.BEHAVIOR,Section.LEARNING,Section.COURSE,Section.ALERTS,Section.TASKS,Section.TIMELINE);};}
 @Transactional public Map<String,Object> create(long child,Generate request){access.manage(child);return enqueue(child,request,Generation.MANUAL,null);}
 @Transactional public Map<String,Object> scheduled(long child,Generate request){access.manage(child);return enqueue(child,request,Generation.SCHEDULED,null);}
 private Map<String,Object> enqueue(long child,Generate r,Generation generation,Map<String,Object> previous){
  access.require(child);LocalDate start=r.periodStart(),end=r.periodEnd();var birth=store.db.queryForObject("SELECT birthday FROM child WHERE id=?",LocalDate.class,child);
  if(start==null||end==null||start.isAfter(end)||start.isBefore(birth)||end.isAfter(time.today(child))||ChronoUnit.DAYS.between(start,end)>=Math.min(366,config.getMaxRangeDays()))throw new BusinessException("报告日期须为出生后已发生的日期，最多366天");
  if(r.reportType()==Type.DAILY&&!start.equals(end))throw new BusinessException("日报只能包含一天");
  if(r.reportType()==Type.MEDICAL_VISIT){if(!access.section(child,Section.MEDICAL))throw new ForbiddenException("无就医报告权限");if(store.db.queryForObject("SELECT COUNT(*) FROM child_medical_visit WHERE id=? AND child_id=? AND deleted=0",Integer.class,r.sourceId(),child)!=1)throw new ResourceNotFoundException("就医记录",r.sourceId()==null?0:r.sourceId());}
  if(r.reportType()==Type.HEALTH_EPISODE&&store.db.queryForObject("SELECT COUNT(*) FROM child_health_episode WHERE id=? AND child_id=? AND deleted=0",Integer.class,r.sourceId(),child)!=1)throw new ResourceNotFoundException("健康事件",r.sourceId()==null?0:r.sourceId());
  var selected=new TreeSet<Section>(r.includeSections()==null||r.includeSections().isEmpty()?defaults(r.reportType()):r.includeSections());selected.removeIf(s->!access.section(child,s));selected.add(Section.OVERVIEW);
  String signature=selected.toString();String logical=previous==null?hash(child+":"+r.reportType()+":"+start+":"+end+":"+r.sourceId()+":"+signature):String.valueOf(previous.get("logicalReportKey"));
  store.db.queryForList("SELECT id FROM child WHERE id=? FOR UPDATE",Long.class,child);
  var latest=store.one("SELECT * FROM child_report WHERE logical_report_key=? ORDER BY revision_number DESC LIMIT 1",logical);if(previous==null&&latest!=null&&!Boolean.TRUE.equals(latest.get("deleted")))return metadata(latest);
  int revision=latest==null?1:((Number)latest.get("revisionNumber")).intValue()+1;
  var template=store.one("SELECT * FROM report_template WHERE report_type=? AND locale='zh-CN' AND enabled=TRUE ORDER BY version DESC,id DESC LIMIT 1",r.reportType().name());if(template==null)throw new BusinessException("没有启用的报告模板");
  var setting=store.one("SELECT * FROM child_report_setting WHERE child_id=?",child);String zone=setting==null||setting.get("timezoneOverride")==null?time.zone(child).getId():setting.get("timezoneOverride").toString();
  long report=IdWorker.getId(),user=SecurityUtils.currentUser().id();boolean notify=setting==null||Boolean.TRUE.equals(setting.get("notificationEnabled"));
  store.db.update("INSERT INTO child_report(id,child_id,report_type,title,period_start,period_end,timezone,generation_type,template_code,template_version,template_id,generated_by,logical_report_key,revision_number,previous_report_id,requested_sections,source_id,notify_enabled) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",report,child,r.reportType().name(),r.reportType()+" "+start+" ~ "+end,start,end,zone,generation.name(),template.get("templateCode"),template.get("version"),template.get("id"),user,logical,revision,previous==null?null:previous.get("id"),store.json(selected),r.sourceId(),notify);
  store.db.update("INSERT INTO report_generation_job(id,report_id) VALUES(?,?)",IdWorker.getId(),report);
  audit.record("GENERATE_REPORT","CHILD_REPORT",report,child,"type="+r.reportType()+",revision="+revision);
  return metadata(required(report));
 }
 public Map<String,Object> required(long id){var row=store.one("SELECT * FROM child_report WHERE id=? AND deleted=FALSE",id);if(row==null)throw new ResourceNotFoundException("报告",id);access.require(id(row,"childId"));if("MEDICAL_VISIT".equals(row.get("reportType"))&&!access.section(id(row,"childId"),Section.MEDICAL))throw new ForbiddenException("无就医报告权限");return row;}
 public List<Map<String,Object>> list(long child){access.require(child);return store.rows("SELECT * FROM child_report WHERE child_id=? AND deleted=FALSE ORDER BY created_at DESC,id DESC LIMIT 200",child).stream().filter(r->!"MEDICAL_VISIT".equals(r.get("reportType"))||access.section(child,Section.MEDICAL)).map(this::metadata).toList();}
 public Map<String,Object> metadata(Map<String,Object> row){var result=new LinkedHashMap<>(row);for(String k:List.of("logicalReportKey","requestedSections","errorMessage","sourceId","notificationSent","templateId"))result.remove(k);return result;}
 public Map<String,Object> detail(long id){var row=required(id);var result=metadata(row);List<Map<String,Object>> sections=new ArrayList<>();for(var section:store.rows("SELECT section_type,section_order,title,summary_text,content_json,data_coverage_percent,data_quality_level,status FROM child_report_section WHERE report_id=? ORDER BY section_order",id)){if(!access.section(id(row,"childId"),Section.valueOf(section.get("sectionType").toString())))continue;section.put("content",store.parse(section.remove("contentJson")));sections.add(section);}result.put("sections",sections);for(var section:sections)if("OVERVIEW".equals(section.get("sectionType"))){@SuppressWarnings("unchecked") var content=(Map<String,Object>)section.get("content");@SuppressWarnings("unchecked") var data=(Map<String,Object>)content.get("data");result.put("childName",data.get("childName"));}
  var snapshot=store.one("SELECT schema_version,data_version,snapshot_hash,generated_at FROM child_report_snapshot WHERE report_id=?",id);result.put("snapshot",snapshot);
  result.put("revisions",store.rows("SELECT id,revision_number,report_status,generated_at FROM child_report WHERE logical_report_key=? AND deleted=FALSE ORDER BY revision_number",row.get("logicalReportKey")));return result;}
 @Transactional public Map<String,Object> regenerate(long id){var old=required(id);access.manage(id(old,"childId"));@SuppressWarnings("unchecked") var names=(List<String>)store.parse(old.get("requestedSections"));var selected=EnumSet.noneOf(Section.class);names.forEach(n->selected.add(Section.valueOf(n)));return enqueue(id(old,"childId"),new Generate(Type.valueOf(old.get("reportType").toString()),(LocalDate)old.get("periodStart"),(LocalDate)old.get("periodEnd"),selected,old.get("sourceId")==null?null:id(old,"sourceId")),Generation.MANUAL,old);}
 @Transactional public void delete(long id){var r=required(id);access.manage(id(r,"childId"));store.db.update("UPDATE child_report SET deleted=TRUE,report_status='CANCELLED',updated_at=UTC_TIMESTAMP(3) WHERE id=?",id);store.db.update("UPDATE report_generation_job SET job_status='CANCELLED',claim_token=NULL,lease_until=NULL WHERE report_id=? AND job_status IN ('PENDING','RUNNING','RETRYING')",id);audit.record("DELETE_REPORT","CHILD_REPORT",id,id(r,"childId"),"logical deletion; inaccessible artifacts retained");}
}
