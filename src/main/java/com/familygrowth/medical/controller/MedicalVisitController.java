package com.familygrowth.medical.controller;
import com.familygrowth.common.api.*;
import com.familygrowth.medical.dto.MedicalVisitRequest;
import com.familygrowth.medical.entity.MedicalVisit;
import com.familygrowth.medical.service.MedicalVisitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.time.LocalDate;
@RestController @RequiredArgsConstructor
public class MedicalVisitController {
 private final MedicalVisitService service;
 @PostMapping("/api/v1/children/{childId}/medical-visits") public ApiResponse<MedicalVisit> create(@PathVariable long childId,@Valid @RequestBody MedicalVisitRequest request){return ApiResponse.success(service.create(childId,request));}
 @GetMapping("/api/v1/children/{childId}/medical-visits") public ApiResponse<PageResponse<MedicalVisit>> list(@PathVariable long childId,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size){return ApiResponse.success(service.list(childId,from,to,page,size));}
 @GetMapping("/api/v1/medical-visits/{id}") public ApiResponse<MedicalVisit> get(@PathVariable long id){return ApiResponse.success(service.get(id));}
 @PutMapping("/api/v1/medical-visits/{id}") public ApiResponse<MedicalVisit> update(@PathVariable long id,@Valid @RequestBody MedicalVisitRequest request){return ApiResponse.success(service.update(id,request));}
 @DeleteMapping("/api/v1/medical-visits/{id}") public ApiResponse<Void> delete(@PathVariable long id){service.delete(id);return ApiResponse.success();}
 @PreAuthorize("hasAuthority('CHILD_READ')") @GetMapping("/api/v1/admin/medical-visits") public ApiResponse<PageResponse<MedicalVisit>> admin(@RequestParam long childId,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="20") long size){return ApiResponse.success(service.adminList(childId,from,to,page,size));}
}
