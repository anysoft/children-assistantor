package com.familygrowth.growth.rule;
import com.familygrowth.alert.enums.*;
import com.familygrowth.growth.entity.*;
import com.familygrowth.growth.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.*;
@Component @RequiredArgsConstructor
public class GrowthRuleEngine {
 private final GrowthProperties properties;
 public record Point(GrowthRecord record,GrowthAnalysis analysis) {}
 public record Candidate(AlertType type,AlertLevel level,String message) {}
 public List<Candidate> evaluate(List<Point> history) {
  if(!properties.getAlert().isEnabled()||history.isEmpty())return List.of();
  var points=history.stream().sorted(Comparator.comparing(p->p.record().getMeasurementDate())).toList();
  var last=points.getLast();var a=last.analysis();var rules=properties.getAlert();var result=new ArrayList<Candidate>();
  var prior=points.stream().filter(p->ChronoUnit.DAYS.between(p.record().getMeasurementDate(),last.record().getMeasurementDate())>=properties.getMinimumIntervalDays()).reduce((x,y)->y).orElse(null);
  threshold(result,AlertType.GROWTH_BMI_LOW,a.getBmiZScore(),prior==null?null:prior.analysis().getBmiZScore(),rules.getBmiLowZ(),true);
  threshold(result,AlertType.GROWTH_BMI_HIGH,a.getBmiZScore(),prior==null?null:prior.analysis().getBmiZScore(),rules.getBmiHighZ(),false);
  threshold(result,AlertType.GROWTH_HEIGHT_LOW,a.getHeightZScore(),prior==null?null:prior.analysis().getHeightZScore(),rules.getHeightLowZ(),true);
  threshold(result,AlertType.GROWTH_WEIGHT_LOW,a.getWeightZScore(),prior==null?null:prior.analysis().getWeightZScore(),rules.getWeightLowZ(),true);
  var base=points.stream().filter(p->{long days=ChronoUnit.DAYS.between(p.record().getMeasurementDate(),last.record().getMeasurementDate());return days>=rules.getVelocityMinimumDays()&&days<=240;}).reduce((x,y)->y).orElse(null);
  // Operational observation rule restricted to prepubertal ages; it is not a diagnostic threshold.
  if(base!=null&&a.getAgeMonths()>=48&&a.getAgeMonths()<=120){
   long days=ChronoUnit.DAYS.between(base.record().getMeasurementDate(),last.record().getMeasurementDate());
   if(last.record().getHeightCm().subtract(base.record().getHeightCm()).doubleValue()*365.25/days<rules.getHeightVelocityLow())result.add(new Candidate(AlertType.GROWTH_HEIGHT_VELOCITY_LOW,AlertLevel.WARNING,"近半年身高变化值得关注，建议复测并咨询儿科。"));
  }
  if(prior!=null&&last.record().getWeightKg().doubleValue()<prior.record().getWeightKg().doubleValue()*(1-rules.getWeightDropFraction()))result.add(new Candidate(AlertType.GROWTH_WEIGHT_DROP,AlertLevel.WARNING,"体重较前次下降，建议核对测量条件并复测。"));
  var recent=points.stream().filter(p->!p.record().getMeasurementDate().isBefore(last.record().getMeasurementDate().minusMonths(12))&&p.analysis().getHeightPercentile()!=null).toList();
  if(recent.size()>=3&&ChronoUnit.DAYS.between(recent.getFirst().record().getMeasurementDate(),last.record().getMeasurementDate())>=rules.getMinimumTrendDays()){
   boolean decreasing=true;for(int i=1;i<recent.size();i++)if(recent.get(i).analysis().getHeightPercentile().compareTo(recent.get(i-1).analysis().getHeightPercentile())>=0)decreasing=false;
   if(decreasing&&recent.getFirst().analysis().getHeightPercentile().subtract(recent.getLast().analysis().getHeightPercentile()).doubleValue()>=rules.getPercentileDropThreshold())result.add(new Candidate(AlertType.GROWTH_PERCENTILE_DROP,AlertLevel.WARNING,"多个测量点的身高百分位持续下降，建议关注并咨询儿科。"));
  }
  return result;
 }
 private void threshold(List<Candidate> result,AlertType type,BigDecimal current,BigDecimal prior,double threshold,boolean low){
  if(current==null)return;
  boolean hit=low?current.doubleValue()<threshold:current.doubleValue()>threshold;
  if(!hit)return;
  boolean persistent=prior!=null&&(low?prior.doubleValue()<threshold:prior.doubleValue()>threshold);
  result.add(new Candidate(type,persistent?AlertLevel.WARNING:AlertLevel.NOTICE,persistent?"连续测量的参考位置值得关注，建议复测并咨询儿科。":"本次测量的参考位置值得关注，建议确认数据并复测。"));
 }
}
