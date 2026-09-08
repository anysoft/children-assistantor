package com.familygrowth.alert.notification;import com.familygrowth.alert.entity.AlertEvent;public interface NotificationSender { String channel(); void send(AlertEvent event); }
