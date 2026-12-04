package com.familygrowth.notification.bridge;
import com.familygrowth.alert.notification.NotificationSender;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.mapper.AlertEventMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.notification.config.NotificationConfig;
import com.familygrowth.notification.domain.NotificationRequest;
import com.familygrowth.notification.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.*;import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
/** The legacy sender hook now enqueues a transport event; it never calls Web Push directly. */
@Component @RequiredArgsConstructor public class AlertNotificationBridge implements NotificationSender {
 private final NotificationService notifications;private final NotificationStore store;private final AlertEventMapper alerts;private final ChildTimeService time;private final NotificationConfig config;
 public String channel(){return "NOTIFICATION_CORE";}
 public void send(AlertEvent alert){if(!config.isEnabled())return;String type=alert.getAlertType().name();Category category=category(type);RecipientPolicy policy=RecipientPolicy.ALL_AUTHORIZED_GUARDIANS;Long assigned=null;Set<Long> users=null;
  if(alert.getSourceType()!=null&&alert.getSourceType().name().equals("PICKUP_RECORD")&&alert.getSourceId()!=null){var pickup=store.one("SELECT pickup_user_id,pickup_status FROM pickup_record WHERE id=? AND child_id=? AND deleted=0",alert.getSourceId(),alert.getChildId());if(pickup==null||Set.of("PICKED_UP","ARRIVED_HOME","CANCELLED").contains(pickup.get("pickupStatus")))return;assigned=id(pickup,"pickupUserId");category=Category.PICKUP;policy=assigned==null?RecipientPolicy.CHILD_OWNER:RecipientPolicy.ASSIGNED_USER;
   if(type.equals("PICKUP_OVERDUE")){users=new LinkedHashSet<>(store.db.queryForList("SELECT user_id FROM child_member WHERE child_id=? AND deleted=0 AND status='ACTIVE' AND member_role IN ('CHILD_OWNER','CHILD_ADMIN')",Long.class,alert.getChildId()));if(assigned!=null)users.add(assigned);policy=RecipientPolicy.SPECIFIC_USERS;}}
  if(category==Category.GENERAL&&alert.getSourceType()!=null)category=switch(alert.getSourceType()){case PREVENTIVE->Category.HEALTH;case DEVELOPMENT->Category.DEVELOPMENT;case GROWTH_RECORD->Category.GROWTH;default->Category.GENERAL;};
  notifications.submit(NotificationRequest.builder().eventType(type).category(category).level(Level.valueOf(alert.getAlertLevel().name())).childId(alert.getChildId()).sourceType("ALERT_EVENT").sourceId(alert.getId()).recipientPolicy(policy).assignedUserId(assigned).specificUserIds(users).templateCode("BUSINESS_ALERT").templateVariables(Map.of("title",Objects.toString(alert.getTitle(),"通知"),"content",Objects.toString(alert.getContent(),""))).dedupKey("alert:"+alert.getId()).aggregationKey(category==Category.DAILY||category==Category.TASK?"DAILY_INCOMPLETE:"+alert.getChildId()+":"+time.today(alert.getChildId()):null).priority(alert.getAlertLevel().ordinal()).actionType(action(category)).ackAlertId(type.equals("PICKUP_OVERDUE")?alert.getId():null).build());
 }
 public void reconcile(){if(!config.isEnabled())return;for(long id:store.db.queryForList("SELECT a.id FROM alert_event a WHERE a.deleted=0 AND a.event_status='TRIGGERED' AND a.created_at>=UTC_TIMESTAMP()-INTERVAL 1 DAY AND NOT EXISTS(SELECT 1 FROM notification_event n WHERE n.dedup_key=CONCAT('alert:',a.id)) ORDER BY a.id LIMIT 200",Long.class)){var alert=alerts.selectById(id);if(alert!=null)send(alert);}}
 public static Category category(String type){if(type.startsWith("PICKUP")||type.equals("COURSE_END"))return Category.PICKUP;if(type.startsWith("COURSE"))return Category.COURSE;if(type.startsWith("DAILY"))return Category.DAILY;if(type.startsWith("GROWTH"))return Category.GROWTH;if(type.startsWith("NUTRITION")||type.startsWith("ALLERG")||type.startsWith("MEAL_PLAN"))return Category.NUTRITION;if(type.startsWith("SLEEP"))return Category.SLEEP;if(type.startsWith("ACTIVITY")||type.startsWith("MVPA")||type.startsWith("OUTDOOR")||type.startsWith("SCREEN"))return Category.ACTIVITY;if(type.startsWith("VACCIN"))return Category.VACCINE;if(type.startsWith("VISION"))return Category.VISION;if(type.startsWith("DENTAL"))return Category.DENTAL;if(type.startsWith("PHYSICAL"))return Category.PHYSICAL_EXAM;if(type.startsWith("LEARNING")||type.startsWith("SCHOOL"))return Category.LEARNING;if(type.startsWith("DEVELOPMENT")||type.startsWith("BEHAVIOR")||type.startsWith("EMOTIONAL")||type.startsWith("ASSESSMENT"))return Category.DEVELOPMENT;return Category.GENERAL;}
 public static Action action(Category category){return switch(category){case PICKUP->Action.OPEN_PICKUP;case COURSE->Action.OPEN_COURSE;case DAILY,TASK->Action.OPEN_DAILY;case GROWTH->Action.OPEN_GROWTH;case NUTRITION->Action.OPEN_NUTRITION;case SLEEP->Action.OPEN_SLEEP;case ACTIVITY->Action.OPEN_ACTIVITY;case VACCINE,VISION,DENTAL,PHYSICAL_EXAM->Action.OPEN_PREVENTIVE;case DEVELOPMENT,LEARNING->Action.OPEN_DEVELOPMENT;case MEDICAL,MEDICATION->Action.OPEN_MEDICAL;case HEALTH->Action.OPEN_HEALTH;default->Action.OPEN_INBOX;};}
}
