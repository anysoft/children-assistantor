package com.familygrowth.report.service;
import java.util.*;
/** Human-facing field selection; raw structured facts remain in the JSON snapshot. */
public final class ReportPresentation {
 private ReportPresentation(){}
 private static final Map<String,String> LABELS=Map.ofEntries(
 Map.entry("date","日期"),Map.entry("summaryDate","记录日期"),Map.entry("measurementDate","测量日期"),Map.entry("heightCm","身高 cm"),Map.entry("weightKg","体重 kg"),Map.entry("bmi","BMI"),Map.entry("heightDeltaCm","周期身高变化 cm"),Map.entry("weightDeltaKg","周期体重变化 kg"),Map.entry("bmiDelta","周期 BMI 变化"),Map.entry("intervalDays","测量间隔天数"),
 Map.entry("averageTotalSleepMinutes","平均总睡眠"),Map.entry("averageNightSleepMinutes","平均夜间睡眠"),Map.entry("averageMvpaMinutes","平均 MVPA"),Map.entry("averageOutdoorMinutes","平均户外"),Map.entry("averageScreenMinutes","平均屏幕"),
 Map.entry("average","记录平均值"),Map.entry("sampleDays","有效天数"),Map.entry("validDays","有效天数"),Map.entry("totalSleepMinutes","睡眠分钟"),Map.entry("nightSleepMinutes","夜间睡眠分钟"),Map.entry("napMinutes","小睡分钟"),
 Map.entry("totalActivityMinutes","活动分钟"),Map.entry("exerciseMinutes","运动分钟"),Map.entry("mvpaMinutes","MVPA 分钟"),Map.entry("outdoorMinutes","户外分钟"),Map.entry("screenMinutes","屏幕分钟"),
 Map.entry("averageActual","有效日平均摄入"),Map.entry("averageTarget","目标"),Map.entry("validDaysCount","有效天数"),Map.entry("recordingComplete","当天记录完整"),Map.entry("foodItemCount","食物记录数"),
 Map.entry("hospitalName","医院"),Map.entry("departmentName","科室"),Map.entry("visitDate","就医日期"),Map.entry("visitReason","就医原因"),Map.entry("chiefComplaint","主诉"),Map.entry("visitSummary","原始就医摘要"),
 Map.entry("reportedDiagnosisText","记录者提供的诊断原文"),Map.entry("diagnosisSource","诊断来源"),Map.entry("symptomName","症状"),Map.entry("temperatureCelsius","体温 ℃"),Map.entry("measuredAt","测量时间"),
 Map.entry("maxTemperatureCelsius","最高记录体温 ℃"),Map.entry("title","事项"),Map.entry("description","记录描述"),Map.entry("content","既有规则内容"),Map.entry("sourceType","来源"),Map.entry("remark","备注"),
 Map.entry("recordDateLocal","记录日期"),Map.entry("observedDate","观察日期"),Map.entry("observationStatus","观察状态"),Map.entry("assessmentName","评估报告名称"),Map.entry("sourceName","原始来源"),
 Map.entry("examDate","检查日期"),Map.entry("vaccinatedAt","接种日期"),Map.entry("institutionName","机构"),Map.entry("name","名称"),Map.entry("nameCn","名称"),Map.entry("unit","单位"),
 Map.entry("taskStatus","任务状态"),Map.entry("pickupStatus","接送状态"),Map.entry("scheduledAt","提醒时间"),Map.entry("eventAt","事件时间"),Map.entry("summary","事件摘要"),Map.entry("timezone","时区"));
 private static final Set<String> CONTAINERS=Set.of("records","visits","episodes","episode","symptoms","temperatures","days","points","summary","nutrients","vision","dental","physicalExams","vaccinations","MILESTONE","INTEREST","ASSESSMENT","BEHAVIOR","EMOTION","SOCIAL","LEARNING","SUBJECT_PROGRESS","SCHOOL_ADAPTATION","existingRuleAlerts","schedules");
 public static List<String> lines(Object data){List<String> out=new ArrayList<>();visit(data,out);if(out.isEmpty())out.add("本周期没有可展示的新记录；未记录不代表数值为零。");return out;}
 private static void visit(Object data,List<String> out){if(data instanceof List<?> list){for(Object item:list)visit(item,out);return;}if(!(data instanceof Map<?,?> map))return;
 List<String> fields=new ArrayList<>();for(var entry:map.entrySet()){String key=entry.getKey().toString();Object value=entry.getValue();if(LABELS.containsKey(key)&&!(value instanceof Map)&&!(value instanceof List))fields.add(LABELS.get(key)+"："+(value==null?"未记录":value));}
 if(!fields.isEmpty())out.add(String.join("  ·  ",fields));
 for(var entry:map.entrySet()){String key=entry.getKey().toString();Object value=entry.getValue();if(value instanceof Map&&key.startsWith("average")){out.add(LABELS.getOrDefault(key,key));visit(value,out);}else if(CONTAINERS.contains(key)||key.equals("periodChange"))visit(value,out);}
 }
}
