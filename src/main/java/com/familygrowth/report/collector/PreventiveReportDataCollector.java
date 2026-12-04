package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.preventive.service.*;import com.familygrowth.report.service.ReportStore;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class PreventiveReportDataCollector implements ReportDataCollector {
 private final VisionService vision;private final DentalService dental;private final PhysicalExamService physical;private final ReportStore store;
 public Set<Section> sections(){return Set.of(Section.PREVENTIVE,Section.VISION,Section.DENTAL,Section.VACCINATION);}
 public ReportSectionResult collect(ReportContext c,Section s){Map<String,Object> data=new LinkedHashMap<>();
 if(s==Section.PREVENTIVE||s==Section.VISION)data.put("vision",vision.list(c.childId(),c.periodStart(),c.periodEnd()));
 if(s==Section.PREVENTIVE||s==Section.DENTAL)data.put("dental",dental.listVisit(c.childId(),c.periodStart(),c.periodEnd()));
 if(s==Section.PREVENTIVE)data.put("physicalExams",physical.list(c.childId(),c.periodStart(),c.periodEnd()));
 if(s==Section.PREVENTIVE||s==Section.VACCINATION)data.put("vaccinations",store.rows("SELECT * FROM child_vaccination_record WHERE child_id=? AND deleted=0 AND vaccinated_at BETWEEN ? AND ? ORDER BY vaccinated_at,id",c.childId(),c.periodStart(),c.periodEnd()));
 return ReportSectionResult.events(s,data,data.values().stream().mapToInt(v->((List<?>)v).size()).sum(),"Preventive domain services and vaccination facts");}
}
