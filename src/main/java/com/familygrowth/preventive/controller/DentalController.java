package com.familygrowth.preventive.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.preventive.dto.DentalDtos.*;
import com.familygrowth.preventive.service.DentalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
@RestController @RequiredArgsConstructor
public class DentalController {
 private final DentalService service;
 @GetMapping("/api/v1/children/{childId}/dental-chart")
 public ApiResponse<Chart> chart(@PathVariable long childId){return ApiResponse.success(service.chart(childId));}
 @GetMapping("/api/v1/admin/tooth-definitions")
 public ApiResponse<List<Tooth>> definitions(){return ApiResponse.success(service.adminDefinitions());}

 @GetMapping("/api/v1/children/{childId}/dental-visits")
 public ApiResponse<List<Visit>> listVisit(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.listVisit(childId,from,to));}
 @PostMapping("/api/v1/children/{childId}/dental-visits")
 public ApiResponse<Visit> createVisit(@PathVariable long childId,@Valid @RequestBody VisitRequest r){return ApiResponse.success(service.createVisit(childId,r));}
 @GetMapping("/api/v1/dental-visits/{id}")
 public ApiResponse<Visit> getVisit(@PathVariable long id){return ApiResponse.success(service.getVisit(id));}
 @PutMapping("/api/v1/dental-visits/{id}")
 public ApiResponse<Visit> updateVisit(@PathVariable long id,@Valid @RequestBody VisitRequest r){return ApiResponse.success(service.updateVisit(id,r));}
 @DeleteMapping("/api/v1/dental-visits/{id}")
 public ApiResponse<Void> deleteVisit(@PathVariable long id){service.deleteVisit(id);return ApiResponse.success();}
 @GetMapping("/api/v1/admin/dental-visits")
 public ApiResponse<List<Visit>> adminVisit(@RequestParam long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.adminVisit(childId,from,to));}

 @GetMapping("/api/v1/children/{childId}/tooth-events")
 public ApiResponse<List<Event>> listEvent(@PathVariable long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.listEvent(childId,from,to));}
 @PostMapping("/api/v1/children/{childId}/tooth-events")
 public ApiResponse<Event> createEvent(@PathVariable long childId,@Valid @RequestBody EventRequest r){return ApiResponse.success(service.createEvent(childId,r));}
 @GetMapping("/api/v1/tooth-events/{id}")
 public ApiResponse<Event> getEvent(@PathVariable long id){return ApiResponse.success(service.getEvent(id));}
 @PutMapping("/api/v1/tooth-events/{id}")
 public ApiResponse<Event> updateEvent(@PathVariable long id,@Valid @RequestBody EventRequest r){return ApiResponse.success(service.updateEvent(id,r));}
 @DeleteMapping("/api/v1/tooth-events/{id}")
 public ApiResponse<Void> deleteEvent(@PathVariable long id){service.deleteEvent(id);return ApiResponse.success();}
 @GetMapping("/api/v1/admin/tooth-events")
 public ApiResponse<List<Event>> adminEvent(@RequestParam long childId,@RequestParam LocalDate from,@RequestParam LocalDate to){return ApiResponse.success(service.adminEvent(childId,from,to));}
}

