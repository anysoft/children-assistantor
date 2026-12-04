package com.familygrowth.report.controller;
import com.familygrowth.report.service.LongitudinalRecordService;import com.familygrowth.report.domain.ReportTypes.Section;import com.familygrowth.daily.entity.ChildTimelineEvent;import com.familygrowth.common.api.ApiResponse;
import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;import java.time.*;import java.util.*;
@RestController @RequiredArgsConstructor public class LongitudinalRecordController {
 private final LongitudinalRecordService service;
 @GetMapping("/api/v1/children/{childId}/longitudinal-record") public ApiResponse<List<ChildTimelineEvent>> list(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(required=false) Set<Section> categories){return ApiResponse.success(service.list(childId,from,to,categories));}
}
