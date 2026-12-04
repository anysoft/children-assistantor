package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;import com.familygrowth.growth.service.*;import com.familygrowth.growth.entity.GrowthRecord;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import java.util.*;import static com.familygrowth.report.domain.ReportTypes.*;
@Component @RequiredArgsConstructor public class GrowthReportDataCollector implements ReportDataCollector {
 private final GrowthRecordService records;private final GrowthTrendService trends;
 public Set<Section> sections(){return Set.of(Section.GROWTH);}
 public ReportSectionResult collect(ReportContext c,Section s){List<GrowthRecord> rows=new ArrayList<>();for(int page=1;;page++){var p=records.list(c.childId(),c.periodStart(),c.periodEnd(),page,100);rows.addAll(p.records());if(page>=p.pages())break;}Map<String,Object> data=new LinkedHashMap<>();data.put("records",rows);data.put("trend",trends.calculate(rows));data.put("periodChange",trends.rangeChange(rows));return ReportSectionResult.events(s,data,rows.size(),"GrowthRecordService/GrowthTrendService");}
}
