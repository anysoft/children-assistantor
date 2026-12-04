package com.familygrowth.activity.controller;

import com.familygrowth.activity.dto.ActivityTypeRequest;
import com.familygrowth.activity.entity.ActivityTypeDefinition;
import com.familygrowth.activity.service.ActivityTypeService;
import com.familygrowth.common.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequiredArgsConstructor @RequestMapping("/api/v1/admin")
public class ActivityAdminController {
    private final ActivityTypeService service;
    @PreAuthorize("hasAnyAuthority('CHILD_READ','ACTIVITY_TYPE_MANAGE')") @GetMapping("/activity-types")
    public ApiResponse<List<ActivityTypeDefinition>> types(){return ApiResponse.success(service.list());}
    @PreAuthorize("hasAuthority('ACTIVITY_TYPE_MANAGE')") @PostMapping("/activity-types")
    public ApiResponse<ActivityTypeDefinition> create(@Valid @RequestBody ActivityTypeRequest r){return ApiResponse.success(service.create(r));}
    @PreAuthorize("hasAuthority('ACTIVITY_TYPE_MANAGE')") @PutMapping("/activity-types/{id}")
    public ApiResponse<ActivityTypeDefinition> update(@PathVariable long id,@Valid @RequestBody ActivityTypeRequest r){return ApiResponse.success(service.update(id,r));}
    @PreAuthorize("hasAuthority('CHILD_READ')") @GetMapping("/activity-references")
    public ApiResponse<ActivityTypeService.ReferenceData> references(){return ApiResponse.success(service.references());}
}
