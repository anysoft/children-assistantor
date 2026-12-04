package com.familygrowth.notification.bridge;
import com.familygrowth.notification.domain.NotificationRequest;
import com.familygrowth.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.Set;
/** Adapter contract for not-yet-delivered medication/follow-up modules; no fake clinical producer. */
@Component @RequiredArgsConstructor public class MedicalNotificationBridge {
 private final NotificationService notifications;
 public long submit(NotificationRequest request){if(!Set.of("MEDICATION_INTAKE","MEDICAL_FOLLOWUP","LAB_RECHECK").contains(request.sourceType())||request.sourceId()==null)throw new IllegalArgumentException("Professional source required");return notifications.submit(request);}
 public void sourceCompleted(String source,long id){if(!Set.of("MEDICATION_INTAKE","MEDICAL_FOLLOWUP","LAB_RECHECK").contains(source))throw new IllegalArgumentException("Professional source required");notifications.cancelBySource(source,id);}
}
