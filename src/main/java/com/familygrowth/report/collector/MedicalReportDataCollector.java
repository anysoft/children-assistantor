package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.medical.service.MedicalVisitService;import com.familygrowth.medical.entity.MedicalVisit;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class MedicalReportDataCollector implements ReportDataCollector {
 private final MedicalVisitService service;
 public Set<Section> sections(){return Set.of(Section.MEDICAL,Section.MEDICATION);}
 public ReportSectionResult collect(ReportContext c,Section s){if(s==Section.MEDICATION)return ReportSectionResult.unavailable(s);List<MedicalVisit> rows=new ArrayList<>();
 if(c.reportType()==Type.MEDICAL_VISIT){var r=service.get(c.sourceId());if(!r.getChildId().equals(c.childId()))throw new com.familygrowth.common.exception.ForbiddenException("就医报告不能跨儿童");rows.add(r);}
 else for(int page=1;;page++){var p=service.list(c.childId(),c.periodStart(),c.periodEnd(),page,100);rows.addAll(p.records().stream().filter(r->c.reportType()!=Type.HEALTH_EPISODE||Objects.equals(r.getHealthEpisodeId(),c.sourceId())).toList());if(page>=p.pages())break;}
 return new ReportSectionResult(s,Map.of("visits",rows),Map.of("sampleCount",rows.size()),null,null,Quality.USER_REPORTED,List.of("DIAGNOSIS_MEDICATION_LAB_FOLLOWUP_WORKFLOWS_NOT_AVAILABLE"),Map.of("service","MedicalVisitService"));}
}
