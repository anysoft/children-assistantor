package com.familygrowth.health.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.health.dto.TemperatureRequest;
import com.familygrowth.health.entity.*;
import com.familygrowth.health.mapper.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TemperatureService {
    private final TemperatureRecordMapper records;
    private final HealthEpisodeMapper episodes;
    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final HealthTimeService time;
    private final HealthDailySummaryService summaries;
    private final AuditService audit;

    public TemperatureRecord get(long id) {
        var row=required(id);permissions.require(row.getChildId(),ChildAction.VIEW_HEALTH);return row;
    }
    public PageResponse<TemperatureRecord> list(long childId,LocalDate from,LocalDate to,long page,long size) {
        permissions.require(childId,ChildAction.VIEW_HEALTH);
        if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询参数无效");
        return PageResponse.of(records.selectPage(Page.of(page,size),new LambdaQueryWrapper<TemperatureRecord>()
                .eq(TemperatureRecord::getChildId,childId).ge(from!=null,TemperatureRecord::getTemperatureDate,from)
                .le(to!=null,TemperatureRecord::getTemperatureDate,to).orderByDesc(TemperatureRecord::getMeasuredUtc).orderByDesc(TemperatureRecord::getId)));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public TemperatureRecord create(long childId,TemperatureRequest request) {
        lock(childId);var row=new TemperatureRecord();row.setChildId(childId);row.setStatus("ACTIVE");row.setDataSource("PARENT_REPORTED");
        apply(row,request);records.insert(row);summaries.recalculateDay(childId,row.getTemperatureDate());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public TemperatureRecord update(long id,TemperatureRequest request) {
        var row=required(id);lock(row.getChildId());row=required(id);LocalDate old=row.getTemperatureDate();
        apply(row,request);records.updateById(row);
        summaries.recalculateDay(row.getChildId(),old);if(!old.equals(row.getTemperatureDate()))summaries.recalculateDay(row.getChildId(),row.getTemperatureDate());
        audit.record("UPDATE_TEMPERATURE","CHILD_TEMPERATURE_RECORD",id,row.getChildId(),"date="+row.getTemperatureDate());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void delete(long id) {
        var row=required(id);lock(row.getChildId());row=required(id);records.deleteById(id);
        summaries.recalculateDay(row.getChildId(),row.getTemperatureDate());audit.record("DELETE_TEMPERATURE","CHILD_TEMPERATURE_RECORD",id,row.getChildId(),"date="+row.getTemperatureDate());
    }
    private void lock(long childId){permissions.require(childId,ChildAction.MANAGE_HEALTH);if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);permissions.require(childId,ChildAction.MANAGE_HEALTH);}
    private TemperatureRecord required(long id){var row=records.selectById(id);if(row==null)throw new ResourceNotFoundException("体温记录",id);return row;}
    private void apply(TemperatureRecord row,TemperatureRequest request) {
        if(request.temperatureCelsius()==null||request.temperatureCelsius().compareTo(new java.math.BigDecimal("30.0"))<0||request.temperatureCelsius().compareTo(new java.math.BigDecimal("45.0"))>0||request.temperatureCelsius().stripTrailingZeros().scale()>1||request.measurementSite()==null)
            throw new BusinessException("体温或测量部位无效");
        var point=time.point(row.getChildId(),request.measuredAt(),row.getTimezone());
        if(request.healthEpisodeId()!=null){var episode=episodes.selectById(request.healthEpisodeId());if(episode==null||!episode.getChildId().equals(row.getChildId()))throw new ForbiddenException("不能关联其他儿童或已删除的健康事件");
            if(point.utc().isBefore(episode.getStartUtc())||episode.getEndUtc()!=null&&point.utc().isAfter(episode.getEndUtc()))throw new BusinessException("测量时间不在健康事件时间范围内");}
        row.setHealthEpisodeId(request.healthEpisodeId());row.setMeasuredAt(point.local());row.setMeasuredUtc(point.utc());row.setTemperatureDate(point.date());row.setTimezone(point.timezone());
        row.setTemperatureCelsius(request.temperatureCelsius());row.setMeasurementSite(request.measurementSite());row.setMeasurementMethod(request.measurementMethod());
        row.setDeviceName(request.deviceName());row.setIsEstimated(Boolean.TRUE.equals(request.isEstimated()));row.setRemark(request.remark());
    }
}
