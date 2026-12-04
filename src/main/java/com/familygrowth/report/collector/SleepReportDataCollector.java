package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.sleep.service.SleepTrendService;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class SleepReportDataCollector implements ReportDataCollector {
 private final SleepTrendService service;
 public Set<Section> sections(){return Set.of(Section.SLEEP);}
 public ReportSectionResult collect(ReportContext c,Section s){var data=service.trend(c.childId(),c.periodStart(),c.periodEnd(),"7d");return ReportSectionResult.days(s,data,data.validDays(),c.days(),"SleepTrendService");}
}
