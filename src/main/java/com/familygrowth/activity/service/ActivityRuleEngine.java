package com.familygrowth.activity.service;

import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.ActivityTargetType;
import com.familygrowth.activity.reference.ActivityReferenceProvider;
import com.familygrowth.alert.enums.*;
import com.familygrowth.children.entity.Child;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;

@Service @RequiredArgsConstructor
public class ActivityRuleEngine {
    private final ActivityRuleProperties config;
    /** seven/thirty cover complete days ending yesterday; today is only for screen usage reminders. */
    public record Context(Child child,ActivityDaily today,ActivityTrendService.Trend sevenDays,ActivityTrendService.Trend thirtyDays,
            ActivityReferenceProvider.Reference reference,List<ActivityTarget> targets,ActivitySetting setting) {}
    public record Candidate(AlertType type,AlertLevel level,String title,String content,String bucket,boolean daily) {}

    public List<Candidate> evaluate(Context c){
        if(!config.isEnabled())return List.of();
        var result=new ArrayList<Candidate>();
        if(Boolean.TRUE.equals(c.setting().getTrendAlertEnabled())){
            if(c.sevenDays().validActivityDays()<config.getMinValidDays()){
                if(c.thirtyDays().validActivityDays()>0)result.add(new Candidate(AlertType.ACTIVITY_DATA_INSUFFICIENT,AlertLevel.NOTICE,"活动记录样本不足",
                        "最近7个完整日期仅有 "+c.sevenDays().validActivityDays()+" 天活动记录；不把未记录当作零，也不据此判断活动不足。","samples",false));
            }else{
                low(result,c.sevenDays(),ActivityTargetType.TOTAL_ACTIVITY,AlertType.ACTIVITY_TOO_LOW,"总活动");
                low(result,c.sevenDays(),ActivityTargetType.EXERCISE,AlertType.ACTIVITY_TOO_LOW,"运动");
                low(result,c.sevenDays(),ActivityTargetType.MVPA,AlertType.MVPA_TOO_LOW,"中高强度活动");
                low(result,c.sevenDays(),ActivityTargetType.OUTDOOR,AlertType.OUTDOOR_TOO_LOW,"户外活动");
            }
            var month=c.thirtyDays();
            if(different(month.weekdayOutdoorMinutes(),month.weekendOutdoorMinutes())||different(month.weekdayScreenMinutes(),month.weekendScreenMinutes()))
                result.add(new Candidate(AlertType.ACTIVITY_SCHEDULE_IMBALANCE,AlertLevel.NOTICE,"工作日与周末活动安排差异较大",
                        "最近30天已记录数据中，工作日与周末的户外或屏幕均值差异较大。可结合课程与家庭安排观察，并非健康异常诊断。","schedule",false));
        }
        if(Boolean.TRUE.equals(c.setting().getScreenReminderEnabled())){
            Integer maximum=screenMaximum(c.targets(),c.reference());
            Integer actual=c.today()==null?null:c.today().getScreenMinutes();
            if(maximum!=null&&actual!=null){
                if(actual>=maximum&&(maximum>0||actual>0))result.add(new Candidate(AlertType.SCREEN_TIME_HIGH,AlertLevel.NOTICE,"今日屏幕使用已到达关注上限",
                        "已记录主动屏幕 "+actual+" 分钟，关注上限 "+maximum+" 分钟。学习用途仍计入，背景屏幕单独统计；这是家庭观察提醒。","screen-limit",true));
                else if(maximum>0&&actual*100L>=maximum*(long)c.setting().getScreenWarningPercent())result.add(new Candidate(AlertType.SCREEN_TIME_HIGH,AlertLevel.NOTICE,"今日屏幕使用接近关注上限",
                        "已记录 "+actual+" / "+maximum+" 分钟，可按家庭安排休息。","screen-near",true));
            }
            int longest=0,current=0,samples=0;
            for(var point:c.sevenDays().points()){
                var limit=screenMaximum(new ArrayList<>(point.targets().values()),point.reference());
                var recorded=point.summary()==null?null:point.summary().getScreenMinutes();
                if(recorded!=null&&limit!=null){samples++;current=recorded>limit?current+1:0;}else current=0;
                longest=Math.max(longest,current);
            }
            if(actual!=null&&maximum!=null){samples++;current=actual>maximum?current+1:0;longest=Math.max(longest,current);}
            if(samples>=config.getPersistentScreenDays()&&longest>=config.getPersistentScreenDays())result.add(new Candidate(AlertType.SCREEN_TIME_PERSISTENT_HIGH,AlertLevel.WARNING,"连续多天屏幕使用超过关注上限",
                    "近期已记录数据中连续 "+longest+" 天超过对应上限。建议结合用途和家庭安排复核；缺失记录不视为超限，亦非医学诊断。","screen-persistent",false));
        }
        return List.copyOf(result);
    }
    private void low(List<Candidate> result,ActivityTrendService.Trend week,ActivityTargetType metric,AlertType type,String label){
        int samples=0;double total=0,targetTotal=0;boolean familyOnly=true;
        for(var point:week.points()){
            Integer actual=ActivityTrendService.value(point.summary(),metric);if(actual==null)continue;
            var family=point.targets().get(metric);Integer target=family==null?referenceTarget(point.reference(),metric):family.getTargetValueMinutes();
            if(target==null||target<=0)continue;samples++;total+=actual;targetTotal+=target;familyOnly &= family!=null;
        }
        if(samples>=config.getMinValidDays()&&total<targetTotal*config.getLowTargetRatio())result.add(new Candidate(type,AlertLevel.NOTICE,label+"记录均值低于关注目标",
                "最近7个完整日期有 "+samples+" 天可比较样本，"+label+"记录均值约 "+Math.round(total/samples)+" 分钟，目标/参考均值约 "+Math.round(targetTotal/samples)+
                        " 分钟。"+(familyOnly?"使用家庭目标。":"包含有来源的年龄参考；WHO 5–17岁 MVPA 按周平均观察。")+"记录可能不完整，仅用于家庭观察。",metric.name(),false));
    }
    private boolean different(ActivityTrendService.Metric weekdays,ActivityTrendService.Metric weekends){
        return weekdays.sampleDays()>=config.getImbalanceMinWeekdaySamples()&&weekends.sampleDays()>=config.getImbalanceMinWeekendSamples()
                &&weekdays.average()!=null&&weekends.average()!=null&&Math.abs(weekdays.average()-weekends.average())>=config.getImbalanceMinutes();
    }
    public static Integer screenMaximum(List<ActivityTarget> targets,ActivityReferenceProvider.Reference reference){
        return targets.stream().filter(t->t.getTargetType()==ActivityTargetType.SCREEN_MAX).findFirst().map(ActivityTarget::getTargetValueMinutes)
                .orElseGet(()->referenceTarget(reference,ActivityTargetType.SCREEN_MAX));
    }
    private static Integer referenceTarget(ActivityReferenceProvider.Reference ref,ActivityTargetType type){
        if(ref==null||!ref.supported()||ref.range()==null)return null;
        return switch(type){case TOTAL_ACTIVITY->ref.range().getRecommendedActivityMinutes();case MVPA->ref.range().getRecommendedMvpaMinutes();
            case OUTDOOR->ref.range().getRecommendedOutdoorMinutes();case SCREEN_MAX->ref.range().getRecommendedScreenMaxMinutes();case EXERCISE->null;};
    }
}
