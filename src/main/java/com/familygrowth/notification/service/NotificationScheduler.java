package com.familygrowth.notification.service;
import com.familygrowth.notification.bridge.*;
import com.familygrowth.notification.config.NotificationConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor @Slf4j public class NotificationScheduler {
 private final NotificationDispatchWorker worker;private final AlertNotificationBridge alerts;private final PickupNotificationBridge pickups;private final NotificationConfig config;
 @Scheduled(cron="${notification.dispatch-cron:*/10 * * * * *}") public void dispatch(){if(!config.isEnabled())return;try{alerts.reconcile();}catch(Exception e){log.error("Notification alert bridge reconciliation failed");}try{pickups.reconcile();}catch(Exception e){log.error("Notification pickup bridge reconciliation failed");}try{worker.dispatch();}catch(Exception e){log.error("Notification dispatch failed; queued deliveries retained");}}
 @Scheduled(cron="${notification.cleanup-cron:0 15 3 * * *}") public void cleanup(){if(config.isEnabled())worker.cleanup();}
}
