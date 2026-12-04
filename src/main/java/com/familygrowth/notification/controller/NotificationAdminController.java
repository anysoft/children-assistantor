package com.familygrowth.notification.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.notification.service.NotificationAdminService;
import com.familygrowth.notification.dto.NotificationDtos.TemplateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
@RestController @RequiredArgsConstructor public class NotificationAdminController {
 private final NotificationAdminService admin;
 @GetMapping("/api/v1/admin/notifications/dashboard") public ApiResponse<Map<String,Object>> dashboard(){return ApiResponse.success(admin.dashboard());}
 @GetMapping("/api/v1/admin/notifications") public ApiResponse<List<Map<String,Object>>> search(@RequestParam(required=false) Category category,@RequestParam(required=false) Channel channel,@RequestParam(required=false) DeliveryStatus status,@RequestParam(required=false) Long userId,@RequestParam(required=false) Long childId,@RequestParam(required=false) String sourceType,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to){return ApiResponse.success(admin.search(category,channel,status,userId,childId,sourceType,from,to));}
 @GetMapping("/api/v1/admin/notifications/{id}") public ApiResponse<Map<String,Object>> detail(@PathVariable long id){return ApiResponse.success(admin.detail(id));}
 @GetMapping("/api/v1/admin/notification-templates") public ApiResponse<List<Map<String,Object>>> templates(){return ApiResponse.success(admin.templates());}
 @PostMapping("/api/v1/admin/notification-templates") public ApiResponse<Map<String,Object>> version(@Valid @RequestBody TemplateRequest r){return ApiResponse.success(admin.version(r));}
 @PostMapping("/api/v1/admin/notification-templates/{id}/disable") public ApiResponse<Void> disable(@PathVariable long id){admin.disable(id);return ApiResponse.success();}
}
