package com.familygrowth.preventive.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.preventive.dto.VisionMeasurementDtos.*;
import com.familygrowth.preventive.service.VisionMeasurementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
@RestController @RequiredArgsConstructor
public class VisionMeasurementController {
 private final VisionMeasurementService service;

 @GetMapping("/api/v1/children/{childId}/axial-lengths")
 public ApiResponse<List<Axial>> listAxial(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.listAxial(childId,from,to));}
 @PostMapping("/api/v1/children/{childId}/axial-lengths")
 public ApiResponse<Axial> createAxial(@PathVariable long childId,@Valid @RequestBody AxialRequest r){return ApiResponse.success(service.createAxial(childId,r));}
 @GetMapping("/api/v1/axial-lengths/{id}")
 public ApiResponse<Axial> getAxial(@PathVariable long id){return ApiResponse.success(service.getAxial(id));}
 @PutMapping("/api/v1/axial-lengths/{id}")
 public ApiResponse<Axial> updateAxial(@PathVariable long id,@Valid @RequestBody AxialRequest r){return ApiResponse.success(service.updateAxial(id,r));}
 @DeleteMapping("/api/v1/axial-lengths/{id}")
 public ApiResponse<Void> deleteAxial(@PathVariable long id){service.deleteAxial(id);return ApiResponse.success();}

 @GetMapping("/api/v1/children/{childId}/glasses-prescriptions")
 public ApiResponse<List<Prescription>> listPrescription(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.listPrescription(childId,from,to));}
 @PostMapping("/api/v1/children/{childId}/glasses-prescriptions")
 public ApiResponse<Prescription> createPrescription(@PathVariable long childId,@Valid @RequestBody PrescriptionRequest r){return ApiResponse.success(service.createPrescription(childId,r));}
 @GetMapping("/api/v1/glasses-prescriptions/{id}")
 public ApiResponse<Prescription> getPrescription(@PathVariable long id){return ApiResponse.success(service.getPrescription(id));}
 @PutMapping("/api/v1/glasses-prescriptions/{id}")
 public ApiResponse<Prescription> updatePrescription(@PathVariable long id,@Valid @RequestBody PrescriptionRequest r){return ApiResponse.success(service.updatePrescription(id,r));}
 @DeleteMapping("/api/v1/glasses-prescriptions/{id}")
 public ApiResponse<Void> deletePrescription(@PathVariable long id){service.deletePrescription(id);return ApiResponse.success();}
}

