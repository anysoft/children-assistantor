package com.familygrowth.notification.config;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
@Data @Component @ConfigurationProperties(prefix="notification")
public class NotificationConfig {
 private boolean enabled=true,criticalOverrideAllowed=false;
 private String fallbackTimezone="UTC";
 private int maxAttempts=4,batchSize=100,aggregationWindowSeconds=120,leaseSeconds=120;
 private final WebPush webPush=new WebPush();private final Retention retention=new Retention();
 @Data public static class WebPush {private boolean enabled=false;private String publicKey="",privateKey="",subject="";private int timeoutSeconds=15;private java.util.List<String> allowedHosts=java.util.List.of("fcm.googleapis.com","updates.push.services.mozilla.com","web.push.apple.com","wns2-bl2p.notify.windows.com");@Override public String toString(){return "WebPush[secrets redacted]";}}
 @Data public static class Retention {private int days=180;}
}
