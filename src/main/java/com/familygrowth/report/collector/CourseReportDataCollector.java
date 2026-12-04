package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.report.service.ReportStore;import com.familygrowth.course.service.ScheduleService;import com.familygrowth.daily.service.*;import com.familygrowth.daily.entity.*;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import java.time.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class CourseReportDataCollector implements ReportDataCollector {
 private final ScheduleService schedules;private final DailyTaskService tasks;private final TimelineService timeline;private final ReportStore store;
 public Set<Section> sections(){return Set.of(Section.OVERVIEW,Section.COURSE,Section.PICKUP,Section.TASKS,Section.ALERTS,Section.RECOMMENDATION,Section.TIMELINE,Section.DATA_QUALITY);}
 public ReportSectionResult collect(ReportContext c,Section s){
 if(s==Section.OVERVIEW)return ReportSectionResult.events(s,Map.of("periodStart",c.periodStart(),"periodEnd",c.periodEnd(),"timezone",c.timezone().getId(),"childName",store.db.queryForObject("SELECT name FROM child WHERE id=?",String.class,c.childId())),0,"ReportContext");
 List<Object> rows=new ArrayList<>();
 if(s==Section.COURSE||s==Section.TASKS)for(LocalDate d=c.periodStart();!d.isAfter(c.periodEnd());d=d.plusDays(1)){if(s==Section.COURSE)rows.add(Map.of("date",d,"schedules",schedules.list(c.childId(),d,null)));else rows.addAll(tasks.list(c.childId(),d));}
 else if(s==Section.PICKUP)rows.addAll(store.rows("SELECT id,schedule_date,pickup_status,expected_pickup_time,actual_pickup_time,pickup_user_id FROM pickup_record WHERE child_id=? AND deleted=0 AND schedule_date BETWEEN ? AND ? ORDER BY schedule_date,id",c.childId(),c.periodStart(),c.periodEnd()));
 else if(s==Section.ALERTS||s==Section.RECOMMENDATION)rows.addAll(store.rows("SELECT id,alert_type,alert_level,title,content,event_status,scheduled_at,source_type,source_id FROM alert_event WHERE child_id=? AND deleted=0 AND scheduled_at>=? AND scheduled_at<? AND event_status='TRIGGERED' ORDER BY scheduled_at,id",c.childId(),c.periodStart().atStartOfDay(),c.periodEnd().plusDays(1).atStartOfDay()));
 else if(s==Section.TIMELINE)for(int page=1;;page++){var p=timeline.list(c.childId(),c.periodStart(),c.periodEnd(),null,page,100);rows.addAll(p.records().stream().filter(e->e.getVisibility()!=com.familygrowth.daily.enums.TimelineVisibility.PRIVATE&&e.getVisibility()!=com.familygrowth.daily.enums.TimelineVisibility.ADMIN_ONLY).toList());if(page>=p.pages())break;}
 return ReportSectionResult.events(s,Map.of(s==Section.RECOMMENDATION?"existingRuleAlerts":"records",rows),rows.size(),"ScheduleService/DailyTaskService/TimelineService; existing facts only");
 }
}
