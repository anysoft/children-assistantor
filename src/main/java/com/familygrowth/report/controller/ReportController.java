package com.familygrowth.report.controller;
import com.familygrowth.report.service.*;import com.familygrowth.report.dto.ReportRequests.*;import com.familygrowth.common.api.ApiResponse;
import jakarta.validation.Valid;import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequiredArgsConstructor public class ReportController {
 private final ReportService service;private final ReportSettingService settings;
 @PostMapping("/api/v1/children/{childId}/reports") public ApiResponse<Map<String,Object>> create(@PathVariable long childId,@Valid @RequestBody Generate r){return ApiResponse.success(service.create(childId,r));}
 @GetMapping("/api/v1/children/{childId}/reports") public ApiResponse<List<Map<String,Object>>> list(@PathVariable long childId){return ApiResponse.success(service.list(childId));}
 @GetMapping("/api/v1/reports/{id}") public ApiResponse<Map<String,Object>> detail(@PathVariable long id){return ApiResponse.success(service.detail(id));}
 @GetMapping("/api/v1/reports/{id}/status") public ApiResponse<Map<String,Object>> status(@PathVariable long id){return ApiResponse.success(service.metadata(service.required(id)));}
 @PostMapping("/api/v1/reports/{id}/regenerate") public ApiResponse<Map<String,Object>> regenerate(@PathVariable long id){return ApiResponse.success(service.regenerate(id));}
 @DeleteMapping("/api/v1/reports/{id}") public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
 @GetMapping("/api/v1/children/{childId}/report-settings") public ApiResponse<Map<String,Object>> settings(@PathVariable long childId){return ApiResponse.success(settings.get(childId));}
 @PutMapping("/api/v1/children/{childId}/report-settings") public ApiResponse<Map<String,Object>> settings(@PathVariable long childId,@Valid @RequestBody Setting r){return ApiResponse.success(settings.save(childId,r));}
}
