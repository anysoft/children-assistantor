package com.familygrowth.notification.provider;
import org.springframework.stereotype.Component;
import com.familygrowth.notification.domain.NotificationTypes.Channel;
@Component public class InAppNotificationProvider implements NotificationProvider {
 public Channel channel(){return Channel.IN_APP;}
 public NotificationSendResult send(NotificationDeliveryContext context){return NotificationSendResult.delivered();}
}
