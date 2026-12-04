package com.familygrowth.notification.dto;
import jakarta.validation.constraints.*;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
public final class NotificationDtos {
 private NotificationDtos(){}
 public record SettingRequest(boolean notificationsEnabled,boolean webPushEnabled,boolean quietHoursEnabled,LocalTime quietStartTime,LocalTime quietEndTime,@Size(max=64) String timezone,boolean criticalOverrideEnabled,boolean warningDuringQuiet){}
 public record PreferenceRequest(boolean inAppEnabled,boolean webPushEnabled,Boolean quietHoursEnabled,LocalTime quietStartTime,LocalTime quietEndTime,@Size(max=64) String timezone,@NotNull Level minimumLevel){}
 public record ChildPreferenceRequest(boolean enabled,Boolean webPushEnabled,Level minimumLevel){}
 public record SubscriptionRequest(@NotBlank @Size(max=2048) String endpoint,@NotBlank @Size(max=128) String p256dh,@NotBlank @Size(max=64) String auth,@Size(max=100) String deviceName,@Size(max=100) String browserName,@Size(max=100) String platformName){@Override public String toString(){return "SubscriptionRequest[redacted]";}}
 public record ReadBatchRequest(@NotEmpty @Size(max=100) List<@NotNull @Positive Long> ids){}
 public record TemplateRequest(@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{0,99}") String templateCode,@NotNull Category category,Channel channel,@NotBlank @Size(max=300) String titleTemplate,@NotBlank @Size(max=4000) String bodyTemplate,Action actionType,@NotNull Privacy privacyLevel,@NotBlank @Pattern(regexp="zh-CN|en-US") String locale,boolean enabled){}
}
