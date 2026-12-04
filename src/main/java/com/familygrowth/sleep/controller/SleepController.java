package com.familygrowth.sleep.controller;
import com.familygrowth.common.api.*;
import com.familygrowth.sleep.dto.*;
import com.familygrowth.sleep.entity.*;
import com.familygrowth.sleep.enums.*;
import com.familygrowth.sleep.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController @RequiredArgsConstructor
public class SleepController {
 private final SleepSessionService service;
 private final SleepTargetService targets;
 private final SleepTrendService trends;
 @GetMapping("/api/v1/sleep-standards")public ApiResponse<java.util.List<SleepReferenceStandard>> standards(){return ApiResponse.success(targets.standards());}
 @GetMapping("/api/v1/children/{childId}/sleep/reference")public ApiResponse<com.familygrowth.sleep.reference.SleepReferenceProvider.Reference> reference(@PathVariable long childId,@RequestParam(required=false)LocalDate date,@RequestParam(defaultValue="AASM")String standardCode){return ApiResponse.success(targets.reference(childId,date,standardCode));}
 @GetMapping("/api/v1/children/{childId}/sleep/trend")public ApiResponse<SleepTrendService.Trend> trend(@PathVariable long childId,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@RequestParam(defaultValue="7d")String period){return ApiResponse.success(trends.trend(childId,from,to,period));}
 @GetMapping("/api/v1/children/{childId}/sleep-targets")public ApiResponse<java.util.List<SleepTarget>> targets(@PathVariable long childId){return ApiResponse.success(targets.list(childId));}
 @PostMapping("/api/v1/children/{childId}/sleep-targets")public ApiResponse<SleepTarget> createTarget(@PathVariable long childId,@Valid @RequestBody SleepTargetRequest r){return ApiResponse.success(targets.create(childId,r));}
 @PutMapping("/api/v1/sleep-targets/{id}")public ApiResponse<SleepTarget> updateTarget(@PathVariable long id,@Valid @RequestBody SleepTargetRequest r){return ApiResponse.success(targets.update(id,r));}
 @DeleteMapping("/api/v1/sleep-targets/{id}")public ApiResponse<Void> deleteTarget(@PathVariable long id){targets.delete(id);return ApiResponse.success();}
 @PostMapping({"/api/v1/children/{childId}/sleep-sessions","/api/v1/children/{childId}/sleep-sessions/quick"})
 public ApiResponse<SleepSessionService.Detail> create(@PathVariable long childId,@Valid @RequestBody SleepSessionRequest r){return ApiResponse.success(service.create(childId,r));}
 @PutMapping("/api/v1/sleep-sessions/{id}")public ApiResponse<SleepSessionService.Detail> update(@PathVariable long id,@Valid @RequestBody SleepSessionRequest r){return ApiResponse.success(service.update(id,r));}
 @DeleteMapping("/api/v1/sleep-sessions/{id}")public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
 @GetMapping("/api/v1/sleep-sessions/{id}")public ApiResponse<SleepSessionService.Detail> get(@PathVariable long id){return ApiResponse.success(service.get(id));}
 @PostMapping("/api/v1/sleep-sessions/{id}/recalculate")public ApiResponse<SleepSessionService.Detail> recalculate(@PathVariable long id){return ApiResponse.success(service.recalculate(id));}
 @GetMapping("/api/v1/children/{childId}/sleep-sessions")public ApiResponse<PageResponse<SleepSession>> list(@PathVariable long childId,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,@RequestParam(required=false) SleepType sleepType,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(service.list(childId,from,to,sleepType,page,size));}
 @PostMapping("/api/v1/sleep-sessions/{sessionId}/awakenings")public ApiResponse<SleepSessionService.Detail> addAwakening(@PathVariable long sessionId,@Valid @RequestBody SleepAwakeningRequest r){return ApiResponse.success(service.addAwakening(sessionId,r));}
 @PutMapping("/api/v1/sleep-awakenings/{id}")public ApiResponse<SleepSessionService.Detail> updateAwakening(@PathVariable long id,@Valid @RequestBody SleepAwakeningRequest r){return ApiResponse.success(service.updateAwakening(id,r));}
 @DeleteMapping("/api/v1/sleep-awakenings/{id}")public ApiResponse<SleepSessionService.Detail> deleteAwakening(@PathVariable long id){return ApiResponse.success(service.deleteAwakening(id));}
 @GetMapping("/api/v1/children/{childId}/sleep/today")public ApiResponse<SleepSessionService.DayView> today(@PathVariable long childId){return ApiResponse.success(service.day(childId,null));}
 @GetMapping("/api/v1/children/{childId}/sleep/{date}")public ApiResponse<SleepSessionService.DayView> day(@PathVariable long childId,@PathVariable LocalDate date){return ApiResponse.success(service.day(childId,date));}
 @PreAuthorize("hasAuthority('CHILD_READ')") @GetMapping("/api/v1/admin/sleep-records")
 public ApiResponse<PageResponse<SleepSession>> admin(@RequestParam long childId,@RequestParam(required=false)LocalDate from,@RequestParam(required=false)LocalDate to,@RequestParam(required=false)SleepType sleepType,@RequestParam(defaultValue="1")long page,@RequestParam(defaultValue="20")long size){return ApiResponse.success(service.adminList(childId,from,to,sleepType,page,size));}
}
