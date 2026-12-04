package com.familygrowth.report.controller;
import com.familygrowth.report.service.ReportAdminService;import com.familygrowth.common.api.ApiResponse;import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequiredArgsConstructor public class ReportAdminController {
 private final ReportAdminService service;
 @GetMapping("/api/v1/admin/reports") public ApiResponse<Map<String,Object>> list(){return ApiResponse.success(service.overview());}
 @GetMapping("/api/v1/admin/reports/{id}") public ApiResponse<Map<String,Object>> detail(@PathVariable long id){return ApiResponse.success(service.detail(id));}
 @GetMapping("/api/v1/admin/report-templates") public ApiResponse<List<Map<String,Object>>> templates(){return ApiResponse.success(service.templates());}
 @PutMapping("/api/v1/admin/report-templates/{id}/enabled") public ApiResponse<Void> enabled(@PathVariable long id,@RequestParam boolean enabled){service.enabled(id,enabled);return ApiResponse.success();}
 @PostMapping("/api/v1/admin/report-templates/{id}/versions") public ApiResponse<Map<String,Object>> version(@PathVariable long id){return ApiResponse.success(service.version(id));}
}
