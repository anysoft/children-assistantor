package com.familygrowth.preventive.controller;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.preventive.dto.VisionDtos.*;
import com.familygrowth.preventive.service.VisionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController @RequiredArgsConstructor
public class VisionController {
    private final VisionService service;
    @PostMapping("/api/v1/children/{childId}/vision-exams")
    public ApiResponse<Detail> create(@PathVariable long childId,@Valid @RequestBody ExamRequest r){return ApiResponse.success(service.create(childId,r));}
    @GetMapping("/api/v1/children/{childId}/vision-exams")
    public ApiResponse<List<Detail>> list(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.list(childId,from,to));}
    @GetMapping("/api/v1/children/{childId}/vision/trend")
    public ApiResponse<List<Detail>> trend(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.trend(childId,from,to));}
    @GetMapping("/api/v1/vision-exams/{id}")
    public ApiResponse<Detail> get(@PathVariable long id){return ApiResponse.success(service.get(id));}
    @PutMapping("/api/v1/vision-exams/{id}")
    public ApiResponse<Detail> update(@PathVariable long id,@Valid @RequestBody ExamRequest r){return ApiResponse.success(service.update(id,r));}
    @DeleteMapping("/api/v1/vision-exams/{id}")
    public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
    @GetMapping("/api/v1/admin/vision-exams")
    public ApiResponse<List<Detail>> adminList(@RequestParam long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.adminList(childId,from,to));}
    @GetMapping("/api/v1/admin/vision-exams/{id}")
    public ApiResponse<Detail> adminDetail(@PathVariable long id){return ApiResponse.success(service.adminDetail(id));}
}
