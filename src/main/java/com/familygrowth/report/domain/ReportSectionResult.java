package com.familygrowth.report.domain;
import java.util.*;
import static com.familygrowth.report.domain.ReportTypes.*;
public record ReportSectionResult(Section sectionType,Object structuredData,Map<String,Object> summaryFacts,Integer recordedDays,Integer expectedDays,Quality quality,List<String> warnings,Map<String,Object> sourceMetadata) {
 public static ReportSectionResult days(Section type,Object data,int valid,int expected,String service){return new ReportSectionResult(type,data,Map.of("sampleCount",valid),valid,expected,Quality.UNKNOWN,List.of(),Map.of("service",service,"coverageBasis","RECORDED_DAYS","qualityBasis","SOURCE_RECORD_METADATA; NO_INFERRED_PROVENANCE"));}
 public static ReportSectionResult events(Section type,Object data,int count,String service){return new ReportSectionResult(type,data,Map.of("sampleCount",count),null,null,Quality.UNKNOWN,List.of(),Map.of("service",service,"coverageBasis","EVENTS_NOT_DAILY_EXPECTATION"));}
 public static ReportSectionResult unavailable(Section type){return new ReportSectionResult(type,Map.of(),Map.of("sampleCount",0),null,null,Quality.UNKNOWN,List.of("DOMAIN_NOT_AVAILABLE"),Map.of("availability","NOT_IMPLEMENTED"));}
}
