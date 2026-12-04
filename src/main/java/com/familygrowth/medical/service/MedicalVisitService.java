package com.familygrowth.medical.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.health.mapper.HealthEpisodeMapper;
import com.familygrowth.medical.dto.MedicalVisitRequest;
import com.familygrowth.medical.entity.MedicalVisit;
import com.familygrowth.medical.enums.VisitStatus;
import com.familygrowth.medical.mapper.MedicalVisitMapper;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;

@Service @RequiredArgsConstructor
public class MedicalVisitService {
    private final MedicalVisitMapper visits;
    private final HealthEpisodeMapper episodes;
    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final ChildTimeService childTime;
    private final com.familygrowth.children.mapper.ChildMapper children;
    private final TimelineService timeline;
    private final AuditService audit;
    private final Clock clock;

    public MedicalVisit get(long id){var row=required(id);permissions.require(row.getChildId(),ChildAction.VIEW_MEDICAL);audit.record("VIEW_MEDICAL_VISIT","CHILD_MEDICAL_VISIT",id,row.getChildId(),"detail");return row;}
    public PageResponse<MedicalVisit> list(long childId,LocalDate from,LocalDate to,long page,long size){
        permissions.require(childId,ChildAction.VIEW_MEDICAL);validateQuery(from,to,page,size);
        audit.record("VIEW_MEDICAL_VISIT","CHILD_MEDICAL_VISIT",null,childId,"list");return query(childId,from,to,page,size);
    }
    public PageResponse<MedicalVisit> adminList(long childId,LocalDate from,LocalDate to,long page,long size){
        validateQuery(from,to,page,size);audit.record("ADMIN_READ","CHILD_MEDICAL_VISIT",null,childId,"explicit child medical search");return query(childId,from,to,page,size);
    }
    private PageResponse<MedicalVisit> query(long childId,LocalDate from,LocalDate to,long page,long size){return PageResponse.of(visits.selectPage(Page.of(page,size),new LambdaQueryWrapper<MedicalVisit>().eq(MedicalVisit::getChildId,childId).ge(from!=null,MedicalVisit::getVisitDate,from).le(to!=null,MedicalVisit::getVisitDate,to).orderByDesc(MedicalVisit::getVisitDate).orderByDesc(MedicalVisit::getId)));}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public MedicalVisit create(long childId,MedicalVisitRequest request){
        lock(childId,ChildAction.RECORD_MEDICAL_VISIT);var row=new MedicalVisit();row.setChildId(childId);row.setStatus("ACTIVE");apply(row,request);visits.insert(row);publish(row);audit.record("CREATE_MEDICAL_VISIT","CHILD_MEDICAL_VISIT",row.getId(),childId,"visitDate="+row.getVisitDate());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public MedicalVisit update(long id,MedicalVisitRequest request){
        var row=required(id);lock(row.getChildId(),ChildAction.MANAGE_MEDICAL);row=required(id);apply(row,request);visits.updateById(row);publish(row);audit.record("UPDATE_MEDICAL_VISIT","CHILD_MEDICAL_VISIT",id,row.getChildId(),"visitDate="+row.getVisitDate());return row;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void delete(long id){var row=required(id);lock(row.getChildId(),ChildAction.MANAGE_MEDICAL);row=required(id);visits.deleteById(id);timeline.removeSource(row.getChildId(),"MEDICAL_VISIT",id);audit.record("DELETE_MEDICAL_VISIT","CHILD_MEDICAL_VISIT",id,row.getChildId(),"logical deletion");}
    private void lock(long childId,ChildAction action){permissions.require(childId,action);if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);permissions.require(childId,action);}
    private MedicalVisit required(long id){var row=visits.selectById(id);if(row==null)throw new ResourceNotFoundException("就医记录",id);return row;}
    private void validateQuery(LocalDate from,LocalDate to,long page,long size){if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询参数无效");}
    private LocalDateTime utc(LocalDateTime value,ZoneId zone){if(value==null)return null;var offsets=zone.getRules().getValidOffsets(value);if(offsets.size()!=1)throw new BusinessException("时间存在夏令时歧义或不存在");return LocalDateTime.ofInstant(value.toInstant(offsets.getFirst()),ZoneOffset.UTC);}
    private void apply(MedicalVisit row,MedicalVisitRequest r){
        if(r.visitDate()==null||r.visitType()==null||r.visitStatus()==null||r.hospitalName()==null||r.hospitalName().isBlank()||r.departmentName()==null||r.departmentName().isBlank()||r.visitReason()==null||r.visitReason().isBlank())throw new BusinessException("就医日期、医院、科室、原因与状态必填");
        ZoneId zone=row.getTimezone()==null?childTime.zone(row.getChildId()):ZoneId.of(row.getTimezone());
        var start=utc(r.visitStartedAt(),zone);var end=utc(r.visitEndedAt(),zone);
        if(end!=null&&(start==null||end.isBefore(start)))throw new BusinessException("结束时间必须不早于开始时间");
        if(r.visitStartedAt()!=null&&!r.visitStartedAt().toLocalDate().equals(r.visitDate()))throw new BusinessException("就医日期必须与当地开始日期一致");
        var birthday=children.selectById(row.getChildId()).getBirthday();if(birthday!=null&&r.visitDate().isBefore(birthday))throw new BusinessException("就医日期不能早于出生");
        if(r.visitStatus()==VisitStatus.COMPLETED||r.visitStatus()==VisitStatus.IN_PROGRESS){
            if(r.visitDate().isAfter(LocalDate.now(clock.withZone(zone)))||start!=null&&start.isAfter(LocalDateTime.now(clock.withZone(ZoneOffset.UTC)))||end!=null&&end.isAfter(LocalDateTime.now(clock.withZone(ZoneOffset.UTC))))throw new BusinessException("实际就医不能记录在未来");
        }
        if(r.healthEpisodeId()!=null){var episode=episodes.selectById(r.healthEpisodeId());if(episode==null||!episode.getChildId().equals(row.getChildId()))throw new ForbiddenException("不能关联其他儿童或已删除的健康事件");}
        row.setHealthEpisodeId(r.healthEpisodeId());row.setVisitDate(r.visitDate());row.setVisitStartedAt(r.visitStartedAt());row.setVisitEndedAt(r.visitEndedAt());row.setStartUtc(start);row.setEndUtc(end);row.setTimezone(zone.getId());row.setVisitType(r.visitType());row.setVisitStatus(r.visitStatus());
        row.setHospitalName(r.hospitalName());row.setHospitalCode(r.hospitalCode());row.setDepartmentName(r.departmentName());row.setDepartmentCode(r.departmentCode());row.setDoctorName(r.doctorName());row.setVisitReason(r.visitReason());row.setChiefComplaint(r.chiefComplaint());row.setVisitSummary(r.visitSummary());row.setMedicalRecordNumber(r.medicalRecordNumber());
    }
    private void publish(MedicalVisit row){
        if(row.getVisitStatus()!=VisitStatus.COMPLETED){timeline.removeSource(row.getChildId(),"MEDICAL_VISIT",row.getId());return;}
        timeline.publishAt(row.getChildId(),TimelineEventType.MEDICAL,"就医记录",row.getHospitalName()+" · "+row.getDepartmentName(),"MEDICAL_VISIT",row.getId(),AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"medical-visit:"+row.getId(),SecurityUtils.currentUserIdOrNull(),row.getVisitStartedAt()==null?row.getVisitDate().atStartOfDay():row.getVisitStartedAt());
    }
}
