package com.familygrowth.notification.provider;
import com.familygrowth.notification.domain.NotificationTypes.*;
import java.time.Instant;
/** Providers only perform delivery; business rules and routing stay outside the SPI. */
public interface NotificationProvider {
 Channel channel();
 NotificationSendResult send(NotificationDeliveryContext context);
 record NotificationDeliveryContext(long recipientId,long userId,long subscriptionId,String title,String content,Privacy privacy,Action action,String target,Instant expiresAt,int aggregatedCount){}
 record NotificationSendResult(boolean success,boolean retryable,boolean invalidSubscription,String code,String externalId){
  public static NotificationSendResult delivered(){return new NotificationSendResult(true,false,false,"ACCEPTED",null);}
  public static NotificationSendResult failure(String code,boolean retryable){return new NotificationSendResult(false,retryable,false,code,null);}
 }
}
