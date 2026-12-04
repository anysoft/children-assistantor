package com.familygrowth.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.AlertEventStatus;
import com.familygrowth.alert.mapper.AlertEventMapper;
import com.familygrowth.alert.notification.NotificationSender;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.ResourceNotFoundException;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.mapper.ChildMemberMapper;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.daily.service.TimelineService;
import com.familygrowth.daily.enums.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j @Service @RequiredArgsConstructor
public class AlertService {
    private final AlertEventMapper mapper;
    private final List<NotificationSender> senders;
    private final ChildMemberMapper members;
    private final ChildPermissionService permissions;
    private final AuditService audit;
    private final TimelineService timeline;

    public PageResponse<AlertEvent> list(Long childId, AlertEventStatus status, long page, long size) {
        var q = new LambdaQueryWrapper<AlertEvent>().eq(childId != null, AlertEvent::getChildId, childId)
                .eq(status != null, AlertEvent::getEventStatus, status).orderByDesc(AlertEvent::getScheduledAt);
        return PageResponse.of(mapper.selectPage(Page.of(page, Math.min(size, 100)), q));
    }
    public PageResponse<AlertEvent> listForCurrentUser(AlertEventStatus status,long page,long size) {
        long userId=SecurityUtils.currentUser().id();
        var ms=members.selectList(new LambdaQueryWrapper<ChildMember>().eq(ChildMember::getUserId,userId).eq(ChildMember::getStatus,"ACTIVE"));
        ms=ms.stream().filter(m->permissions.can(m.getMemberRole(),ChildAction.VIEW_ALERT)).toList();
        if(ms.isEmpty()) return new PageResponse<>(List.of(),0,page,size,0);
        var preventiveChildren=ms.stream().filter(m->permissions.can(m.getMemberRole(),ChildAction.VIEW_VACCINE)).map(ChildMember::getChildId).toList();
        return PageResponse.of(mapper.selectPage(Page.of(page,Math.min(size,100)),new LambdaQueryWrapper<AlertEvent>()
                .in(AlertEvent::getChildId,ms.stream().map(ChildMember::getChildId).toList())
                .and(q->{q.notIn(AlertEvent::getSourceType,java.util.List.of(com.familygrowth.alert.enums.SourceType.PREVENTIVE,com.familygrowth.alert.enums.SourceType.DEVELOPMENT));if(!preventiveChildren.isEmpty())q.or().in(AlertEvent::getChildId,preventiveChildren);})
                .eq(status!=null,AlertEvent::getEventStatus,status).orderByDesc(AlertEvent::getScheduledAt)));
    }
    public PageResponse<AlertEvent> listChild(long childId,AlertEventStatus status,long page,long size) { var member=permissions.require(childId,ChildAction.VIEW_ALERT); return listFamily(childId,status,page,size,permissions.can(member.getMemberRole(),ChildAction.VIEW_VACCINE)); }
    public PageResponse<AlertEvent> listChildAs(long userId,long childId,AlertEventStatus status,long page,long size) { var member=permissions.require(userId,childId,ChildAction.VIEW_ALERT); return listFamily(childId,status,page,size,permissions.can(member.getMemberRole(),ChildAction.VIEW_VACCINE)); }
    private PageResponse<AlertEvent> listFamily(long childId,AlertEventStatus status,long page,long size,boolean preventive) {
        return PageResponse.of(mapper.selectPage(Page.of(page,Math.min(size,100)),new LambdaQueryWrapper<AlertEvent>()
                .eq(AlertEvent::getChildId,childId).eq(status!=null,AlertEvent::getEventStatus,status)
                .notIn(!preventive,AlertEvent::getSourceType,java.util.List.of(com.familygrowth.alert.enums.SourceType.PREVENTIVE,com.familygrowth.alert.enums.SourceType.DEVELOPMENT)).orderByDesc(AlertEvent::getScheduledAt)));
    }
    public AlertEvent get(long id) { AlertEvent e=mapper.selectById(id); if(e==null) throw new ResourceNotFoundException("告警",id); return e; }
    @Transactional public AlertEvent acknowledge(long id) { AlertEvent e=get(id); permissions.require(e.getChildId(),ChildAction.ACK_ALERT); return acknowledgeAuthorized(e); }
    @Transactional public AlertEvent acknowledgeAs(long userId,long id) { AlertEvent e=get(id); permissions.require(userId,e.getChildId(),ChildAction.ACK_ALERT); return acknowledgeAuthorized(e); }
    private AlertEvent acknowledgeAuthorized(AlertEvent e) { if(e.getEventStatus()!=AlertEventStatus.ACKNOWLEDGED){e.setEventStatus(AlertEventStatus.ACKNOWLEDGED);e.setAcknowledgedAt(LocalDateTime.now());mapper.updateById(e);audit.record("ACKNOWLEDGE","ALERT_EVENT",e.getId(),e.getChildId(),"status=ACKNOWLEDGED");} return e; }
    public boolean createAndNotify(AlertEvent e) {
        e.setEventStatus(AlertEventStatus.TRIGGERED);e.setTriggeredAt(LocalDateTime.now());e.setStatus("ACTIVE");
        try { mapper.insert(e); }
        catch(DuplicateKeyException duplicate) {
            if(e.getSourceType()==null || !java.util.Set.of(com.familygrowth.alert.enums.SourceType.PREVENTIVE,com.familygrowth.alert.enums.SourceType.DEVELOPMENT).contains(e.getSourceType())) return false;
            var existing=mapper.selectOne(new LambdaQueryWrapper<AlertEvent>().eq(AlertEvent::getDedupKey,e.getDedupKey()));
            if(existing==null) return false;
            // A removed actual record can make the same reminder relevant again. Never undo user acknowledgment.
            int reopened=mapper.update(null,new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AlertEvent>()
                    .eq(AlertEvent::getId,existing.getId()).eq(AlertEvent::getEventStatus,AlertEventStatus.CANCELLED)
                    .set(AlertEvent::getEventStatus,AlertEventStatus.TRIGGERED).set(AlertEvent::getTriggeredAt,e.getTriggeredAt())
                    .set(AlertEvent::getAlertType,e.getAlertType()).set(AlertEvent::getScheduledAt,e.getScheduledAt()));
            if(reopened==0) return false;
            e.setId(existing.getId());
        }
        if(e.getAlertLevel()==com.familygrowth.alert.enums.AlertLevel.WARNING||e.getAlertLevel()==com.familygrowth.alert.enums.AlertLevel.CRITICAL)
            timeline.upsert(e.getChildId(),TimelineEventType.ALERT,e.getTitle(),e.getContent(),"ALERT_EVENT",e.getId(),e.getAlertLevel(),TimelineVisibility.GUARDIAN_ONLY,"alert:"+e.getId(),null);
        for(NotificationSender sender:senders)try{sender.send(e);}catch(Exception ex){log.error("notification failed channel={} alertEventId={}",sender.channel(),e.getId(),ex);}
        return true;
    }
}
