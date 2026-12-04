package com.familygrowth.activity.controller;

import com.familygrowth.activity.dto.ActivityTargetRequest;
import com.familygrowth.activity.entity.ActivityTarget;
import com.familygrowth.activity.reference.ActivityReferenceProvider;
import com.familygrowth.activity.service.ActivityTargetService;
import com.familygrowth.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class ActivityTargetController {
    private final ActivityTargetService service;

    @GetMapping("/api/v1/children/{childId}/activity/reference")
    public ApiResponse<ActivityReferenceProvider.Reference> reference(@PathVariable long childId,
            @RequestParam(required = false) LocalDate date, @RequestParam(defaultValue = "WHO") String standardCode) {
        return ApiResponse.success(service.reference(childId, date, standardCode));
    }

    @GetMapping("/api/v1/children/{childId}/activity-targets")
    public ApiResponse<List<ActivityTarget>> list(@PathVariable long childId) { return ApiResponse.success(service.list(childId)); }

    @PostMapping("/api/v1/children/{childId}/activity-targets")
    public ApiResponse<ActivityTarget> create(@PathVariable long childId, @Valid @RequestBody ActivityTargetRequest request) {
        return ApiResponse.success(service.create(childId, request));
    }

    @PutMapping("/api/v1/activity-targets/{id}")
    public ApiResponse<ActivityTarget> update(@PathVariable long id, @Valid @RequestBody ActivityTargetRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @DeleteMapping("/api/v1/activity-targets/{id}")
    public ApiResponse<Void> delete(@PathVariable long id) { service.delete(id); return ApiResponse.success(); }
}
