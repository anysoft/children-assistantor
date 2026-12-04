package com.familygrowth.report.dto;
import jakarta.validation.constraints.*;import java.time.*;import java.util.*;import com.familygrowth.report.domain.ReportTypes.*;
public final class ReportRequests {
 public record Generate(@NotNull Type reportType,@NotNull LocalDate periodStart,@NotNull LocalDate periodEnd,Set<Section> includeSections,Long sourceId){}
 public record Setting(boolean dailyEnabled,@NotNull LocalTime dailyGenerateTime,boolean weeklyEnabled,@Min(1) @Max(7) int weekStartDay,@Min(1) @Max(7) int weeklyGenerateDay,@NotNull LocalTime weeklyGenerateTime,boolean monthlyEnabled,@Min(1) @Max(28) int monthlyGenerateDay,@NotNull LocalTime monthlyGenerateTime,boolean annualEnabled,@Pattern(regexp="zh-CN") String preferredLocale,String timezoneOverride,boolean notificationEnabled){}
}
