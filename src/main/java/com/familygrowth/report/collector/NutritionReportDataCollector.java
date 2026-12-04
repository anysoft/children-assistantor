package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.nutrition.service.NutritionCalculationService;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class NutritionReportDataCollector implements ReportDataCollector {
 private final NutritionCalculationService service;
 public Set<Section> sections(){return Set.of(Section.NUTRITION,Section.MEALS);}
 public ReportSectionResult collect(ReportContext c,Section s){var data=service.range(c.childId(),c.periodStart(),c.periodEnd());int valid=(int)data.days().stream().filter(d->d.recordingComplete()).count();return ReportSectionResult.days(s,data,valid,c.days(),"NutritionCalculationService.range/summarize");}
}
