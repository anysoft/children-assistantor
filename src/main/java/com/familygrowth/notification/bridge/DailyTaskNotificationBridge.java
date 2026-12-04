package com.familygrowth.notification.bridge;
import com.familygrowth.notification.domain.NotificationRequest;
import com.familygrowth.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
/** Existing task reminders already flow through DailyReminderScheduler -> Alert bridge.
 * Explicit future task events use this adapter, with the originating task's stable source ID. */
@Component @RequiredArgsConstructor public class DailyTaskNotificationBridge {
 private final NotificationService notifications;
 public long submitDue(NotificationRequest request){if(!"DAILY_TASK".equals(request.sourceType())||request.sourceId()==null)throw new IllegalArgumentException("A task source is required");return notifications.submit(request);}
 public void completed(long taskId){notifications.cancelBySource("DAILY_TASK",taskId);}
}
