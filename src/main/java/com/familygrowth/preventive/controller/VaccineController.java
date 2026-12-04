package com.familygrowth.preventive.controller;

import com.familygrowth.common.api.*;
import com.familygrowth.preventive.dto.VaccineDtos.*;
import com.familygrowth.preventive.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequiredArgsConstructor
public class VaccineController {
    private final VaccineService service;
    @GetMapping("/api/v1/children/{childId}/vaccine-definitions")
    public ApiResponse<List<Definition>> definitions(@PathVariable long childId) { return ApiResponse.success(service.definitions(childId)); }
    @GetMapping("/api/v1/children/{childId}/vaccination-standards")
    public ApiResponse<List<StandardRow>> standards(@PathVariable long childId) { return ApiResponse.success(service.standards(childId)); }
    @GetMapping("/api/v1/children/{childId}/vaccination-standards/{standardId}/entries")
    public ApiResponse<List<EntryRow>> entries(@PathVariable long childId, @PathVariable long standardId) { return ApiResponse.success(service.entries(childId, standardId)); }
    @GetMapping("/api/v1/children/{childId}/vaccination-setting")
    public ApiResponse<Setting> setting(@PathVariable long childId) { return ApiResponse.success(service.setting(childId)); }
    @PutMapping("/api/v1/children/{childId}/vaccination-setting")
    public ApiResponse<Setting> setting(@PathVariable long childId, @Valid @RequestBody SettingRequest r) { return ApiResponse.success(service.saveSetting(childId, r)); }
    @GetMapping("/api/v1/children/{childId}/vaccination-schedule")
    public ApiResponse<VaccinationScheduleService.Result> schedule(@PathVariable long childId) { return ApiResponse.success(service.schedule(childId)); }
    @GetMapping("/api/v1/children/{childId}/vaccinations")
    public ApiResponse<PageResponse<VaccinationRow>> records(@PathVariable long childId, @RequestParam(defaultValue="1") long page, @RequestParam(defaultValue="20") long size) { return ApiResponse.success(service.list(childId, page, size)); }
    @PostMapping("/api/v1/children/{childId}/vaccinations")
    public ApiResponse<VaccinationRow> create(@PathVariable long childId, @Valid @RequestBody VaccinationRequest r) { return ApiResponse.success(service.create(childId, r)); }
    @GetMapping("/api/v1/vaccinations/{id}")
    public ApiResponse<VaccinationRow> get(@PathVariable long id) { return ApiResponse.success(service.get(id)); }
    @PutMapping("/api/v1/vaccinations/{id}")
    public ApiResponse<VaccinationRow> update(@PathVariable long id, @Valid @RequestBody VaccinationRequest r) { return ApiResponse.success(service.update(id, r)); }
    @DeleteMapping("/api/v1/vaccinations/{id}")
    public ApiResponse<Void> delete(@PathVariable long id) { service.delete(id); return ApiResponse.success(); }
    @GetMapping("/api/v1/admin/vaccine-definitions")
    public ApiResponse<List<Definition>> adminDefinitions() { return ApiResponse.success(service.adminDefinitions()); }
    @PostMapping("/api/v1/admin/vaccine-definitions")
    public ApiResponse<Definition> definition(@Valid @RequestBody DefinitionRequest r) { return ApiResponse.success(service.createDefinition(r)); }
    @GetMapping("/api/v1/admin/vaccination-standards")
    public ApiResponse<List<StandardRow>> adminStandards() { return ApiResponse.success(service.adminStandards()); }
    @PostMapping("/api/v1/admin/vaccination-standards/import")
    public ApiResponse<StandardRow> importStandard(@Valid @RequestBody ImportRequest r) { return ApiResponse.success(service.importStandard(r)); }
    @GetMapping("/api/v1/admin/vaccination-standards/{id}/entries")
    public ApiResponse<List<EntryRow>> adminEntries(@PathVariable long id) { return ApiResponse.success(service.adminEntries(id)); }
    @GetMapping("/api/v1/admin/vaccinations")
    public ApiResponse<PageResponse<VaccinationRow>> adminRecords(@RequestParam long childId, @RequestParam(defaultValue="1") long page, @RequestParam(defaultValue="20") long size) { return ApiResponse.success(service.adminRecords(childId, page, size)); }
}
