package com.familygrowth.notification.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.notification.domain.*;
import com.familygrowth.notification.config.NotificationConfig;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
@Service @RequiredArgsConstructor
public class NotificationService {
 private final NotificationStore store;private final NotificationTemplateService templates;private final NotificationRecipientResolver recipients;
 private final NotificationPreferenceResolver preferences;private final NotificationConfig config;private final Clock clock;private final MeterRegistry metrics;
 @Transactional public long submit(NotificationRequest request){
  if(request==null||request.category()==null||request.level()==null||request.recipientPolicy()==null||request.dedupKey()==null||request.dedupKey().isBlank()||request.dedupKey().length()>191||request.eventType()==null||request.eventType().length()>100||request.sourceType()==null||request.sourceType().length()>64)throw new BusinessException("通知内部请求无效");
  Instant now=clock.instant(),scheduled=request.scheduledAt()==null?now:request.scheduledAt(),expires=request.expiresAt()==null?scheduled.plus(Duration.ofDays(1)):request.expiresAt();if(!expires.isAfter(scheduled))throw new BusinessException("通知有效期无效");
  var existingEvent=store.one("SELECT id FROM notification_event WHERE dedup_key=?",request.dedupKey());if(existingEvent!=null)return id(existingEvent,"id");
  if(request.ackAlertId()!=null&&store.db.queryForObject("SELECT COUNT(*) FROM alert_event WHERE id=? AND child_id=? AND deleted=0",Integer.class,request.ackAlertId(),request.childId())!=1)throw new BusinessException("通知确认来源无效");
  String locale=request.locale()==null?"zh-CN":request.locale();var rendered=templates.render(request.templateCode(),locale,request.templateVariables());
  Privacy privacy=NotificationRecipientResolver.minimumPrivacy(request.category());for(Privacy p:List.of(rendered.privacy(),request.privacyLevel()==null?Privacy.NORMAL:request.privacyLevel()))if(p.ordinal()>privacy.ordinal())privacy=p;
  long eventId=IdWorker.getId();Action action=request.actionType()==null?Action.OPEN_INBOX:request.actionType();String target=action==Action.OPEN_REPORT&&"CHILD_REPORT".equals(request.sourceType())&&request.sourceId()!=null?"/app/children/"+request.childId()+"/reports/"+request.sourceId():NotificationActions.target(action,request.childId());
  try{store.db.update("INSERT INTO notification_event(id,event_type,category,level,child_id,source_type,source_id,template_code,template_version,locale,title,content,privacy_level,action_type,action_target,ack_alert_id,scheduled_at,expires_at,dedup_key,aggregation_key,priority,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",eventId,request.eventType(),request.category().name(),request.level().name(),request.childId(),request.sourceType(),request.sourceId(),request.templateCode(),rendered.version(),locale,rendered.title(),rendered.content(),privacy.name(),action.name(),target,request.ackAlertId(),ts(scheduled),ts(expires),request.dedupKey(),request.aggregationKey(),request.priority(),request.actorId());}
  catch(org.springframework.dao.DuplicateKeyException duplicate){var existing=store.one("SELECT id FROM notification_event WHERE dedup_key=?",request.dedupKey());if(existing==null)throw new BusinessException("通知未能保存");return id(existing,"id");}
  for(var recipient:recipients.resolve(request,privacy)){long rid=IdWorker.getId();store.db.update("INSERT INTO notification_recipient(id,notification_event_id,user_id,child_id,recipient_role) VALUES(?,?,?,?,?)",rid,eventId,recipient.userId(),request.childId(),recipient.role());
   addDelivery(rid,recipient.userId(),request,Channel.IN_APP,0,scheduled);
   for(long subscription:store.db.queryForList("SELECT id FROM user_push_subscription WHERE user_id=? AND enabled=TRUE ORDER BY id",Long.class,recipient.userId()))addDelivery(rid,recipient.userId(),request,Channel.WEB_PUSH,subscription,scheduled);
  }
  metrics.counter("notification_event_total","category",request.category().name()).increment();return eventId;
 }
 private void addDelivery(long rid,long user,NotificationRequest r,Channel channel,long subscription,Instant scheduled){
  var decision=preferences.resolve(user,r.childId(),r.category(),r.level(),channel,scheduled);Instant due=decision.due();String group=null;
  if(channel==Channel.WEB_PUSH&&r.aggregationKey()!=null&&r.level()!=Level.CRITICAL){int window=Math.max(1,config.getAggregationWindowSeconds());long end=(scheduled.getEpochSecond()/window+1)*window;group=hash(user+":"+subscription+":"+r.childId()+":"+r.category()+":"+r.aggregationKey()+":"+end);if(Instant.ofEpochSecond(end).isAfter(due))due=Instant.ofEpochSecond(end);}
  String status=!decision.allowed()?"SUPPRESSED":due.isAfter(clock.instant())?"DEFERRED":"PENDING";
  store.db.update("INSERT INTO notification_delivery(id,notification_recipient_id,channel,subscription_id,provider_code,delivery_status,next_attempt_at,aggregation_group,failure_code) VALUES(?,?,?,?,?,?,?,?,?)",IdWorker.getId(),rid,channel.name(),subscription,channel.name(),status,ts(due),group,decision.allowed()?null:decision.reason());
  metrics.counter("notification_delivery_total","channel",channel.name()).increment();if(!decision.allowed())metrics.counter("notification_suppressed_total","channel",channel.name()).increment();
 }
 @Transactional public int cancelBySource(String type,Long source){return cancel("source_type=? AND source_id=?",type,source);}
 @Transactional public int cancelByDedupKey(String key){return cancel("dedup_key=?",key);}
 private int cancel(String where,Object...args){var ids=store.db.queryForList("SELECT id FROM notification_event WHERE "+where+" AND status NOT IN ('CANCELLED','EXPIRED') FOR UPDATE",Long.class,args);for(long id:ids){store.db.update("UPDATE notification_event SET status='CANCELLED',updated_at=UTC_TIMESTAMP(3) WHERE id=?",id);store.db.update("UPDATE notification_delivery d JOIN notification_recipient r ON r.id=d.notification_recipient_id SET d.delivery_status='SUPPRESSED',d.failure_code='SOURCE_CANCELLED',d.claim_token=NULL,d.lease_until=NULL WHERE r.notification_event_id=? AND d.delivery_status IN ('PENDING','DEFERRED','RETRYING','SENDING')",id);}return ids.size();}
}
