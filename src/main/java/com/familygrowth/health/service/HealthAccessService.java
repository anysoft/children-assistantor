package com.familygrowth.health.service;

import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.health.mapper.HealthEpisodeMapper;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;

@Service
@RequiredArgsConstructor
public class HealthAccessService {
    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final HealthEpisodeMapper episodes;
    private final ChildTimeService time;
    private final HealthDailySummaryService summaries;

    public void read(long childId){permissions.require(childId,ChildAction.VIEW_HEALTH);}
    public void write(long childId){permissions.require(childId,ChildAction.MANAGE_HEALTH);if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);permissions.require(childId,ChildAction.MANAGE_HEALTH);}
    public void episode(long childId,Long episodeId,LocalDate date,LocalDateTime instant){
        if(episodeId==null)return;
        var row=episodes.selectById(episodeId);
        if(row==null||!row.getChildId().equals(childId))throw new ForbiddenException("不能关联其他儿童或已删除的健康事件");
        boolean before=instant==null?date.isBefore(row.getStartedAt().toLocalDate()):instant.isBefore(row.getStartUtc());
        boolean after=row.getEndUtc()!=null&&(instant==null?date.isAfter(row.getEndedAt().toLocalDate()):instant.isAfter(row.getEndUtc()));
        if(before||after)throw new BusinessException("记录时间不在健康事件范围内");
    }
    public LocalDate today(long childId){return time.today(childId);}
    /** Only affected child/date range, never other children or all historical records. */
    public void recalculate(long childId,LocalDate from,LocalDate to){
        LocalDate today=time.today(childId);LocalDate end=to==null||to.isAfter(today)?today:to;
        for(LocalDate date=from;!date.isAfter(end);date=date.plusDays(1))summaries.recalculateDay(childId,date);
    }
}
