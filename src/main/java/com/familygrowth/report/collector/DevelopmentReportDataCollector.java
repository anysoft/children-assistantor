package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.development.service.*;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class DevelopmentReportDataCollector implements ReportDataCollector {
 private final DevelopmentRecordService records;private final DevelopmentSummaryService summary;
 public Set<Section> sections(){return Set.of(Section.DEVELOPMENT,Section.BEHAVIOR,Section.LEARNING);}
 public ReportSectionResult collect(ReportContext c,Section s){Map<String,Object> data=new LinkedHashMap<>();var types=s==Section.BEHAVIOR?List.of(DevelopmentResource.BEHAVIOR,DevelopmentResource.EMOTION,DevelopmentResource.SOCIAL):s==Section.LEARNING?List.of(DevelopmentResource.LEARNING,DevelopmentResource.SUBJECT_PROGRESS,DevelopmentResource.SCHOOL_ADAPTATION):List.of(DevelopmentResource.MILESTONE,DevelopmentResource.INTEREST,DevelopmentResource.ASSESSMENT);
 for(var type:types)data.put(type.name(),records.list(type,c.childId(),c.periodStart(),c.periodEnd(),null));
 int count=data.values().stream().mapToInt(v->((List<?>)v).size()).sum();if(s==Section.DEVELOPMENT)data.put("milestoneReferenceAtPeriodEnd",summary.milestones(c.childId(),c.periodEnd(),null,null));
 return ReportSectionResult.events(s,data,count,"DevelopmentRecordService/DevelopmentSummaryService");}
}
