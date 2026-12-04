package com.familygrowth.health.controller;

import com.familygrowth.common.api.*;
import com.familygrowth.health.dto.TemperatureRequest;
import com.familygrowth.health.entity.TemperatureRecord;
import com.familygrowth.health.service.TemperatureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequiredArgsConstructor
public class TemperatureController {
    private final TemperatureService service;
    @PostMapping("/api/v1/children/{childId}/temperatures")
    public ApiResponse<TemperatureRecord> create(@PathVariable long childId,@Valid @RequestBody TemperatureRequest request){return ApiResponse.success(service.create(childId,request));}
    @GetMapping("/api/v1/children/{childId}/temperatures")
    public ApiResponse<PageResponse<TemperatureRecord>> list(@PathVariable long childId,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size){return ApiResponse.success(service.list(childId,from,to,page,size));}
    @GetMapping("/api/v1/temperatures/{id}")
    public ApiResponse<TemperatureRecord> get(@PathVariable long id){return ApiResponse.success(service.get(id));}
    @PutMapping("/api/v1/temperatures/{id}")
    public ApiResponse<TemperatureRecord> update(@PathVariable long id,@Valid @RequestBody TemperatureRequest request){return ApiResponse.success(service.update(id,request));}
    @DeleteMapping("/api/v1/temperatures/{id}")
    public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
}
