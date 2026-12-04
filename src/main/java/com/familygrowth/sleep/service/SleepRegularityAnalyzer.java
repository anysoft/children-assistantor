package com.familygrowth.sleep.service;
import org.springframework.stereotype.Component;
import java.time.LocalTime;
import java.util.*;
@Component
public class SleepRegularityAnalyzer {
 public record Timing(LocalTime average,Double standardDeviationMinutes,Integer minOffsetMinutes,Integer maxOffsetMinutes,int sampleDays) {}
 public Timing analyze(List<LocalTime> values) {
  var times=values.stream().filter(Objects::nonNull).toList();if(times.isEmpty())return new Timing(null,null,null,null,0);
  double x=0,y=0;for(var t:times){double a=t.toSecondOfDay()*2*Math.PI/86400;x+=Math.cos(a);y+=Math.sin(a);}
  if(Math.hypot(x,y)/times.size()<1e-9)return new Timing(null,null,null,null,times.size());
  double mean=(Math.atan2(y,x)*1440/(2*Math.PI)+1440)%1440;
  int rounded=(int)Math.round(mean)%1440;var average=LocalTime.of(rounded/60,rounded%60);
  double sum=0,min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
  for(var t:times){double diff=(t.toSecondOfDay()/60.0-mean+2160)%1440-720;sum+=diff*diff;min=Math.min(min,diff);max=Math.max(max,diff);}
  return new Timing(average,Math.sqrt(sum/times.size()),(int)Math.round(min),(int)Math.round(max),times.size());
 }
 public int difference(LocalTime actual,LocalTime target){return (actual.toSecondOfDay()/60-target.toSecondOfDay()/60+2160)%1440-720;}
}

