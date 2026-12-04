package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.activity.service.ActivityTrendService;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class ActivityReportDataCollector implements ReportDataCollector {
 private final ActivityTrendService service;
 public Set<Section> sections(){return Set.of(Section.ACTIVITY,Section.SCREEN);}
 public ReportSectionResult collect(ReportContext c,Section s){var data=service.trend(c.childId(),c.periodStart(),c.periodEnd(),"7d");return ReportSectionResult.days(s,data,s==Section.SCREEN?data.validScreenDays():data.validActivityDays(),c.days(),"ActivityTrendService");}
}
