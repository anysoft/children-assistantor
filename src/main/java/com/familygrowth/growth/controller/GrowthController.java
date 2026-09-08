package com.familygrowth.growth.controller;
import com.familygrowth.common.api.*;
import com.familygrowth.children.enums.Gender;
import com.familygrowth.growth.dto.*;
import com.familygrowth.growth.entity.*;
import com.familygrowth.growth.enums.*;
import com.familygrowth.growth.service.*;
import com.familygrowth.growth.standard.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.time.LocalDate;
import java.util.List;
@RestController @RequiredArgsConstructor
public class GrowthController {
 private final GrowthRecordService records;private final GrowthStandardService standards;
 @PostMapping("/api/v1/children/{childId}/growth-records")public ApiResponse<GrowthRecord> create(@PathVariable long childId,@Valid @RequestBody GrowthRecordRequest r){return ApiResponse.success(records.create(childId,r));}
 @PutMapping("/api/v1/growth-records/{id}")public ApiResponse<GrowthRecord> update(@PathVariable long id,@Valid @RequestBody GrowthRecordRequest r){return ApiResponse.success(records.update(id,r));}
 @DeleteMapping("/api/v1/growth-records/{id}")public ApiResponse<Void> delete(@PathVariable long id){records.delete(id);return ApiResponse.success();}
 @GetMapping("/api/v1/growth-records/{id}")public ApiResponse<GrowthRecord> get(@PathVariable long id){return ApiResponse.success(records.get(id));}
 @GetMapping("/api/v1/children/{childId}/growth-records")public ApiResponse<PageResponse<GrowthRecord>> list(@PathVariable long childId,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(records.list(childId,from,to,page,size));}
 @GetMapping("/api/v1/growth-records/{id}/analysis")public ApiResponse<GrowthAnalysis> analysis(@PathVariable long id,@RequestParam(required=false)GrowthStandardCode standardCode){return ApiResponse.success(records.analysis(id,standardCode));}
 @GetMapping("/api/v1/children/{childId}/growth/summary")public ApiResponse<GrowthRecordService.Summary> summary(@PathVariable long childId,@RequestParam(required=false)GrowthStandardCode standardCode){return ApiResponse.success(records.summary(childId,standardCode));}
 @GetMapping("/api/v1/children/{childId}/growth/trend")public ApiResponse<List<GrowthRecordService.Point>> trend(@PathVariable long childId,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@RequestParam(required=false)GrowthStandardCode standardCode){return ApiResponse.success(records.trend(childId,from,to,standardCode));}
 @GetMapping("/api/v1/growth-standards")public ApiResponse<List<GrowthStandardMetadata>> standards(){return ApiResponse.success(standards.standards());}
 @GetMapping("/api/v1/growth-standards/{code}/curve")public ApiResponse<List<GrowthCurvePoint>> curve(@PathVariable GrowthStandardCode code,@RequestParam Gender gender,@RequestParam GrowthMetric metric,@RequestParam(defaultValue="0")int ageFromMonths,@RequestParam(defaultValue="216")int ageToMonths){return ApiResponse.success(standards.curve(code,gender,metric,ageFromMonths,ageToMonths));}
 @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','SYSTEM_ADMIN','AUDITOR')")
 @GetMapping("/api/v1/admin/growth-records")public ApiResponse<PageResponse<GrowthRecord>> adminList(@RequestParam long childId,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(records.adminList(childId,from,to,page,size));}
 @PreAuthorize("hasAnyAuthority('SUPER_ADMIN','SYSTEM_ADMIN','AUDITOR')")
 @GetMapping("/api/v1/admin/growth-records/{id}/analysis")public ApiResponse<GrowthAnalysis> adminAnalysis(@PathVariable long id,@RequestParam(required=false)GrowthStandardCode standardCode){return ApiResponse.success(records.adminAnalysis(id,standardCode));}
}
