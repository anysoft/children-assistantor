package com.familygrowth.development.service;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;
import static com.familygrowth.development.service.DevelopmentResource.*;

@Service @RequiredArgsConstructor
public class DevelopmentSummaryService {
 private final JdbcTemplate db;private final ChildPermissionService permissions;private final ChildTimeService time;
 private final DevelopmentAgeService ages;private final DevelopmentRecordService records;private final DevelopmentReferenceService references;
 public List<Map<String,Object>> milestones(long childId,LocalDate at,Long domain,String source){permissions.require(childId,ChildAction.VIEW_DEVELOPMENT);return milestonesInternal(childId,at==null?time.today(childId):at,domain,source);}
 List<Map<String,Object>> milestonesInternal(long childId,LocalDate at,Long domain,String source){
  if(at.isAfter(time.today(childId)))throw new BusinessException("观察日期不能在未来");
  var setting=references.settingInternal(childId);if(setting==null||setting.get("referenceStandardId")==null)return List.of();
  validSource(source);var birthday=db.queryForObject("SELECT birthday FROM child WHERE id=?",LocalDate.class,childId);long months=ages.at(birthday,at).ageMonths();
  var milestones=records.rows("SELECT m.*,d.domain_code,d.name_cn AS domain_name,s.version,s.source_name,s.source_url FROM development_milestone_definition m JOIN development_domain_definition d ON d.id=m.domain_id JOIN development_reference_standard s ON s.id=m.reference_standard_id WHERE m.reference_standard_id=? AND m.status='ACTIVE'"+(domain==null?"":" AND m.domain_id=?")+" ORDER BY d.sort_order,m.sort_order,m.id",domain==null?new Object[]{setting.get("referenceStandardId")}:new Object[]{setting.get("referenceStandardId"),domain});
  var args=new ArrayList<Object>(List.of(childId,at,setting.get("referenceStandardId")));String filter="";
  if(source!=null&&!source.isBlank()){filter=" AND o.source_type=?";args.add(source);}
  // Summaries are per source: teacher and parent observations never collapse into one status.
  var histories=records.rows("SELECT o.milestone_id,o.source_type,MIN(CASE WHEN o.observation_status='ACHIEVED' THEN o.observed_date END) AS first_achieved_date,COUNT(*) AS observation_count FROM child_milestone_observation o JOIN development_milestone_definition m ON m.id=o.milestone_id WHERE o.child_id=? AND o.deleted=0 AND o.observed_date<=? AND m.reference_standard_id=?"+filter+" GROUP BY o.milestone_id,o.source_type",args.toArray());
  var latest=records.rows("SELECT milestone_id,source_type,observation_status,observed_date,confidence_level FROM (SELECT o.*,ROW_NUMBER() OVER(PARTITION BY o.milestone_id,o.source_type ORDER BY o.observed_date DESC,o.id DESC) AS rn FROM child_milestone_observation o JOIN development_milestone_definition m ON m.id=o.milestone_id WHERE o.child_id=? AND o.deleted=0 AND o.observed_date<=? AND m.reference_standard_id=?"+filter+") x WHERE rn=1",args.toArray());
  for(var m:milestones){var observations=histories.stream().filter(h->Objects.equals(h.get("milestoneId"),m.get("id"))).toList();m.put("sourceHistories",observations);m.put("latestBySource",latest.stream().filter(h->Objects.equals(h.get("milestoneId"),m.get("id"))).toList());m.put("hasObservation",!observations.isEmpty());m.put("displayStatus",observations.isEmpty()?"NOT_OBSERVED":"SEE_SOURCE_HISTORY");m.put("firstAchievedDate",observations.stream().map(h->(LocalDate)h.get("firstAchievedDate")).filter(Objects::nonNull).min(LocalDate::compareTo).orElse(null));m.put("applicableAtDate",months>=((Number)m.get("applicableAgeMinMonths")).longValue()&&months<=((Number)m.get("applicableAgeMaxMonths")).longValue());}
  return milestones;
 }
 public Map<String,Object> summary(long childId){authorize(childId);LocalDate today=time.today(childId);var result=new LinkedHashMap<String,Object>();var birthday=db.queryForObject("SELECT birthday FROM child WHERE id=?",LocalDate.class,childId);var age=ages.at(birthday,today);result.put("ageStage",age.ageStage());result.put("ageMonths",age.ageMonths());result.put("supportedAge",age.supported());result.put("childLocalDate",today);result.put("timezone",time.zone(childId).getId());
  result.put("milestoneOverview",milestonesInternal(childId,today,null,null));result.put("setting",references.settingInternal(childId));
  result.put("recentBehavior",recent(BEHAVIOR,childId));result.put("recentEmotion",recent(EMOTION,childId));result.put("schoolAdaptation",recent(SCHOOL_ADAPTATION,childId));result.put("learningOverview",recent(LEARNING,childId));result.put("interests",records.rows("SELECT * FROM child_interest_strength WHERE child_id=? AND deleted=0 AND active=TRUE ORDER BY started_date DESC,id DESC LIMIT 20",childId));result.put("recentAssessment",recent(ASSESSMENT,childId));result.put("activeAlerts",records.rows("SELECT id,alert_type,title,content,event_status FROM alert_event WHERE child_id=? AND source_type='DEVELOPMENT' AND deleted=0 AND event_status='TRIGGERED' ORDER BY scheduled_at DESC LIMIT 20",childId));return result;
 }
 public Map<String,Object> trend(long childId,String period,LocalDate to,Long domain,String source){authorize(childId);validSource(source);LocalDate end=to==null?time.today(childId):to;int days=switch(period){case "7d"->7;case "30d"->30;case "90d"->90;case "1y"->365;default->throw new BusinessException("趋势周期必须为 7d/30d/90d/1y");};if(end.isAfter(time.today(childId)))throw new BusinessException("趋势结束日期不能在未来");LocalDate start=end.minusDays(days-1);var out=new LinkedHashMap<String,Object>();out.put("from",start);out.put("to",end);out.put("source",source);out.put("milestones",milestonesInternal(childId,end,domain,source));
  var behavior=records.query(BEHAVIOR,childId,start,end,source);var emotion=records.query(EMOTION,childId,start,end,source);var learning=records.query(LEARNING,childId,start,end,source);var social=records.query(SOCIAL,childId,start,end,source);var school=records.query(SCHOOL_ADAPTATION,childId,start,end,source);var subjects=records.query(SUBJECT_PROGRESS,childId,start,end,source);
  out.put("behavior",behavior);out.put("emotion",emotion);out.put("learning",learning);out.put("social",social);out.put("schoolAdaptation",school);out.put("subjectProgress",subjects);out.put("emotionDistribution",group(emotion,"emotionType"));out.put("behaviorContexts",group(behavior,"contextType"));
  Set<Object> observed=new HashSet<>();for(var list:List.of(behavior,emotion,learning,social,school,subjects))for(var row:list)observed.add(row.get("recordDateLocal"));out.put("observationDays",observed.size());out.put("windowDays",days);out.put("coverageDescription","有记录的日期数，不是心理或能力评分；空白日期不代表没有行为。");
  List<Map<String,Object>> daily=new ArrayList<>();for(LocalDate date=start;!date.isAfter(end);date=date.plusDays(1)){LocalDate day=date;Map<String,Object> point=new LinkedHashMap<>();point.put("date",day);for(var entry:Map.of("behaviorCount",behavior,"emotionCount",emotion,"learningCount",learning).entrySet()){long count=entry.getValue().stream().filter(v->day.equals(v.get("recordDateLocal"))).count();point.put(entry.getKey(),count==0?null:count);}daily.add(point);}out.put("daily",daily);return out;
 }
 private Map<String,Long> group(List<Map<String,Object>> rows,String field){var result=new LinkedHashMap<String,Long>();for(var row:rows)result.merge(String.valueOf(row.get(field)),1L,Long::sum);return result;}
 private List<Map<String,Object>> recent(DevelopmentResource r,long child){return records.rows("SELECT * FROM "+r.table+" WHERE child_id=? AND deleted=0 ORDER BY record_date_local DESC,id DESC LIMIT 5",child);}
 private void authorize(long child){for(var permission:List.of(ChildAction.VIEW_DEVELOPMENT,ChildAction.VIEW_BEHAVIOR,ChildAction.VIEW_LEARNING,ChildAction.VIEW_ASSESSMENT,ChildAction.VIEW_SCHOOL))permissions.require(child,permission);}
 private void validSource(String source){if(source!=null&&!source.isBlank())try{com.familygrowth.development.dto.DevelopmentDtos.Source.valueOf(source);}catch(IllegalArgumentException e){throw new BusinessException("观察来源无效");}}
}
