package com.familygrowth.notification.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.notification.config.NotificationConfig;
import com.familygrowth.notification.dto.NotificationDtos.SubscriptionRequest;
import com.familygrowth.notification.provider.*;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.service.NotificationStore.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
@Service @RequiredArgsConstructor public class PushSubscriptionService {
 private final NotificationStore store;private final PushEndpointPolicy endpoints;private final NotificationConfig config;private final AuditService audit;private final NotificationService notifications;private final Clock clock;
 public Map<String,Object> publicKey(){boolean available=config.getWebPush().isEnabled()&&!config.getWebPush().getPublicKey().isBlank()&&!config.getWebPush().getPrivateKey().isBlank();return Map.of("available",available,"publicKey",available?config.getWebPush().getPublicKey():"");}
 public List<Map<String,Object>> list(){return store.rows("SELECT id,channel,device_name,browser_name,platform_name,enabled,last_success_at,last_failure_at,failure_count,last_seen_at,created_at FROM user_push_subscription WHERE user_id=? ORDER BY created_at DESC",SecurityUtils.currentUser().id());}
 @Transactional public long subscribe(SubscriptionRequest request,String userAgent){
  if(!Boolean.TRUE.equals(publicKey().get("available")))throw new BusinessException("浏览器推送未配置启用");
  try{endpoints.validate(request.endpoint());WebPushCrypto.publicKey(WebPushCrypto.decode(request.p256dh()));if(WebPushCrypto.decode(request.auth()).length!=16)throw new IllegalArgumentException();}catch(Exception e){throw new BusinessException("浏览器订阅无效或推送服务未获允许");}
  long user=SecurityUtils.currentUser().id();store.db.queryForList("SELECT id FROM sys_user WHERE id=? FOR UPDATE",Long.class,user);String hash=hash(request.endpoint());var existing=store.one("SELECT id,user_id FROM user_push_subscription WHERE endpoint_hash=? FOR UPDATE",hash);
  if(existing!=null&&id(existing,"userId")!=user)throw new ForbiddenException("此浏览器订阅属于其他账号，请先在浏览器取消订阅");
  if(existing==null&&store.db.queryForObject("SELECT COUNT(*) FROM user_push_subscription WHERE user_id=? AND enabled=TRUE",Integer.class,user)>=20)throw new BusinessException("最多启用 20 个设备，请先取消旧设备");
  long id=existing==null?IdWorker.getId():id(existing,"id");String agent=userAgent==null?null:userAgent.substring(0,Math.min(500,userAgent.length()));
  if(existing==null)store.db.update("INSERT INTO user_push_subscription(id,user_id,endpoint,endpoint_hash,p256dh_key,auth_key,user_agent,device_name,browser_name,platform_name) VALUES(?,?,?,?,?,?,?,?,?,?)",id,user,request.endpoint(),hash,request.p256dh(),request.auth(),agent,request.deviceName(),request.browserName(),request.platformName());else store.db.update("UPDATE user_push_subscription SET p256dh_key=?,auth_key=?,enabled=TRUE,user_agent=?,device_name=?,browser_name=?,platform_name=?,last_seen_at=?,updated_at=? WHERE id=? AND user_id=?",request.p256dh(),request.auth(),agent,request.deviceName(),request.browserName(),request.platformName(),ts(clock.instant()),ts(clock.instant()),id,user);
  return id;
 }
 @Transactional public void remove(long id){long user=SecurityUtils.currentUser().id();if(store.db.update("UPDATE user_push_subscription SET enabled=FALSE,p256dh_key='',auth_key='',updated_at=? WHERE id=? AND user_id=?",ts(clock.instant()),id,user)==0)throw new ResourceNotFoundException("订阅",id);store.db.update("UPDATE notification_delivery SET delivery_status='UNSUBSCRIBED',claim_token=NULL,lease_until=NULL,failure_code='USER_UNSUBSCRIBED' WHERE subscription_id=? AND delivery_status IN ('PENDING','DEFERRED','RETRYING','SENDING')",id);audit.record("DELETE_PUSH_SUBSCRIPTION","USER_PUSH_SUBSCRIPTION",id,null,"keys removed; endpoint not logged");}
 public long test(){long user=SecurityUtils.currentUser().id();if(!Boolean.TRUE.equals(publicKey().get("available")))throw new BusinessException("浏览器推送未配置启用");return notifications.submit(com.familygrowth.notification.domain.NotificationRequest.builder().eventType("PUSH_TEST").category(Category.SYSTEM).level(Level.INFO).sourceType("USER_TEST").actorId(user).recipientPolicy(RecipientPolicy.EVENT_ACTOR).templateCode("PUSH_TEST").templateVariables(Map.of()).dedupKey("push-test:"+user+":"+clock.instant().getEpochSecond()/60).actionType(Action.OPEN_INBOX).build());}
}
