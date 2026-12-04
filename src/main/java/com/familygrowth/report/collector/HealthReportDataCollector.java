package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.report.service.ReportStore;import com.familygrowth.health.service.*;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class HealthReportDataCollector implements ReportDataCollector {
 private final HealthDailySummaryService summaries;private final HealthAccessService access;private final ReportStore store;
 public Set<Section> sections(){return Set.of(Section.HEALTH);}
 public ReportSectionResult collect(ReportContext c,Section s){access.read(c.childId());var rows=summaries.range(c.childId(),c.periodStart(),c.periodEnd());Map<String,Object> data=new LinkedHashMap<>();data.put("days",rows);
 if(c.reportType()==Type.HEALTH_EPISODE){data.put("episode",store.one("SELECT * FROM child_health_episode WHERE id=? AND child_id=? AND deleted=0",c.sourceId(),c.childId()));data.put("symptoms",store.rows("SELECT * FROM child_symptom_record WHERE health_episode_id=? AND child_id=? AND deleted=0 ORDER BY symptom_date,id",c.sourceId(),c.childId()));data.put("temperatures",store.rows("SELECT * FROM child_temperature_record WHERE health_episode_id=? AND child_id=? AND deleted=0 ORDER BY measured_utc,id",c.sourceId(),c.childId()));}
 else data.put("episodes",store.rows("SELECT * FROM child_health_episode WHERE child_id=? AND deleted=0 AND started_at<? AND (ended_at IS NULL OR ended_at>=?) ORDER BY started_at,id",c.childId(),c.periodEnd().plusDays(1).atStartOfDay(),c.periodStart().atStartOfDay()));
 return ReportSectionResult.events(s,data,rows.size(),"HealthDailySummaryService; persisted health facts");}
}
