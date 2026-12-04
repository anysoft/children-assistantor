package com.familygrowth.activity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.enums.ActivityTargetType;
import com.familygrowth.activity.mapper.*;
import com.familygrowth.activity.reference.ActivityReferenceProvider;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class ActivityTrendService {
    private final ActivityDailyMapper days;
    private final ActivitySessionMapper sessions;
    private final ActivityTargetMapper targets;
    private final ChildMapper children;
    private final ChildTimeService time;
    private final ChildPermissionService permissions;
    private final List<ActivityReferenceProvider> providers;

    public record Metric(Double average,int sampleDays) {}
    public record Attainment(int metDays,int sampleDays,Double rate) {}
    public record Point(LocalDate date,ActivityDaily summary,boolean validActivity,boolean validScreen,
            Map<ActivityTargetType,ActivityTarget> targets,Map<ActivityTargetType,Boolean> targetMet,
            ActivityReferenceProvider.Reference reference) {}
    public record TypeCount(long activityTypeId,String name,int sessions) {}
    public record Week(LocalDate from,LocalDate to,int validActivityDays,int validScreenDays,
            Metric averageExerciseMinutes,Metric averageMvpaMinutes,Metric averageOutdoorMinutes,Metric averageScreenMinutes,
            Map<ActivityTargetType,Attainment> targetAttainment,List<TypeCount> activityTypes,int activityDiversityCount,
            int outdoorDays,int screenOverTargetDays) {}
    public record Trend(LocalDate from,LocalDate to,List<Point> points,int validActivityDays,int validScreenDays,
            double activityCoverage,double screenCoverage,
            Metric averageActivityMinutes,Metric averageExerciseMinutes,Metric averageMvpaMinutes,Metric averageOutdoorMinutes,Metric averageScreenMinutes,
            Map<ActivityTargetType,Attainment> targetAttainment,List<Week> weeks,List<TypeCount> activityTypes,int activityDiversityCount,
            Metric weekdayOutdoorMinutes,Metric weekendOutdoorMinutes,Metric weekdayScreenMinutes,Metric weekendScreenMinutes,
            int longestLowActivityStreak,int longestScreenOverStreak) {}

    public Trend trend(long childId,LocalDate from,LocalDate to,String period) {
        permissions.require(childId,ChildAction.VIEW_ACTIVITY);return analyze(childId,from,to,period);
    }

    /** Scheduler callers use the same calculations without impersonating a household member. */
    public Trend analyze(long childId,LocalDate from,LocalDate to,String period) {
        int length=switch(period==null?"7d":period){case "7d"->7;case "30d"->30;case "90d"->90;default->throw new BusinessException("period 仅支持 7d、30d、90d");};
        if(to==null)to=time.today(childId);if(from==null)from=to.minusDays(length-1L);
        if(from.isAfter(to)||ChronoUnit.DAYS.between(from,to)>365||to.isAfter(time.today(childId)))throw new BusinessException("趋势日期范围无效，最多366天且不含未来日期");
        var child=children.selectById(childId);if(child==null)throw new ResourceNotFoundException("儿童",childId);
        var provider=providers.stream().filter(p->p.code().equals("WHO")).findFirst().orElseThrow();
        var allDays=days.selectList(new LambdaQueryWrapper<ActivityDaily>().eq(ActivityDaily::getChildId,childId)
                .eq(ActivityDaily::getStatus,"ACTIVE").between(ActivityDaily::getSummaryDate,from,to));
        var rangeStart=from;
        var targetRows=targets.selectList(new LambdaQueryWrapper<ActivityTarget>().eq(ActivityTarget::getChildId,childId)
                .eq(ActivityTarget::getStatus,"ACTIVE").eq(ActivityTarget::getSourceType,"PARENT_DEFINED")
                .le(ActivityTarget::getValidFrom,to).and(q->q.isNull(ActivityTarget::getValidTo).or().ge(ActivityTarget::getValidTo,rangeStart)));
        var sessionRows=sessions.selectList(new LambdaQueryWrapper<ActivitySession>().eq(ActivitySession::getChildId,childId)
                .eq(ActivitySession::getStatus,"ACTIVE").between(ActivitySession::getActivityDate,from,to));
        var byDate=new HashMap<LocalDate,ActivityDaily>();allDays.forEach(d->byDate.put(d.getSummaryDate(),d));
        var refs=new HashMap<Long,ActivityReferenceProvider.Reference>();
        var points=new ArrayList<Point>();
        for(LocalDate date=from;!date.isAfter(to);date=date.plusDays(1)) {
            var row=byDate.get(date);if(row!=null&&"EMPTY".equals(row.getCalculationStatus()))row=null;
            var effective=new EnumMap<ActivityTargetType,ActivityTarget>(ActivityTargetType.class);
            for(var t:targetRows)if(!date.isBefore(t.getValidFrom())&&(t.getValidTo()==null||!date.isAfter(t.getValidTo())))effective.put(t.getTargetType(),t);
            var met=new EnumMap<ActivityTargetType,Boolean>(ActivityTargetType.class);
            for(var entry:effective.entrySet()) {
                Integer actual=value(row,entry.getKey());
                if(actual!=null)met.put(entry.getKey(),entry.getKey()==ActivityTargetType.SCREEN_MAX?actual<=entry.getValue().getTargetValueMinutes():actual>=entry.getValue().getTargetValueMinutes());
            }
            long age=child.getBirthday()==null||date.isBefore(child.getBirthday())?-1:ChronoUnit.MONTHS.between(child.getBirthday(),date);
            var at=date;var reference=refs.computeIfAbsent(age,a->provider.reference(child.getBirthday(),at));
            points.add(new Point(date,row,row!=null&&row.getTotalActivityMinutes()!=null,row!=null&&row.getScreenMinutes()!=null,
                    Collections.unmodifiableMap(effective),Collections.unmodifiableMap(met),reference));
        }
        var weeks=new ArrayList<Week>();
        for(LocalDate start=from;!start.isAfter(to);) {
            LocalDate end=start.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));if(end.isAfter(to))end=to;
            var weekStart=start;var weekEnd=end;
            var part=points.stream().filter(p->!p.date().isBefore(weekStart)&&!p.date().isAfter(weekEnd)).toList();
            var distribution=distribution(sessionRows.stream().filter(s->!s.getActivityDate().isBefore(weekStart)&&!s.getActivityDate().isAfter(weekEnd)).toList());
            weeks.add(new Week(start,end,validActivity(part),validScreen(part),metric(part,ActivityDaily::getExerciseMinutes),metric(part,ActivityDaily::getMvpaMinutes),
                    metric(part,ActivityDaily::getOutdoorMinutes),metric(part,ActivityDaily::getScreenMinutes),attainment(part),distribution,distribution.size(),
                    (int)part.stream().filter(p->p.summary()!=null&&p.summary().getOutdoorMinutes()!=null&&p.summary().getOutdoorMinutes()>0).count(),
                    (int)part.stream().filter(p->Boolean.FALSE.equals(p.targetMet().get(ActivityTargetType.SCREEN_MAX))).count()));
            start=end.plusDays(1);
        }
        var weekday=points.stream().filter(p->p.date().getDayOfWeek().getValue()<6).toList();
        var weekend=points.stream().filter(p->p.date().getDayOfWeek().getValue()>=6).toList();
        var distribution=distribution(sessionRows);
        return new Trend(from,to,List.copyOf(points),validActivity(points),validScreen(points),(double)validActivity(points)/points.size(),(double)validScreen(points)/points.size(),
                metric(points,ActivityDaily::getTotalActivityMinutes),metric(points,ActivityDaily::getExerciseMinutes),metric(points,ActivityDaily::getMvpaMinutes),
                metric(points,ActivityDaily::getOutdoorMinutes),metric(points,ActivityDaily::getScreenMinutes),attainment(points),weeks,distribution,distribution.size(),
                metric(weekday,ActivityDaily::getOutdoorMinutes),metric(weekend,ActivityDaily::getOutdoorMinutes),metric(weekday,ActivityDaily::getScreenMinutes),metric(weekend,ActivityDaily::getScreenMinutes),
                streak(points,false),streak(points,true));
    }

    private Metric metric(List<Point> points,Function<ActivityDaily,Integer> getter) {
        var values=points.stream().map(Point::summary).filter(Objects::nonNull).map(getter).filter(Objects::nonNull).toList();
        return new Metric(values.isEmpty()?null:values.stream().mapToInt(Integer::intValue).average().orElseThrow(),values.size());
    }
    private int validActivity(List<Point> points){return (int)points.stream().filter(Point::validActivity).count();}
    private int validScreen(List<Point> points){return (int)points.stream().filter(Point::validScreen).count();}
    private Map<ActivityTargetType,Attainment> attainment(List<Point> points) {
        var result=new EnumMap<ActivityTargetType,Attainment>(ActivityTargetType.class);
        for(var type:ActivityTargetType.values()) {
            int samples=0,met=0;
            for(var p:points){var value=p.targetMet().get(type);if(value!=null){samples++;if(value)met++;}}
            result.put(type,new Attainment(met,samples,samples==0?null:(double)met/samples));
        }
        return Collections.unmodifiableMap(result);
    }
    private List<TypeCount> distribution(List<ActivitySession> rows) {
        var result=new TreeMap<Long,TypeCount>();
        for(var row:rows)result.compute(row.getActivityTypeId(),(id,old)->new TypeCount(id,row.getActivityTypeName(),old==null?1:old.sessions()+1));
        return List.copyOf(result.values());
    }
    private int streak(List<Point> points,boolean screen) {
        int longest=0,current=0;
        for(var p:points) {
            boolean low=screen?Boolean.FALSE.equals(p.targetMet().get(ActivityTargetType.SCREEN_MAX)):
                    Set.of(ActivityTargetType.TOTAL_ACTIVITY,ActivityTargetType.EXERCISE,ActivityTargetType.MVPA).stream().anyMatch(t->Boolean.FALSE.equals(p.targetMet().get(t)));
            current=low?current+1:0;longest=Math.max(longest,current);
        }
        return longest;
    }
    public static Integer value(ActivityDaily row,ActivityTargetType type) {
        if(row==null)return null;
        return switch(type){case TOTAL_ACTIVITY->row.getTotalActivityMinutes();case EXERCISE->row.getExerciseMinutes();case MVPA->row.getMvpaMinutes();case OUTDOOR->row.getOutdoorMinutes();case SCREEN_MAX->row.getScreenMinutes();};
    }
}
