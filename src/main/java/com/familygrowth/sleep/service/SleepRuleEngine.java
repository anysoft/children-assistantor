package com.familygrowth.sleep.service;
import com.familygrowth.alert.enums.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;
@Service @RequiredArgsConstructor
public class SleepRuleEngine {
 private final SleepRuleProperties rules;private final SleepRegularityAnalyzer regularity;
 public record SleepAlertCandidate(AlertType type,AlertLevel level,String title,String content) {}
 public record Context(com.familygrowth.children.entity.Child child,
  com.familygrowth.sleep.entity.SleepDaily daily,SleepTrendService.Trend sevenDays,SleepTrendService.Trend thirtyDays,
  com.familygrowth.sleep.reference.SleepReferenceProvider.Reference reference,com.familygrowth.sleep.entity.SleepTarget target) {}
 /** Current rules intentionally use the seven-day window; the full context keeps rule extensions independent of data loading. */
 public List<SleepAlertCandidate> evaluate(Context context){return evaluate(context.sevenDays());}
 public List<SleepAlertCandidate> evaluate(SleepTrendService.Trend week){
  if(!rules.isEnabled())return List.of();var result=new ArrayList<SleepAlertCandidate>();
  var observed=week.points().stream().filter(p->p.summary()!=null).toList();
  long snoreDays=observed.stream().filter(p->p.summary().getSnoringCount()>0).count();
  if(snoreDays>=rules.getRepeatedDays())result.add(new SleepAlertCandidate(AlertType.SLEEP_SNORING_REPORTED,AlertLevel.NOTICE,"近期多次记录打鼾","近期多次记录睡眠中打鼾，如持续明显或伴有呼吸异常，建议向专业人员咨询。仅为家庭观察提醒，不作诊断。"));
  if(week.validDays()<rules.getMinValidDays()){
   if(observed.size()>=rules.getRepeatedDays())result.add(new SleepAlertCandidate(AlertType.SLEEP_DATA_INSUFFICIENT,AlertLevel.NOTICE,"睡眠记录不足","最近7天完整夜间记录不足"+rules.getMinValidDays()+"天，暂不判断睡眠时长趋势。午睡记录不代表全天睡眠。"));
   return result;
  }
  var valid=week.points().stream().filter(SleepTrendService.Point::valid).toList();
  var referenced=valid.stream().filter(p->p.reference().supported()).toList();
  if(referenced.size()>=rules.getMinValidDays()){
   double below=referenced.stream().mapToInt(p->p.summary().getTotalSleepMinutes()-p.reference().range().getMinRecommendedMinutes()).average().orElse(0);
   double above=referenced.stream().mapToInt(p->p.summary().getTotalSleepMinutes()-p.reference().range().getMaxRecommendedMinutes()).average().orElse(0);
   if(below<0)add(result,AlertType.SLEEP_DURATION_LOW,"近期记录睡眠偏少","最近7天有"+week.validDays()+"天有效记录，平均总睡眠低于相应年龄参考下限。请结合记录完整性和孩子白天状态观察。");
   if(above>0)add(result,AlertType.SLEEP_DURATION_HIGH,"近期记录睡眠较多","最近7天平均总睡眠高于相应年龄参考上限，请先核实记录并结合白天状态观察。");
  }
  long late=valid.stream().filter(p->p.target()!=null&&p.target().getTargetSleepOnsetTime()!=null&&p.summary().getSleepOnsetTime()!=null)
   .filter(p->regularity.difference(p.summary().getSleepOnsetTime(),p.target().getTargetSleepOnsetTime())>rules.getLateToleranceMinutes()).count();
  if(late>=rules.getRepeatedDays())add(result,AlertType.SLEEP_BEDTIME_LATE,"近期入睡晚于家庭目标","多日入睡时间晚于家庭目标超过"+rules.getLateToleranceMinutes()+"分钟。家庭目标不是医学推荐。");
  if(week.sleepOnset().sampleDays()>=rules.getMinValidDays()&&week.sleepOnset().standardDeviationMinutes()!=null&&week.sleepOnset().standardDeviationMinutes()>rules.getIrregularityMinutes())
   add(result,AlertType.SLEEP_SCHEDULE_IRREGULAR,"近期入睡时间变化较大","最近7天入睡时间标准差超过"+rules.getIrregularityMinutes()+"分钟，请结合家庭安排观察。");
  if(week.wakeTime().sampleDays()>=rules.getMinValidDays()&&week.wakeTime().standardDeviationMinutes()!=null&&week.wakeTime().standardDeviationMinutes()>rules.getIrregularityMinutes())
   add(result,AlertType.SLEEP_WAKEUP_IRREGULAR,"近期醒来时间变化较大","最近7天醒来时间标准差超过"+rules.getIrregularityMinutes()+"分钟。");
  if(week.averageSleepLatency().sampleDays()>=rules.getMinValidDays()&&week.averageSleepLatency().average()!=null&&week.averageSleepLatency().average()>rules.getLatencyMinutes())
   add(result,AlertType.SLEEP_LATENCY_LONG,"近期记录入睡等待较长","有记录的平均入睡潜伏时间超过"+rules.getLatencyMinutes()+"分钟；家庭估计可能存在误差。");
  if(week.averageAwakeningCount().average()!=null&&week.averageAwakeningCount().average()>=rules.getFrequentAwakeningCount())
   add(result,AlertType.SLEEP_FREQUENT_AWAKENING,"近期夜间醒来次数较多","近期已记录夜醒次数较多，仅作为观察提醒，不判断睡眠障碍。");
  return result;
 }
 private void add(List<SleepAlertCandidate> list,AlertType type,String title,String body){list.add(new SleepAlertCandidate(type,AlertLevel.NOTICE,title,body+" 本提示不构成诊断。"));}
}
