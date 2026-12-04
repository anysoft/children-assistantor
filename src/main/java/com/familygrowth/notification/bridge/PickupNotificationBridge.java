package com.familygrowth.notification.bridge;
import com.familygrowth.notification.service.*;
import com.familygrowth.notification.domain.NotificationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
/** Consumes stored assignment/status facts; never recalculates pickup reminders. */
@Component @RequiredArgsConstructor public class PickupNotificationBridge {
 private final NotificationStore store;private final NotificationService notifications;
 public void reconcile(){for(var row:store.rows("SELECT p.id,p.child_id,p.pickup_user_id,p.pickup_status FROM pickup_record p WHERE p.deleted=0 AND p.updated_at>=UTC_TIMESTAMP()-INTERVAL 1 DAY AND p.pickup_status IN ('PENDING','ASSIGNED','ACCEPTED','EXCEPTION') AND (p.pickup_user_id IS NOT NULL OR p.pickup_status='EXCEPTION') AND NOT EXISTS(SELECT 1 FROM notification_event n WHERE n.dedup_key=CONCAT('pickup-status:',p.id,':',p.pickup_status,':',COALESCE(p.pickup_user_id,0))) ORDER BY p.id LIMIT 200")){
  String status=(String)row.get("pickupStatus");Long assigned=id(row,"pickupUserId");String event=status.equals("PENDING")?"PICKUP_ASSIGNED":"PICKUP_"+status;
  notifications.submit(NotificationRequest.builder().eventType(event).category(Category.PICKUP).level(status.equals("EXCEPTION")?Level.WARNING:Level.NOTICE).childId(id(row,"childId")).sourceType("PICKUP_RECORD").sourceId(id(row,"id")).recipientPolicy(status.equals("EXCEPTION")?RecipientPolicy.CHILD_ADMINS:RecipientPolicy.ASSIGNED_USER).assignedUserId(assigned).templateCode("PICKUP_UPDATE").templateVariables(Map.of("content",switch(status){case "PENDING","ASSIGNED"->"你被安排为接送人，请查看接送计划。";case "ACCEPTED"->"接送安排已接受，请查看当前进度。";default->"接送记录有异常，请打开接送页面核实。";})).dedupKey("pickup-status:"+row.get("id")+":"+status+":"+Objects.toString(assigned,"0")).actionType(Action.OPEN_PICKUP).build());
 }}
}
