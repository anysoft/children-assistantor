package com.familygrowth.preventive.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.preventive.dto.PhysicalDtos.*;
import com.familygrowth.preventive.service.PhysicalExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
@RestController @RequiredArgsConstructor
public class PhysicalExamController {
 private final PhysicalExamService service;
 @PostMapping("/api/v1/children/{childId}/physical-exams")
 public ApiResponse<Detail> create(@PathVariable long childId,@Valid @RequestBody Request r){return ApiResponse.success(service.create(childId,r));}
 @GetMapping("/api/v1/children/{childId}/physical-exams")
 public ApiResponse<List<Exam>> list(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.list(childId,from,to));}
 @GetMapping("/api/v1/physical-exams/{id}")
 public ApiResponse<Detail> get(@PathVariable long id){return ApiResponse.success(service.get(id));}
 @PutMapping("/api/v1/physical-exams/{id}")
 public ApiResponse<Detail> update(@PathVariable long id,@Valid @RequestBody Request r){return ApiResponse.success(service.update(id,r));}
 @DeleteMapping("/api/v1/physical-exams/{id}")
 public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
 @PostMapping("/api/v1/physical-exams/{id}/metrics")
 public ApiResponse<List<Metric>> metric(@PathVariable long id,@Valid @RequestBody MetricRequest r){return ApiResponse.success(service.saveMetric(id,r));}
 @GetMapping("/api/v1/children/{childId}/physical-exam-metric-definitions")
 public ApiResponse<List<Definition>> definitions(@PathVariable long childId){return ApiResponse.success(service.definitions(childId));}
 @GetMapping("/api/v1/admin/physical-exams")
 public ApiResponse<List<Exam>> admin(@RequestParam long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.adminList(childId,from,to));}
 @GetMapping("/api/v1/admin/physical-exam-metric-definitions")
 public ApiResponse<List<Definition>> adminDefinitions(){return ApiResponse.success(service.adminDefinitions());}
 @PostMapping("/api/v1/admin/physical-exam-metric-definitions")
 public ApiResponse<Definition> createDefinition(@Valid @RequestBody DefinitionRequest r){return ApiResponse.success(service.createDefinition(r));}
}
