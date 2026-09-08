package com.familygrowth.daily.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.daily.entity.ChildTimelineEvent;
import com.familygrowth.daily.enums.*;
import com.familygrowth.daily.mapper.ChildTimelineEventMapper;
import com.familygrowth.member.enums.*;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class TimelineService {
    private final ChildTimelineEventMapper mapper;
    private final ChildPermissionService permissions;
    private final ChildTimeService time;

    public PageResponse<ChildTimelineEvent> list(long childId,LocalDate from,LocalDate to,Set<TimelineEventType> types,long page,long size){
        if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询参数无效");
        var member=permissions.require(childId,ChildAction.VIEW_TIMELINE);
        Set<TimelineEventType> effective=types==null?new HashSet<>():new HashSet<>(types);
        if(member.getMemberRole()==ChildMemberRole.PICKUP_ONLY){
            Set<TimelineEventType> safe=EnumSet.of(TimelineEventType.COURSE,TimelineEventType.PICKUP);
            if(effective.isEmpty())effective.addAll(safe);
            else {effective.retainAll(safe);if(effective.isEmpty())return new PageResponse<>(List.of(),0,page,size,0);}
        }
        var q=new LambdaQueryWrapper<ChildTimelineEvent>().eq(ChildTimelineEvent::getChildId,childId)
                .ge(from!=null,ChildTimelineEvent::getEventDate,from).le(to!=null,ChildTimelineEvent::getEventDate,to)
                .in(!effective.isEmpty(),ChildTimelineEvent::getEventType,effective);
        var role=member.getMemberRole();Long actor=SecurityUtils.currentUserIdOrNull();
        var visible=role==ChildMemberRole.CHILD_OWNER||role==ChildMemberRole.CHILD_ADMIN
                ?List.of(TimelineVisibility.ALL_MEMBERS,TimelineVisibility.GUARDIAN_ONLY,TimelineVisibility.ADMIN_ONLY)
                :role==ChildMemberRole.GUARDIAN?List.of(TimelineVisibility.ALL_MEMBERS,TimelineVisibility.GUARDIAN_ONLY)
                :List.of(TimelineVisibility.ALL_MEMBERS);
        q.and(w->{w.in(ChildTimelineEvent::getVisibility,visible);
            if(actor!=null&&role!=ChildMemberRole.PICKUP_ONLY)w.or(p->p.eq(ChildTimelineEvent::getVisibility,TimelineVisibility.PRIVATE).eq(ChildTimelineEvent::getActorUserId,actor));});
        q.orderByDesc(ChildTimelineEvent::getEventAt).orderByDesc(ChildTimelineEvent::getId);
        return PageResponse.of(mapper.selectPage(Page.of(page,size),q));
    }

    @Transactional public ChildTimelineEvent upsert(long childId,TimelineEventType type,String title,String summary,String sourceType,Long sourceId,AlertLevel level,TimelineVisibility visibility,String dedupKey,Long actor){
        return publishAt(childId,type,title,summary,sourceType,sourceId,level,visibility,dedupKey,actor,time.now(childId));
    }

    @Transactional public ChildTimelineEvent publishAt(long childId,TimelineEventType type,String title,String summary,String sourceType,Long sourceId,AlertLevel level,TimelineVisibility visibility,String dedupKey,Long actor,LocalDateTime at){
        if(dedupKey==null||dedupKey.isBlank()||at==null)throw new BusinessException("时间轴需要幂等标识和事件时间");
        var e=new ChildTimelineEvent();e.setId(IdWorker.getId());e.setChildId(childId);e.setEventAt(at);
        e.setEventDate(at.toLocalDate());e.setEventTime(at.toLocalTime());e.setEventType(type);e.setTitle(title);
        e.setSummary(summary);e.setSourceType(sourceType);e.setSourceId(sourceId);e.setActorUserId(actor);
        e.setEventLevel(level==null?AlertLevel.INFO:level);e.setVisibility(visibility==null?TimelineVisibility.ALL_MEMBERS:visibility);
        e.setDedupKey(dedupKey);e.setStatus("ACTIVE");e.setCreatedAt(LocalDateTime.now());e.setUpdatedAt(e.getCreatedAt());
        long operator=SecurityUtils.currentUserIdOrNull()==null?0:SecurityUtils.currentUserIdOrNull();
        e.setCreatedBy(operator);e.setUpdatedBy(operator);
        // Atomic write avoids both stale repeatable-read snapshots and absent-key gap-lock deadlocks.
        mapper.upsertSnapshot(e);
        return mapper.selectOne(new LambdaQueryWrapper<ChildTimelineEvent>()
                .eq(ChildTimelineEvent::getChildId,childId).eq(ChildTimelineEvent::getDedupKey,dedupKey).last("LIMIT 1 FOR UPDATE"));
    }
    @Transactional public ChildTimelineEvent dailyCheckin(long childId,long recordId,String summary){return dailyCheckin(childId,recordId,time.today(childId),summary);}
    @Transactional public ChildTimelineEvent dailyCheckin(long childId,long recordId,LocalDate date,String summary){
        return publishAt(childId,TimelineEventType.DAILY_CHECKIN,"更新日常生活记录",summary,"DAILY_RECORD",recordId,AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"daily-record:"+recordId,SecurityUtils.currentUserIdOrNull(),date.atTime(time.now(childId).toLocalTime()));
    }
    @Transactional public ChildTimelineEvent pickup(long childId,long recordId,long actor,String summary){
        return upsert(childId,TimelineEventType.PICKUP,"已确认接到",summary,"PICKUP_RECORD",recordId,AlertLevel.INFO,TimelineVisibility.ALL_MEMBERS,"pickup-confirm:"+recordId,actor);
    }
    @Transactional public void removeSource(long childId,String sourceType,long sourceId){
        mapper.delete(new LambdaQueryWrapper<ChildTimelineEvent>().eq(ChildTimelineEvent::getChildId,childId)
                .eq(ChildTimelineEvent::getSourceType,sourceType).eq(ChildTimelineEvent::getSourceId,sourceId));
    }
}
