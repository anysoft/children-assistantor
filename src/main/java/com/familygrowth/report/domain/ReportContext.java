package com.familygrowth.report.domain;
import java.time.*;
public record ReportContext(long childId,ReportTypes.Type reportType,LocalDate periodStart,LocalDate periodEnd,ZoneId timezone,Instant generatedAt,String language,int templateVersion,Long sourceId) {
 public int days(){return (int)java.time.temporal.ChronoUnit.DAYS.between(periodStart,periodEnd)+1;}
}
