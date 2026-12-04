package com.familygrowth.health.controller;

import com.familygrowth.common.api.*;
import com.familygrowth.health.dto.*;
import com.familygrowth.health.entity.*;
import com.familygrowth.health.enums.*;
import com.familygrowth.health.service.SymptomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class SymptomController {
    private final SymptomService service;
    @GetMapping("/api/v1/children/{childId}/symptom-definitions")
    public ApiResponse<List<SymptomDefinition>> definitions(@PathVariable long childId){return ApiResponse.success(service.definitions(childId));}
    @PostMapping("/api/v1/children/{childId}/symptoms")
    public ApiResponse<SymptomRecord> create(@PathVariable long childId,@Valid @RequestBody SymptomRequest request){return ApiResponse.success(service.create(childId,request));}
    @PutMapping("/api/v1/symptoms/{id}")
    public ApiResponse<SymptomRecord> update(@PathVariable long id,@Valid @RequestBody SymptomRequest request){return ApiResponse.success(service.update(id,request));}
    @GetMapping("/api/v1/symptoms/{id}")
    public ApiResponse<SymptomRecord> get(@PathVariable long id){return ApiResponse.success(service.get(id));}
    @DeleteMapping("/api/v1/symptoms/{id}")
    public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
    @GetMapping("/api/v1/children/{childId}/symptoms")
    public ApiResponse<PageResponse<SymptomRecord>> list(@PathVariable long childId,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,
            @RequestParam(required=false) String symptomCode,@RequestParam(required=false) SymptomStatus status,@RequestParam(required=false) HealthSeverity severity,
            @RequestParam(required=false) Long episodeId,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size){return ApiResponse.success(service.list(childId,from,to,symptomCode,status,severity,episodeId,page,size));}
    @PostMapping("/api/v1/symptoms/{id}/observations")
    public ApiResponse<SymptomObservation> observe(@PathVariable long id,@Valid @RequestBody SymptomObservationRequest request){return ApiResponse.success(service.observe(id,request));}
    @GetMapping("/api/v1/symptoms/{id}/observations")
    public ApiResponse<List<SymptomObservation>> observations(@PathVariable long id){return ApiResponse.success(service.observations(id));}
    @PostMapping("/api/v1/symptoms/{id}/resolve")
    public ApiResponse<SymptomRecord> resolve(@PathVariable long id,@Valid @RequestBody SymptomResolveRequest request){return ApiResponse.success(service.resolve(id,request));}
}
