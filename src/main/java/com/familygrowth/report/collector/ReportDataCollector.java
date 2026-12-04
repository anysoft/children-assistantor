package com.familygrowth.report.collector;
import com.familygrowth.report.domain.*;
import java.util.Set;
public interface ReportDataCollector {
 Set<ReportTypes.Section> sections();
 ReportSectionResult collect(ReportContext context,ReportTypes.Section section);
}
