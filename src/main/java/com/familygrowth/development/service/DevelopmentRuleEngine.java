package com.familygrowth.development.service;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

/** Factual record counts only. User-selected observation thresholds are not clinical cutoffs. */
@Service
public class DevelopmentRuleEngine {
 public record Input(LocalDate today,boolean enabled,int minimumObservationDays,int repeatedPatternCount,
  List<Map<String,Object>> milestones,List<Map<String,Object>> behavior,List<Map<String,Object>> emotion,
  List<Map<String,Object>> learning,List<Map<String,Object>> school,List<Map<String,Object>> assessments){}
 public record Candidate(String type,String key,String title,String explanation,Long sourceId,LocalDate dueDate){}
 public List<Candidate> evaluate(Input input){
  if(!input.enabled())return List.of();List<Candidate> result=new ArrayList<>();
  for(var m:input.milestones())if(Boolean.TRUE.equals(m.get("applicableAtDate"))&&!Boolean.TRUE.equals(m.get("hasObservation"))&&result.size()<3)result.add(new Candidate("DEVELOPMENT_MILESTONE_REVIEW","milestone:"+m.get("id"),"可以开始观察这项能力","所选来源版本中的这项能力尚无观察记录。未记录不代表孩子不会；可按实际观察补充。",id(m),null));
  Set<Object> dates=new HashSet<>();for(var list:List.of(input.behavior(),input.emotion(),input.learning(),input.school()))for(var row:list)dates.add(row.get("recordDateLocal"));
  if(dates.size()<input.minimumObservationDays())result.add(new Candidate("DEVELOPMENT_DATA_INSUFFICIENT","coverage","近期观察样本较少","过去 30 天有观察的日期为 "+dates.size()+" 天，低于家庭设置的记录样本数。空白日期不表示没有行为，也不计算心理评分。",null,null));
  repeated(input,result,input.behavior().stream().filter(r->"FOCUS".equals(r.get("behaviorCategory"))&&"LOW".equals(r.get("focusLevel"))).toList(),"BEHAVIOR_PATTERN_REPEATED","专注观察记录回顾","相同来源与场景中多次记录专注表现较低");
  repeated(input,result,input.emotion().stream().filter(r->Set.of("FRUSTRATED","ANGRY","SAD","ANXIOUS","FEARFUL","IRRITABLE").contains(String.valueOf(r.get("emotionType")))).toList(),"EMOTIONAL_PATTERN_REPEATED","近期情绪记录回顾","相同来源与场景中多次记录受挫等情绪");
  repeated(input,result,input.learning().stream().filter(r->"LOW".equals(r.get("focusLevel"))).toList(),"LEARNING_PROGRESS_REVIEW","学习观察回顾","相同来源与场景中多次记录学习专注表现较低");
  repeated(input,result,input.school().stream().filter(r->"LOW".equals(r.get("schoolWillingnessLevel"))).toList(),"SCHOOL_ADAPTATION_CONCERN","学校适应记录回顾","同一来源多次记录上学意愿较低");
  for(var a:input.assessments())if(a.get("nextFollowupDate") instanceof LocalDate due&&!due.isAfter(input.today()))result.add(new Candidate("ASSESSMENT_FOLLOWUP_DUE","assessment:"+a.get("id")+":"+due,"已到录入的评估复查日期","此日期来自评估档案中的明确建议，请结合原报告安排。完成提醒不等于完成评估。",id(a),due));
  return List.copyOf(result);
 }
 private void repeated(Input input,List<Candidate> result,List<Map<String,Object>> rows,String type,String title,String description){
  Map<String,List<Map<String,Object>>> groups=new TreeMap<>();for(var row:rows)groups.computeIfAbsent(row.get("sourceType")+":"+row.getOrDefault("contextType",row.getOrDefault("activityType","SCHOOL")),k->new ArrayList<>()).add(row);
  for(var entry:groups.entrySet()){long days=entry.getValue().stream().map(r->r.get("recordDateLocal")).distinct().count();if(entry.getValue().size()>=input.repeatedPatternCount()&&days>=input.minimumObservationDays())result.add(new Candidate(type,type+":"+entry.getKey(),title,description+"，共 "+entry.getValue().size()+" 条、"+days+" 个有记录日期。这是记录频率，不代表原因或诊断；可与照护者交流具体情境。",null,null));}
 }
 private Long id(Map<String,Object> row){return ((Number)row.get("id")).longValue();}
}
