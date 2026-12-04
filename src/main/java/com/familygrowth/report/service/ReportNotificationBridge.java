package com.familygrowth.report.service;
import com.familygrowth.notification.service.NotificationService;import com.familygrowth.notification.domain.NotificationRequest;import static com.familygrowth.notification.domain.NotificationTypes.*;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import io.micrometer.core.instrument.MeterRegistry;import java.util.*;
@Component @RequiredArgsConstructor public class ReportNotificationBridge {
 private final ReportStore store;private final NotificationService notifications;private final MeterRegistry metrics;
 public void reconcile(){for(var r:store.rows("SELECT id,child_id FROM child_report WHERE deleted=FALSE AND notify_enabled=TRUE AND notification_sent=FALSE AND report_status IN ('READY','PARTIAL') ORDER BY id LIMIT 100")){
 long id=ReportStore.id(r,"id");notifications.submit(NotificationRequest.builder().eventType("REPORT_READY").category(Category.REPORT).level(Level.INFO).childId(ReportStore.id(r,"childId")).sourceType("CHILD_REPORT").sourceId(id).recipientPolicy(RecipientPolicy.ALL_AUTHORIZED_GUARDIANS).templateCode("REPORT_READY").templateVariables(Map.of()).dedupKey("report-ready:"+id).privacyLevel(Privacy.HIGHLY_SENSITIVE).actionType(Action.OPEN_REPORT).build());store.db.update("UPDATE child_report SET notification_sent=TRUE WHERE id=?",id);metrics.counter("report_notification_total").increment();}}
}
