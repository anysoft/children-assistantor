package com.familygrowth.notification.service;
import com.familygrowth.notification.config.NotificationConfig;
import com.familygrowth.notification.provider.NotificationProvider;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
import static com.familygrowth.notification.provider.NotificationProvider.*;

@Service @RequiredArgsConstructor @Slf4j
public class NotificationDispatchWorker {
 private final NotificationStore store;private final NotificationRecipientResolver recipients;private final NotificationPreferenceResolver preferences;
 private final NotificationConfig config;private final Clock clock;private final PlatformTransactionManager transactions;private final List<NotificationProvider> providers;private final MeterRegistry metrics;
 private static final String JOIN="SELECT d.*,r.user_id,r.notification_event_id,e.child_id,e.category,e.level,e.title,e.content,e.privacy_level,e.action_type,e.action_target,e.expires_at,e.source_type,e.source_id,e.event_type,e.status AS event_status,e.created_at AS event_created_at FROM notification_delivery d JOIN notification_recipient r ON r.id=d.notification_recipient_id JOIN notification_event e ON e.id=r.notification_event_id ";
 record Claimed(String token,List<Map<String,Object>> rows){}
 public void dispatch(){if(!config.isEnabled())return;recoverLeases();for(int i=0;i<Math.max(1,Math.min(500,config.getBatchSize()));i++){var tx=new TransactionTemplate(transactions);tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);Claimed claim=tx.execute(s->claim());if(claim==null)break;if(claim.rows().isEmpty())continue;send(claim);}rollup();}
 private Claimed claim(){Instant now=clock.instant();var candidate=store.one(JOIN+"WHERE d.delivery_status IN ('PENDING','DEFERRED','RETRYING') AND d.next_attempt_at<=? ORDER BY e.priority DESC,d.next_attempt_at,d.id LIMIT 1",ts(now));if(candidate==null)return null;
  long subscription=id(candidate,"subscriptionId");if(subscription!=0&&store.db.queryForList("SELECT id FROM user_push_subscription WHERE id=? FOR UPDATE SKIP LOCKED",Long.class,subscription).isEmpty())return null;
  String group=(String)candidate.get("aggregationGroup");var batch=group==null?store.rows(JOIN+"WHERE d.id=? AND d.delivery_status IN ('PENDING','DEFERRED','RETRYING') FOR UPDATE SKIP LOCKED",candidate.get("id")):store.rows(JOIN+"WHERE d.aggregation_group=? AND d.delivery_status IN ('PENDING','DEFERRED','RETRYING') AND d.next_attempt_at<=? ORDER BY d.id LIMIT 100 FOR UPDATE SKIP LOCKED",group,ts(now));
  String token=UUID.randomUUID().toString();List<Map<String,Object>> accepted=new ArrayList<>();
  for(var row:batch){long id=id(row,"id");Channel channel=Channel.valueOf((String)row.get("channel"));Category category=Category.valueOf((String)row.get("category"));Privacy privacy=Privacy.valueOf((String)row.get("privacyLevel"));
   if(!((Instant)row.get("expiresAt")).isAfter(now)){terminal(id,"EXPIRED","EXPIRED");continue;}
   if(Set.of("CANCELLED","EXPIRED").contains(row.get("eventStatus"))||!sourceActive(row)){terminal(id,"SUPPRESSED","SOURCE_CANCELLED");continue;}
   if(!recipients.allowed(id(row,"userId"),id(row,"childId"),category,privacy)){terminal(id,"SUPPRESSED","PERMISSION_REVOKED");continue;}
   var decision=preferences.resolve(id(row,"userId"),id(row,"childId"),category,Level.valueOf((String)row.get("level")),channel,now);
   if(!decision.allowed()){terminal(id,"SUPPRESSED",decision.reason());continue;}if(decision.due().isAfter(now)){store.db.update("UPDATE notification_delivery SET delivery_status='DEFERRED',next_attempt_at=?,failure_code='QUIET_HOURS' WHERE id=?",ts(decision.due()),id);continue;}
   if(((Number)row.get("attemptCount")).intValue()>=maxAttempts()){terminal(id,"FAILED","ATTEMPTS_EXHAUSTED");continue;}
   if(store.db.update("UPDATE notification_delivery SET delivery_status='SENDING',claim_token=?,lease_until=?,attempt_count=attempt_count+1,last_attempt_at=?,updated_at=? WHERE id=? AND delivery_status IN ('PENDING','DEFERRED','RETRYING')",token,ts(now.plusSeconds(Math.max(60,config.getLeaseSeconds()))),ts(now),ts(now),id)==1)accepted.add(row);
  }return new Claimed(token,List.copyOf(accepted));
 }
 public boolean sourceActive(Map<String,Object> row){String source=(String)row.get("sourceType");Long id=id(row,"sourceId");if(id==null)return true;
  if("ALERT_EVENT".equals(source)){var alert=store.one("SELECT source_type,source_id,alert_type FROM alert_event WHERE id=? AND deleted=0 AND event_status='TRIGGERED'",id);if(alert==null)return false;if("PICKUP_RECORD".equals(alert.get("sourceType")))return pickupActive(id(alert,"sourceId"),id(row,"userId"),"PICKUP_OVERDUE".equals(alert.get("alertType")));return true;}
  if("PICKUP_RECORD".equals(source))return pickupActive(id,id(row,"userId"),"PICKUP_EXCEPTION".equals(row.get("eventType")));
  if("DAILY_TASK".equals(source))return store.db.queryForObject("SELECT COUNT(*) FROM child_daily_task WHERE id=? AND deleted=0 AND task_status IN ('PENDING','IN_PROGRESS')",Integer.class,id)==1;
  if("CHILD_REPORT".equals(source))return store.db.queryForObject("SELECT COUNT(*) FROM child_report WHERE id=? AND deleted=0 AND report_status IN ('READY','PARTIAL','ARCHIVED')",Integer.class,id)==1;
  return true;
 }
 private boolean pickupActive(Long source,Long user,boolean escalation){var pickup=store.one("SELECT child_id,pickup_user_id,pickup_status FROM pickup_record WHERE id=? AND deleted=0",source);if(pickup==null||Set.of("CANCELLED","PICKED_UP","ARRIVED_HOME").contains(pickup.get("pickupStatus")))return false;if(Objects.equals(id(pickup,"pickupUserId"),user))return true;return escalation&&store.db.queryForObject("SELECT COUNT(*) FROM child_member WHERE child_id=? AND user_id=? AND deleted=0 AND status='ACTIVE' AND member_role IN ('CHILD_OWNER','CHILD_ADMIN')",Integer.class,pickup.get("childId"),user)>0;}
 private void send(Claimed claim){var first=claim.rows().getFirst();Channel channel=Channel.valueOf((String)first.get("channel"));NotificationSendResult result;
  // Recheck before crossing the external I/O boundary; no DB transaction spans the network request.
  if(!sourceActive(first)||!recipients.allowed(id(first,"userId"),id(first,"childId"),Category.valueOf((String)first.get("category")),Privacy.valueOf((String)first.get("privacyLevel"))))result=NotificationSendResult.failure("SOURCE_OR_PERMISSION_CHANGED",false);
  else{var provider=providers.stream().filter(p->p.channel()==channel).findFirst();if(provider.isEmpty())result=NotificationSendResult.failure("PROVIDER_UNAVAILABLE",false);else try{Instant expiry=claim.rows().stream().map(r->(Instant)r.get("expiresAt")).min(Instant::compareTo).orElseThrow();result=provider.get().send(new NotificationDeliveryContext(id(first,"notificationRecipientId"),id(first,"userId"),id(first,"subscriptionId"),(String)first.get("title"),(String)first.get("content"),Privacy.valueOf((String)first.get("privacyLevel")),Action.valueOf((String)first.get("actionType")),(String)first.get("actionTarget"),expiry,claim.rows().size()));}catch(Exception e){result=NotificationSendResult.failure("PROVIDER_EXCEPTION",true);}}
  var outcome=result;new TransactionTemplate(transactions).executeWithoutResult(s->finish(claim,channel,outcome));
 }
 private void finish(Claimed claim,Channel channel,NotificationSendResult result){Instant now=clock.instant();for(var row:claim.rows()){int attempt=((Number)row.get("attemptCount")).intValue()+1;boolean retry=result.retryable()&&attempt<maxAttempts();String state=result.success()?(channel==Channel.IN_APP?"DELIVERED":"SENT"):result.invalidSubscription()?"UNSUBSCRIBED":retry?"RETRYING":"FAILED";
  int updated=store.db.update("UPDATE notification_delivery SET delivery_status=?,next_attempt_at=?,delivered_at=?,failure_code=?,failure_message=NULL,external_message_id=?,claim_token=NULL,lease_until=NULL,updated_at=? WHERE id=? AND delivery_status='SENDING' AND claim_token=?",state,ts(now.plusSeconds(retry?retrySeconds(attempt):0)),result.success()?ts(now):null,result.success()?null:result.code(),result.externalId(),ts(now),row.get("id"),claim.token());if(updated==0)continue;
  if(result.success()&&channel==Channel.IN_APP)store.db.update("UPDATE notification_recipient SET recipient_status='DELIVERED',updated_at=? WHERE id=? AND recipient_status='PENDING'",ts(now),row.get("notificationRecipientId"));
  metrics.counter(result.success()?"notification_delivery_success":"notification_delivery_failed","channel",channel.name()).increment();if(retry)metrics.counter("notification_retry_total","channel",channel.name()).increment();metrics.timer("notification_dispatch_latency","channel",channel.name()).record(Duration.between((Instant)row.get("eventCreatedAt"),now).abs());
 }
 long subscription=id(claim.rows().getFirst(),"subscriptionId");if(subscription!=0){if(result.invalidSubscription()){store.db.update("UPDATE user_push_subscription SET enabled=FALSE,failure_count=failure_count+1,last_failure_at=? WHERE id=?",ts(now),subscription);metrics.counter("web_push_invalid_subscription_total").increment();}else if(result.success())store.db.update("UPDATE user_push_subscription SET last_success_at=?,failure_count=0 WHERE id=?",ts(now),subscription);else store.db.update("UPDATE user_push_subscription SET last_failure_at=?,failure_count=failure_count+1 WHERE id=?",ts(now),subscription);}
 log.debug("notification delivery channel={} status={} deliveryId={}",channel,result.code(),claim.rows().getFirst().get("id"));
 }
 private int maxAttempts(){return Math.max(1,Math.min(10,config.getMaxAttempts()));}
 public static long retrySeconds(int attempt){return Math.min(3600,30L<<(Math.min(7,Math.max(0,attempt-1))));}
 private void terminal(long id,String state,String code){store.db.update("UPDATE notification_delivery SET delivery_status=?,failure_code=?,claim_token=NULL,lease_until=NULL,updated_at=? WHERE id=?",state,code,ts(clock.instant()),id);if(state.equals("SUPPRESSED"))metrics.counter("notification_suppressed_total").increment();}
 private void recoverLeases(){store.db.update("UPDATE notification_delivery SET delivery_status=IF(attempt_count>=?,'FAILED','RETRYING'),next_attempt_at=?,claim_token=NULL,lease_until=NULL,failure_code='LEASE_EXPIRED' WHERE delivery_status='SENDING' AND lease_until<?",maxAttempts(),ts(clock.instant()),ts(clock.instant()));}
 public void rollup(){
  store.db.update("UPDATE notification_recipient r SET recipient_status=CASE WHEN EXISTS(SELECT 1 FROM notification_delivery d WHERE d.notification_recipient_id=r.id AND d.channel='IN_APP' AND d.delivery_status='DELIVERED') THEN 'DELIVERED' WHEN EXISTS(SELECT 1 FROM notification_delivery d WHERE d.notification_recipient_id=r.id AND d.delivery_status IN ('FAILED','UNSUBSCRIBED')) THEN 'FAILED' WHEN EXISTS(SELECT 1 FROM notification_delivery d WHERE d.notification_recipient_id=r.id AND d.delivery_status='EXPIRED') THEN 'EXPIRED' ELSE 'SUPPRESSED' END WHERE r.recipient_status='PENDING' AND NOT EXISTS(SELECT 1 FROM notification_delivery d WHERE d.notification_recipient_id=r.id AND d.delivery_status IN ('PENDING','DEFERRED','RETRYING','SENDING'))");
  store.db.update("UPDATE notification_event SET status='EXPIRED' WHERE expires_at<=? AND status IN ('PENDING','PROCESSING')",ts(clock.instant()));
  store.db.update("UPDATE notification_event e SET status=CASE WHEN EXISTS(SELECT 1 FROM notification_recipient r JOIN notification_delivery d ON d.notification_recipient_id=r.id WHERE r.notification_event_id=e.id AND d.delivery_status IN ('PENDING','DEFERRED','RETRYING','SENDING')) THEN 'PROCESSING' WHEN EXISTS(SELECT 1 FROM notification_recipient r JOIN notification_delivery d ON d.notification_recipient_id=r.id WHERE r.notification_event_id=e.id AND d.delivery_status IN ('SENT','DELIVERED')) THEN IF(EXISTS(SELECT 1 FROM notification_recipient r JOIN notification_delivery d ON d.notification_recipient_id=r.id WHERE r.notification_event_id=e.id AND d.delivery_status IN ('FAILED','UNSUBSCRIBED')),'PARTIAL_SUCCESS','DISPATCHED') ELSE 'FAILED' END WHERE e.status IN ('PENDING','PROCESSING')");
 }
 public void cleanup(){var before=ts(clock.instant().minus(Duration.ofDays(Math.max(7,config.getRetention().getDays()))));store.db.update("DELETE FROM notification_event WHERE created_at<? AND status NOT IN ('PENDING','PROCESSING') LIMIT 1000",before);}
}
