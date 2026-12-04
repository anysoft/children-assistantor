package com.familygrowth.notification;

import com.familygrowth.notification.provider.*;
import com.familygrowth.notification.service.NotificationActions;
import com.familygrowth.notification.service.NotificationStore;
import org.junit.jupiter.api.Test;
import java.time.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static org.assertj.core.api.Assertions.*;

class NotificationPrivacyTest {
 @Test void sensitivePushDoesNotExposeSnapshotOrTarget(){
  var provider=new WebPushNotificationProvider(null,null,null,null);
  var context=new NotificationProvider.NotificationDeliveryContext(1,2,3,"诊断名称","报告原文",Privacy.HIGHLY_SENSITIVE,Action.OPEN_MEDICAL,"https://attacker.invalid",Instant.now().plusSeconds(60),1);
  assertThat(provider.payload(context)).doesNotContain("诊断名称","报告原文","attacker.invalid").contains("重要通知","/app/notifications");
 }
 @Test void utcDatetimeBindingDoesNotDependOnJvmTimezone(){
  assertThat(NotificationStore.ts(Instant.parse("2026-09-12T15:00:00Z"))).isEqualTo(LocalDateTime.parse("2026-09-12T15:00:00"));
 }
 @Test void actionsAreGeneratedFromClosedEnum(){
  for(Action action:Action.values())assertThat(NotificationActions.target(action,42L)).startsWith("/app/").doesNotContain("://","//");
 }
}
