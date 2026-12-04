package com.familygrowth.notification.service;
import com.familygrowth.common.exception.*;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
@Service @RequiredArgsConstructor public class NotificationInboxService {
 private final NotificationStore store;private final NotificationRecipientResolver resolver;private final ChildPermissionService permissions;private final AlertService alerts;private final Clock clock;
 private static final String SELECT="SELECT r.id,r.notification_event_id,r.child_id,r.recipient_status,r.read_at,r.acknowledged_at,r.created_at,e.title,e.content,e.category,e.level,e.privacy_level,e.action_type,e.action_target,e.ack_alert_id,c.name AS child_name FROM notification_recipient r JOIN notification_event e ON e.id=r.notification_event_id LEFT JOIN child c ON c.id=r.child_id ";
 private static final String VISIBLE=" r.user_id=? AND EXISTS(SELECT 1 FROM notification_delivery d WHERE d.notification_recipient_id=r.id AND d.channel='IN_APP' AND d.delivery_status='DELIVERED') ";
 public Map<String,Object> list(boolean unread,Category category,Long child,Instant from,Instant to,int page,int size){page=Math.max(1,page);size=Math.max(1,Math.min(100,size));var args=new ArrayList<Object>();args.add(SecurityUtils.currentUser().id());String where=VISIBLE;if(unread)where+=" AND r.read_at IS NULL";if(category!=null){where+=" AND e.category=?";args.add(category.name());}if(child!=null){where+=" AND r.child_id=?";args.add(child);}if(from!=null){where+=" AND r.created_at>=?";args.add(ts(from));}if(to!=null){where+=" AND r.created_at<=?";args.add(ts(to));}if(from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("通知日期范围无效");
  long total=store.db.queryForObject("SELECT COUNT(*) FROM notification_recipient r JOIN notification_event e ON e.id=r.notification_event_id WHERE "+where,Long.class,args.toArray());args.add(size);args.add((long)(page-1)*size);var records=store.rows(SELECT+"WHERE "+where+" ORDER BY r.created_at DESC,r.id DESC LIMIT ? OFFSET ?",args.toArray());records.forEach(this::redact);return Map.of("records",records,"total",total,"page",page,"size",size);
 }
 public Map<String,Object> unread(){long user=SecurityUtils.currentUser().id();var counts=store.rows("SELECT e.category,COUNT(*) AS count FROM notification_recipient r JOIN notification_event e ON e.id=r.notification_event_id WHERE "+VISIBLE+" AND r.read_at IS NULL GROUP BY e.category",user);long total=counts.stream().mapToLong(r->((Number)r.get("count")).longValue()).sum();return Map.of("totalUnread",total,"categoryCounts",counts);}
 public Map<String,Object> detail(long id){var row=required(id);redact(row);return row;}
 private Map<String,Object> required(long id){var row=store.one(SELECT+"WHERE "+VISIBLE+" AND r.id=?",SecurityUtils.currentUser().id(),id);if(row==null)throw new ResourceNotFoundException("通知",id);return row;}
 private void redact(Map<String,Object> row){boolean allowed=resolver.allowed(SecurityUtils.currentUser().id(),id(row,"childId"),Category.valueOf((String)row.get("category")),Privacy.valueOf((String)row.get("privacyLevel")));row.put("canOpen",allowed);boolean ack=allowed&&row.get("ackAlertId")!=null;Long child=id(row,"childId");if(ack&&child!=null){var member=permissions.find(SecurityUtils.currentUser().id(),child);ack=member!=null&&permissions.can(member.getMemberRole(),ChildAction.ACK_ALERT);}row.put("canAcknowledge",ack);
  if(!allowed){row.put("title","历史通知（当前无查看权限）");row.put("content","家庭成员关系或权限已变化，内容已隐藏。");row.put("childName",null);row.put("actionTarget","/app/notifications");row.put("actionType","OPEN_INBOX");}row.remove("ackAlertId");row.remove("notificationEventId");}
 @Transactional public Map<String,Object> read(long id){required(id);store.db.update("UPDATE notification_recipient SET read_at=COALESCE(read_at,?),recipient_status=IF(recipient_status='ACKNOWLEDGED','ACKNOWLEDGED','READ'),updated_at=? WHERE id=? AND user_id=?",ts(clock.instant()),ts(clock.instant()),id,SecurityUtils.currentUser().id());return detail(id);}
 @Transactional public void readBatch(List<Long> ids){for(long id:ids)required(id);for(long id:ids)read(id);}
 @Transactional public void readAll(){store.db.update("UPDATE notification_recipient r SET read_at=?,recipient_status=IF(recipient_status='ACKNOWLEDGED','ACKNOWLEDGED','READ'),updated_at=? WHERE r.user_id=? AND r.read_at IS NULL AND EXISTS(SELECT 1 FROM notification_delivery d WHERE d.notification_recipient_id=r.id AND d.channel='IN_APP' AND d.delivery_status='DELIVERED')",ts(clock.instant()),ts(clock.instant()),SecurityUtils.currentUser().id());}
 @Transactional public Map<String,Object> acknowledge(long id){var row=required(id);Long child=id(row,"childId");if(!resolver.allowed(SecurityUtils.currentUser().id(),child,Category.valueOf((String)row.get("category")),Privacy.valueOf((String)row.get("privacyLevel"))))throw new ForbiddenException("当前无权确认该通知");if(row.get("ackAlertId")!=null)alerts.acknowledge(id(row,"ackAlertId"));store.db.update("UPDATE notification_recipient SET recipient_status='ACKNOWLEDGED',read_at=COALESCE(read_at,?),acknowledged_at=COALESCE(acknowledged_at,?),updated_at=? WHERE id=? AND user_id=?",ts(clock.instant()),ts(clock.instant()),ts(clock.instant()),id,SecurityUtils.currentUser().id());return detail(id);}
}
