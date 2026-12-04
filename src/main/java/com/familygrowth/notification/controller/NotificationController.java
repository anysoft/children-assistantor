package com.familygrowth.notification.controller;
import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.notification.service.*;
import com.familygrowth.notification.dto.NotificationDtos.*;
import com.familygrowth.notification.domain.NotificationTypes.Category;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;import java.util.*;
@RestController @RequiredArgsConstructor public class NotificationController {
 private final NotificationInboxService inbox;private final NotificationPreferenceService preferences;private final PushSubscriptionService push;
 @GetMapping("/api/v1/notifications") public ApiResponse<Map<String,Object>> list(@RequestParam(defaultValue="false") boolean unreadOnly,@RequestParam(required=false) Category category,@RequestParam(required=false) Long childId,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size){return ApiResponse.success(inbox.list(unreadOnly,category,childId,from,to,page,size));}
 @GetMapping("/api/v1/notifications/unread-count") public ApiResponse<Map<String,Object>> unread(){return ApiResponse.success(inbox.unread());}
 @GetMapping("/api/v1/notifications/{id}") public ApiResponse<Map<String,Object>> detail(@PathVariable long id){return ApiResponse.success(inbox.detail(id));}
 @PostMapping("/api/v1/notifications/{id}/read") public ApiResponse<Map<String,Object>> read(@PathVariable long id){return ApiResponse.success(inbox.read(id));}
 @PostMapping("/api/v1/notifications/read-all") public ApiResponse<Void> all(){inbox.readAll();return ApiResponse.success();}
 @PostMapping("/api/v1/notifications/read-batch") public ApiResponse<Void> batch(@Valid @RequestBody ReadBatchRequest r){inbox.readBatch(r.ids());return ApiResponse.success();}
 @PostMapping("/api/v1/notifications/{id}/acknowledge") public ApiResponse<Map<String,Object>> acknowledge(@PathVariable long id){return ApiResponse.success(inbox.acknowledge(id));}
 @GetMapping("/api/v1/notification/preferences") public ApiResponse<Map<String,Object>> preferences(){return ApiResponse.success(preferences.get());}
 @PutMapping("/api/v1/notification/settings") public ApiResponse<Void> setting(@Valid @RequestBody SettingRequest r){preferences.setting(r);return ApiResponse.success();}
 @PutMapping("/api/v1/notification/preferences/{category}") public ApiResponse<Void> preference(@PathVariable Category category,@Valid @RequestBody PreferenceRequest r){preferences.category(category,r);return ApiResponse.success();}
 @PutMapping("/api/v1/children/{childId}/notification/preferences/{category}") public ApiResponse<Void> child(@PathVariable long childId,@PathVariable Category category,@Valid @RequestBody ChildPreferenceRequest r){preferences.child(childId,category,r);return ApiResponse.success();}
 @GetMapping("/api/v1/notification/push/public-key") public ApiResponse<Map<String,Object>> key(){return ApiResponse.success(push.publicKey());}
 @GetMapping("/api/v1/notification/push/subscriptions") public ApiResponse<List<Map<String,Object>>> subscriptions(){return ApiResponse.success(push.list());}
 @PostMapping("/api/v1/notification/push/subscriptions") public ApiResponse<Map<String,Long>> subscribe(@Valid @RequestBody SubscriptionRequest r,@RequestHeader(value="User-Agent",required=false) String agent){return ApiResponse.success(Map.of("id",push.subscribe(r,agent)));}
 @DeleteMapping("/api/v1/notification/push/subscriptions/{id}") public ApiResponse<Void> remove(@PathVariable long id){push.remove(id);return ApiResponse.success();}
 @PostMapping("/api/v1/notification/push/test") public ApiResponse<Map<String,Long>> test(){return ApiResponse.success(Map.of("eventId",push.test()));}
}
