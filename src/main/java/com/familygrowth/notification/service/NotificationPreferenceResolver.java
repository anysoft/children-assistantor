package com.familygrowth.notification.service;
import com.familygrowth.notification.config.NotificationConfig;
import com.familygrowth.daily.service.ChildTimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
@Service @RequiredArgsConstructor
public class NotificationPreferenceResolver {
 private final NotificationStore store;private final ChildTimeService childTime;private final QuietHourService quiet;private final NotificationConfig config;
 public record Decision(boolean allowed,Instant due,String reason){}
 public Decision resolve(long user,Long child,Category category,Level level,Channel channel,Instant now){
  var global=orEmpty(store.one("SELECT * FROM user_notification_setting WHERE user_id=?",user));
  var preference=orEmpty(store.one("SELECT * FROM user_notification_preference WHERE user_id=? AND category=?",user,category.name()));
  var specific=child==null?Map.<String,Object>of():orEmpty(store.one("SELECT * FROM user_child_notification_preference WHERE user_id=? AND child_id=? AND category=?",user,child,category.name()));
  if(category==Category.SECURITY&&channel==Channel.IN_APP)return new Decision(true,now,"MANDATORY_SECURITY_IN_APP");
  if(!bool(global,"notificationsEnabled",true)||!bool(specific,"enabled",true))return new Decision(false,now,"DISABLED");
  if(channel==Channel.IN_APP)return new Decision(bool(preference,"inAppEnabled",true),now,"IN_APP_PREFERENCE");
  if(channel!=Channel.WEB_PUSH)return new Decision(false,now,"CHANNEL_NOT_IMPLEMENTED");
  if(!bool(global,"webPushEnabled",false)||!bool(specific,"webPushEnabled",bool(preference,"webPushEnabled",true)))return new Decision(false,now,"PUSH_DISABLED");
  String minimum=(String)specific.getOrDefault("minimumLevel",preference.getOrDefault("minimumLevel","INFO"));if(minimum==null)minimum=String.valueOf(preference.getOrDefault("minimumLevel","INFO"));
  if(level.ordinal()<Level.valueOf(minimum).ordinal())return new Decision(false,now,"BELOW_MINIMUM_LEVEL");
  boolean inQuiet=bool(preference,"quietHoursEnabled",bool(global,"quietHoursEnabled",false));
  boolean override=level==Level.CRITICAL&&config.isCriticalOverrideAllowed()&&bool(global,"criticalOverrideEnabled",false);
  if(!inQuiet||override||(level==Level.WARNING&&bool(global,"warningDuringQuiet",false)))return new Decision(true,now,"READY");
  String zone=(String)preference.get("timezone");if(zone==null||zone.isBlank())zone=(String)global.get("timezone");if(zone==null||zone.isBlank())zone=child==null?config.getFallbackTimezone():childTime.zone(child).getId();
  LocalTime start=(LocalTime)(preference.get("quietStartTime")!=null?preference.get("quietStartTime"):global.get("quietStartTime"));
  LocalTime end=(LocalTime)(preference.get("quietEndTime")!=null?preference.get("quietEndTime"):global.get("quietEndTime"));
  var due=quiet.releaseAt(now,ZoneId.of(zone),start,end);return new Decision(true,due,due.isAfter(now)?"QUIET_HOURS":"READY");
 }
 private Map<String,Object> orEmpty(Map<String,Object> map){return map==null?Map.of():map;}
 private boolean bool(Map<String,Object> map,String key,boolean fallback){return map.get(key)==null?fallback:yes(map.get(key));}
}
