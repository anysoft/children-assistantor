package com.familygrowth.pickup.controller;
import com.familygrowth.common.api.ApiResponse;import com.familygrowth.pickup.dto.*;import com.familygrowth.pickup.entity.*;import com.familygrowth.pickup.service.PickupService;import io.swagger.v3.oas.annotations.*;import io.swagger.v3.oas.annotations.tags.Tag;import jakarta.validation.Valid;import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;import java.util.*;
@Tag(name="Pickup") @RestController @RequiredArgsConstructor public class PickupController {
 private final PickupService service;
 @Operation(summary="创建接送计划") @PostMapping("/api/v1/pickup-plans") public ApiResponse<PickupPlan> create(@Valid @RequestBody PickupPlanRequest r){return ApiResponse.success(service.create(r));}
 @Operation(summary="修改接送计划") @PutMapping("/api/v1/pickup-plans/{id}") public ApiResponse<PickupPlan> update(@PathVariable long id,@Valid @RequestBody PickupPlanRequest r){return ApiResponse.success(service.update(id,r));}
 @Operation(summary="删除接送计划") @DeleteMapping("/api/v1/pickup-plans/{id}") public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
 @Operation(summary="儿童接送计划") @GetMapping("/api/v1/children/{childId}/pickup-plans") public ApiResponse<List<PickupPlan>> plans(@PathVariable long childId){return ApiResponse.success(service.plans(childId));}
 @GetMapping("/api/v1/children/{childId}/pickup-plans/upcoming") public ApiResponse<List<PickupService.PickupDay>> upcoming(@PathVariable long childId){return ApiResponse.success(service.upcoming(childId));}
 @Operation(summary="生成并查询今日接送") @GetMapping("/api/v1/children/{childId}/pickups/today") public ApiResponse<List<PickupRecord>> today(@PathVariable long childId){return ApiResponse.success(service.today(childId));}
 @Operation(summary="确认已接到") @PostMapping("/api/v1/pickup-records/{id}/confirm") public ApiResponse<PickupRecord> confirm(@PathVariable long id){return ApiResponse.success(service.confirm(id));}
 @Operation(summary="更新接送进度") @PostMapping("/api/v1/pickup-records/{id}/status") public ApiResponse<PickupRecord> status(@PathVariable long id,@Valid @RequestBody PickupStatusRequest r){return ApiResponse.success(service.updateStatus(id,r.status()));}
}
