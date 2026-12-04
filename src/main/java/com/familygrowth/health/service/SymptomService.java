package com.familygrowth.health.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.health.dto.*;
import com.familygrowth.health.entity.*;
import com.familygrowth.health.enums.*;
import com.familygrowth.health.mapper.*;
import com.familygrowth.system.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SymptomService {
    private final SymptomRecordMapper records;
    private final SymptomObservationMapper observations;
    private final SymptomDefinitionMapper definitions;
    private final HealthAccessService access;
    private final HealthTimeService time;
    private final AuditService audit;

    public List<SymptomDefinition> definitions(long childId){access.read(childId);return definitions.selectList(new LambdaQueryWrapper<SymptomDefinition>().eq(SymptomDefinition::getStatus,"ACTIVE").orderByAsc(SymptomDefinition::getSortOrder));}
    public SymptomRecord get(long id){var row=required(id);access.read(row.getChildId());return row;}
    public List<SymptomObservation> observations(long id){var row=get(id);return observations.selectList(new LambdaQueryWrapper<SymptomObservation>().eq(SymptomObservation::getChildId,row.getChildId()).eq(SymptomObservation::getSymptomRecordId,id).orderByAsc(SymptomObservation::getObservedUtc).orderByAsc(SymptomObservation::getId));}
    public PageResponse<SymptomRecord> list(long childId,LocalDate from,LocalDate to,String code,SymptomStatus status,HealthSeverity severity,Long episodeId,long page,long size){
        access.read(childId);if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询参数无效");
        var q=new LambdaQueryWrapper<SymptomRecord>().eq(SymptomRecord::getChildId,childId).ge(from!=null,SymptomRecord::getSymptomDate,from).le(to!=null,SymptomRecord::getSymptomDate,to)
                .eq(status!=null,SymptomRecord::getSymptomStatus,status).eq(severity!=null,SymptomRecord::getSeverityLevel,severity).eq(episodeId!=null,SymptomRecord::getHealthEpisodeId,episodeId);
        if(code!=null){var definition=definitions.selectOne(new LambdaQueryWrapper<SymptomDefinition>().eq(SymptomDefinition::getSymptomCode,code));q.eq(SymptomRecord::getSymptomId,definition==null?-1L:definition.getId());}
        return PageResponse.of(records.selectPage(Page.of(page,size),q.orderByDesc(SymptomRecord::getSymptomDate).orderByDesc(SymptomRecord::getId)));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public SymptomRecord create(long childId,SymptomRequest request){
        access.write(childId);var row=new SymptomRecord();row.setChildId(childId);row.setStatus("ACTIVE");row.setSymptomStatus(SymptomStatus.ACTIVE);
        row.setDataSource("PARENT_REPORTED");row.setDataQuality("USER_REPORTED");apply(row,request);records.insert(row);
        access.recalculate(childId,row.getSymptomDate(),lastDate(row));audit.record("CREATE_SYMPTOM","CHILD_SYMPTOM_RECORD",row.getId(),childId,"date="+row.getSymptomDate());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public SymptomRecord update(long id,SymptomRequest request){
        var row=required(id);access.write(row.getChildId());row=required(id);var oldStart=row.getSymptomDate();var oldEnd=lastDate(row);
        if(row.getEndedAt()!=null&&!Objects.equals(request.isOngoing(),false))throw new BusinessException("已恢复症状不能通过普通编辑重新开启");
        apply(row,request);
        var history=observations.selectList(new LambdaQueryWrapper<SymptomObservation>().eq(SymptomObservation::getSymptomRecordId,id));
        if(!history.isEmpty()&&row.getEndedAt()==null&&!Boolean.TRUE.equals(row.getIsOngoing()))throw new BusinessException("已有持续观察，请使用恢复操作结束症状");
        for(var observation:history)if(observation.getObservedAt().toLocalDate().isBefore(row.getSymptomDate())||row.getStartUtc()!=null&&observation.getObservedUtc().isBefore(row.getStartUtc()))throw new BusinessException("开始时间不能晚于已有观察");
        if(!history.isEmpty())row.setSeverityLevel(history.stream().max(Comparator.comparing(SymptomObservation::getObservedUtc).thenComparing(SymptomObservation::getId)).orElseThrow().getSeverityLevel());
        records.updateById(row);access.recalculate(row.getChildId(),oldStart.isBefore(row.getSymptomDate())?oldStart:row.getSymptomDate(),oldEnd.isAfter(lastDate(row))?oldEnd:lastDate(row));
        audit.record("UPDATE_SYMPTOM","CHILD_SYMPTOM_RECORD",id,row.getChildId(),"severity="+row.getSeverityLevel());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void delete(long id){var row=required(id);access.write(row.getChildId());row=required(id);records.deleteById(id);access.recalculate(row.getChildId(),row.getSymptomDate(),lastDate(row));audit.record("DELETE_SYMPTOM","CHILD_SYMPTOM_RECORD",id,row.getChildId(),"logical deletion; observations retained");}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public SymptomObservation observe(long id,SymptomObservationRequest request){
        var row=required(id);access.write(row.getChildId());row=required(id);
        if(row.getSymptomStatus()==SymptomStatus.RESOLVED)throw new BusinessException("症状已恢复，不能追加恢复后的观察");
        var point=time.point(row.getChildId(),request.observedAt(),row.getTimezone());
        if(point.date().isBefore(row.getSymptomDate())||row.getStartUtc()!=null&&point.utc().isBefore(row.getStartUtc()))throw new BusinessException("观察时间不能早于症状开始");
        var latest=observations.selectOne(new LambdaQueryWrapper<SymptomObservation>().eq(SymptomObservation::getSymptomRecordId,id).orderByDesc(SymptomObservation::getObservedUtc).last("LIMIT 1"));
        if(latest!=null&&point.utc().isBefore(latest.getObservedUtc()))throw new BusinessException("请按时间顺序追加观察");
        if(request.severityLevel()==null||request.symptomStatus()==null)throw new BusinessException("观察状态与严重程度必填");
        if(request.frequencyValue()!=null&&request.frequencyValue().signum()<0)throw new BusinessException("频次不能为负数");
        LocalDate oldEnd=lastDate(row);var change=new SymptomObservation();change.setChildId(row.getChildId());change.setSymptomRecordId(id);change.setStatus("ACTIVE");
        change.setTimezone(point.timezone());change.setObservedAt(point.local());change.setObservedUtc(point.utc());change.setSeverityLevel(request.severityLevel());change.setSymptomStatus(request.symptomStatus());change.setFrequencyValue(request.frequencyValue());change.setNote(request.note());observations.insert(change);
        row.setSymptomStatus(request.symptomStatus());row.setSeverityLevel(request.severityLevel());
        if(request.symptomStatus()==SymptomStatus.RESOLVED){row.setIsOngoing(false);row.setEndedAt(point.local());row.setEndUtc(point.utc());}
        else row.setIsOngoing(true);
        if(row.getStartUtc()!=null&&row.getEndUtc()!=null)row.setDurationMinutes(Math.toIntExact(Duration.between(row.getStartUtc(),row.getEndUtc()).toMinutes()));
        // Keep initial severity intact; current severity is separately available for filtering.
        records.updateById(row);var end=oldEnd.isAfter(lastDate(row))?oldEnd:lastDate(row);access.recalculate(row.getChildId(),row.getSymptomDate(),end);
        audit.record("OBSERVE_SYMPTOM","CHILD_SYMPTOM_RECORD",id,row.getChildId(),"status="+request.symptomStatus());return change;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public SymptomRecord resolve(long id,SymptomResolveRequest request){var row=get(id);observe(id,new SymptomObservationRequest(request.resolvedAt(),row.getSeverityLevel(),SymptomStatus.RESOLVED,null,request.note()));return required(id);}
    private SymptomRecord required(long id){var row=records.selectById(id);if(row==null)throw new ResourceNotFoundException("症状记录",id);return row;}
    private LocalDate lastDate(SymptomRecord row){return row.getEndedAt()!=null?row.getEndedAt().toLocalDate():Boolean.TRUE.equals(row.getIsOngoing())?access.today(row.getChildId()):row.getSymptomDate();}
    private void apply(SymptomRecord row,SymptomRequest request){
        var definition=request.symptomId()==null?null:definitions.selectById(request.symptomId());if(definition==null||!"ACTIVE".equals(definition.getStatus())&&!definition.getId().equals(row.getSymptomId()))throw new BusinessException("症状定义不存在或已停用");
        if(request.startedAt()!=null){var point=time.point(row.getChildId(),request.startedAt(),row.getTimezone());row.setSymptomDate(point.date());row.setStartedAt(point.local());row.setStartUtc(point.utc());row.setTimezone(point.timezone());}
        else{row.setSymptomDate(time.date(row.getChildId(),request.symptomDate(),row.getTimezone()));row.setStartedAt(null);row.setStartUtc(null);if(row.getTimezone()==null)row.setTimezone(time.point(row.getChildId(),null,null).timezone());}
        if(row.getEndedAt()!=null&&row.getEndedAt().toLocalDate().isBefore(row.getSymptomDate())||row.getStartUtc()!=null&&row.getEndUtc()!=null&&row.getEndUtc().isBefore(row.getStartUtc()))throw new BusinessException("恢复时间不能早于开始");
        access.episode(row.getChildId(),request.healthEpisodeId(),row.getSymptomDate(),row.getStartUtc());
        if(request.frequencyValue()!=null&&request.frequencyValue().signum()<0)throw new BusinessException("频次不能为负数");
        row.setSymptomId(definition.getId());row.setSymptomName(definition.getNameCn());row.setHealthEpisodeId(request.healthEpisodeId());row.setSeverityLevel(request.severityLevel()==null?HealthSeverity.NOT_RECORDED:request.severityLevel());
        row.setInitialSeverityLevel(row.getSeverityLevel());
        row.setIsOngoing(Boolean.TRUE.equals(request.isOngoing()));row.setFrequencyValue(request.frequencyValue());row.setFrequencyUnit(request.frequencyUnit());row.setDescription(request.description());row.setTriggerNote(request.triggerNote());
    }
}
