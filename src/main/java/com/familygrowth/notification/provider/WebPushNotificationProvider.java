package com.familygrowth.notification.provider;
import com.familygrowth.notification.config.NotificationConfig;
import com.familygrowth.notification.service.NotificationStore;
import com.familygrowth.notification.domain.NotificationTypes.*;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.net.http.*;import java.time.*;import java.util.*;
import static com.familygrowth.notification.service.NotificationStore.*;
@Component @RequiredArgsConstructor
public class WebPushNotificationProvider implements NotificationProvider {
 private final NotificationConfig config;private final NotificationStore store;private final PushEndpointPolicy endpoints;private final Clock clock;
 private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
 public Channel channel(){return Channel.WEB_PUSH;}
 public NotificationSendResult send(NotificationDeliveryContext context){
  var settings=config.getWebPush();if(!settings.isEnabled()||settings.getPrivateKey().isBlank()||settings.getPublicKey().isBlank())return NotificationSendResult.failure("PROVIDER_DISABLED",false);
  var subscription=store.one("SELECT endpoint,p256dh_key,auth_key FROM user_push_subscription WHERE id=? AND user_id=? AND enabled=TRUE",context.subscriptionId(),context.userId());if(subscription==null)return new NotificationSendResult(false,false,true,"SUBSCRIPTION_DISABLED",null);
  try{var uri=endpoints.validate((String)subscription.get("endpoint"));var key=WebPushCrypto.privateKey(WebPushCrypto.decode(settings.getPrivateKey()));WebPushCrypto.publicKey(WebPushCrypto.decode(settings.getPublicKey()));String subject=settings.getSubject();if(!(subject.startsWith("mailto:")||subject.startsWith("https://")))return NotificationSendResult.failure("VAPID_CONFIGURATION",false);
   String audience=uri.getScheme()+"://"+uri.getHost()+(uri.getPort()==-1?"":":"+uri.getPort());String token=Jwts.builder().audience().single(audience).subject(subject).expiration(Date.from(clock.instant().plusSeconds(43200))).signWith(key,Jwts.SIG.ES256).compact();
   byte[] payload=payload(context).getBytes(java.nio.charset.StandardCharsets.UTF_8);byte[] encrypted=WebPushCrypto.encrypt(payload,WebPushCrypto.decode((String)subscription.get("p256dhKey")),WebPushCrypto.decode((String)subscription.get("authKey")));
   long ttl=Math.max(0,Math.min(86400,Duration.between(clock.instant(),context.expiresAt()).getSeconds()));if(ttl==0)return NotificationSendResult.failure("EXPIRED",false);
   var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(Math.max(1,Math.min(30,settings.getTimeoutSeconds())))).header("Authorization","vapid t="+token+", k="+settings.getPublicKey()).header("Content-Encoding","aes128gcm").header("Content-Type","application/octet-stream").header("TTL",Long.toString(ttl)).POST(HttpRequest.BodyPublishers.ofByteArray(encrypted)).build();
   var response=client.send(request,HttpResponse.BodyHandlers.discarding());int status=response.statusCode();if(status>=200&&status<300)return NotificationSendResult.delivered();if(status==404||status==410)return new NotificationSendResult(false,false,true,"HTTP_"+status,null);return NotificationSendResult.failure("HTTP_"+status,status==429||status>=500);
  }catch(InterruptedException e){Thread.currentThread().interrupt();return NotificationSendResult.failure("INTERRUPTED",true);}catch(java.io.IOException e){return NotificationSendResult.failure("NETWORK",true);}catch(Exception e){return NotificationSendResult.failure("INVALID_CONFIGURATION_OR_PAYLOAD",false);}
 }
 public String payload(NotificationDeliveryContext context){String title=context.title(),body=context.content();if(context.privacy().ordinal()>=Privacy.SENSITIVE.ordinal()){title="children-assistantor";body=context.privacy()==Privacy.HIGHLY_SENSITIVE?"你有一条新的重要通知":"你有一条新的儿童健康提醒";}if(context.aggregatedCount()>1){title="children-assistantor";body="你有 "+context.aggregatedCount()+" 项事项需要处理，请登录查看。";}
  // A small fixed JSON contract, never endpoints, keys, medical details or user supplied URLs.
  return "{\"title\":"+quote(title)+",\"body\":"+quote(body)+",\"icon\":\"/notification-icon.svg\",\"badge\":\"/notification-icon.svg\",\"tag\":\"notification-"+context.recipientId()+"\",\"data\":{\"notificationId\":\""+context.recipientId()+"\",\"actionType\":"+quote(context.action().name())+",\"actionTarget\":\"/app/notifications\"}}";
 }
 private String quote(String value){StringBuilder b=new StringBuilder("\"");for(char c:value.toCharArray())switch(c){case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}}return b.append('"').toString();}
}
