package com.familygrowth.notification.domain;
import lombok.Builder;
import java.time.Instant;
import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
/** Internal command only. No public arbitrary-recipient or broadcast API. */
@Builder
public record NotificationRequest(String eventType,Category category,Level level,Long childId,String sourceType,Long sourceId,
 RecipientPolicy recipientPolicy,Long actorId,Long assignedUserId,Set<Long> specificUserIds,String templateCode,Map<String,String> templateVariables,
 String locale,Instant scheduledAt,Instant expiresAt,String dedupKey,String aggregationKey,int priority,Privacy privacyLevel,Action actionType,Long ackAlertId){}
